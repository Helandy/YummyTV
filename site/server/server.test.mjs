import test from 'node:test';
import assert from 'node:assert/strict';
import http from 'node:http';
import { createHandler, readConfig, validateReport } from './server.mjs';

const report = { title: 'Не открывается каталог', platform: 'Android TV / приставка', version: '1.33', description: 'Открываю приложение, затем каталог остаётся пустым.', website: '' };
const config = { enabled: true, token: 'fake-secret-for-test', origin: 'https://site.example', trustProxy: false };
async function withServer(settings, callback, fetchImpl = async () => ({ ok: true, json: async () => ({ html_url: 'https://github.com/Helandy/YummyTV/issues/123' }) })) {
  const server = http.createServer(createHandler(settings, { fetchImpl }));
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  try { await callback(`http://127.0.0.1:${server.address().port}`); }
  finally { await new Promise((resolve) => server.close(resolve)); }
}
function post(base, body = report, headers = {}) {
  return fetch(`${base}/api/reports`, { method: 'POST', headers: { origin: config.origin, 'content-type': 'application/json', ...headers }, body: JSON.stringify(body) });
}

test('reporting is disabled by default and requires token and exact safe origin', () => {
  assert.equal(readConfig({}).enabled, false);
  assert.equal(readConfig({ REPORTS_ENABLED: 'true', GITHUB_TOKEN: 'x', SITE_ORIGIN: 'https://example.com/path' }).enabled, false);
  assert.equal(readConfig({ REPORTS_ENABLED: 'true', GITHUB_TOKEN: 'x', SITE_ORIGIN: 'http://example.com' }).enabled, false);
  assert.equal(readConfig({ REPORTS_ENABLED: 'true', GITHUB_TOKEN: 'x', SITE_ORIGIN: 'https://example.com' }).enabled, true);
});
test('validation prevents title injection, malformed reports, and GitHub mentions', () => {
  assert.equal(validateReport({ ...report, title: 'bad\nnew line' }), null);
  assert.equal(validateReport({ ...report, platform: 'anything' }), null);
  assert.equal(validateReport({ ...report, description: 'short' }), null);
  assert.match(validateReport({ ...report, description: 'Достаточно длинное описание @somebody' }).description, /@\u200bsomebody/);
});
test('disabled API refuses reports and does not call GitHub', async () => {
  let calls = 0;
  await withServer({ ...config, enabled: false }, async (base) => {
    assert.deepEqual(await (await fetch(`${base}/api/status`)).json(), { enabled: false });
    assert.equal((await post(base)).status, 503);
    assert.equal(calls, 0);
  }, async () => { calls++; throw new Error('must not call'); });
});
test('successful submission uses server-side credential, fixed GitHub endpoint and safe response', async () => {
  let call;
  await withServer(config, async (base) => {
    const response = await post(base);
    assert.equal(response.status, 201);
    assert.equal(response.headers.get('access-control-allow-origin'), config.origin);
    const data = await response.json();
    assert.deepEqual(data, { ok: true, issueUrl: 'https://github.com/Helandy/YummyTV/issues/123' });
    assert.doesNotMatch(JSON.stringify(data), /fake-secret/);
    assert.equal(call.url, 'https://api.github.com/repos/Helandy/YummyTV/issues');
    assert.equal(call.opts.headers.Authorization, 'Bearer fake-secret-for-test');
    assert.match(JSON.parse(call.opts.body).title, /^\[Сайт\]/);
  }, async (url, opts) => { call = { url, opts }; return { ok: true, json: async () => ({ html_url: 'https://github.com/Helandy/YummyTV/issues/123' }) }; });
});
test('origin, content-type and size are enforced', async () => {
  await withServer(config, async (base) => {
    assert.equal((await post(base, report, { origin: 'https://other.example' })).status, 403);
    assert.equal((await post(base, report, { 'content-type': 'text/plain' })).status, 415);
    assert.equal((await post(base, { ...report, description: 'a'.repeat(13000) })).status, 413);
  });
});
test('honeypot does not create an issue and requests are rate-limited', async () => {
  let calls = 0;
  await withServer(config, async (base) => {
    assert.equal((await post(base, { ...report, website: 'spam' })).status, 202);
    assert.equal((await post(base)).status, 201);
    assert.equal((await post(base)).status, 201);
    assert.equal((await post(base)).status, 429);
    assert.equal(calls, 2);
  }, async () => { calls++; return { ok: true, json: async () => ({}) }; });
});
test('upstream failure does not leak secrets and untrusted issue URL is discarded', async () => {
  await withServer(config, async (base) => {
    const response = await post(base);
    assert.equal(response.status, 201);
    assert.deepEqual(await response.json(), { ok: true });
  }, async () => ({ ok: true, json: async () => ({ html_url: 'https://evil.example/issue' }) }));
  await withServer(config, async (base) => {
    const response = await post(base);
    assert.equal(response.status, 502);
    assert.doesNotMatch(await response.text(), /secret/);
  }, async () => { throw new Error('fake-secret-for-test'); });
});
test('CORS preflight is only accepted from the configured origin', async () => {
  await withServer(config, async (base) => {
    let response = await fetch(`${base}/api/reports`, { method: 'OPTIONS', headers: { origin: config.origin } });
    assert.equal(response.status, 204);
    assert.equal(response.headers.get('access-control-allow-origin'), config.origin);
    response = await fetch(`${base}/api/reports`, { method: 'OPTIONS', headers: { origin: 'https://attacker.example' } });
    assert.equal(response.status, 403);
    assert.equal(response.headers.get('access-control-allow-origin'), null);
  });
});
test('forwarded IPs are ignored unless a trusted proxy is configured', async () => {
  for (const trustProxy of [false, true]) {
    await withServer({ ...config, trustProxy }, async (base) => {
      for (let n = 1; n <= 4; n++) {
        const response = await post(base, report, { 'x-real-ip': `192.0.2.${n}` });
        assert.equal(response.status, !trustProxy && n === 4 ? 429 : 201);
      }
    });
  }
});
test('honeypot and invalid requests do not exhaust the global daily budget', async () => {
  let calls = 0;
  await withServer({ ...config, trustProxy: true }, async (base) => {
    for (let n = 1; n <= 35; n++) {
      const response = await post(base, { ...report, website: 'bot' }, { 'x-real-ip': `198.51.100.${n}` });
      assert.equal(response.status, 202);
    }
    const valid = await post(base, report, { 'x-real-ip': '203.0.113.10' });
    assert.equal(valid.status, 201);
    assert.equal(calls, 1);
  }, async () => { calls++; return { ok: true, json: async () => ({ html_url: 'https://github.com/Helandy/YummyTV/issues/124' }) }; });
});
