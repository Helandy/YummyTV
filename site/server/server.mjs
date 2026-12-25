import http from 'node:http';
import { isIP } from 'node:net';
import { pathToFileURL } from 'node:url';

const MAX_BODY = 12 * 1024;
const HOUR = 60 * 60 * 1000;
const DAY = 24 * HOUR;
const PLATFORMS = new Set(['Android TV / приставка', 'Android / телефон', 'Другое']);
const ISSUE_ENDPOINT = 'https://api.github.com/repos/Helandy/YummyTV/issues';
const ISSUE_URL = /^https:\/\/github\.com\/Helandy\/YummyTV\/issues\/\d+$/;

export function readConfig(env = process.env) {
  let origin = '';
  try {
    const parsed = new URL(env.SITE_ORIGIN || '');
    const loopback = ['localhost', '127.0.0.1', '[::1]'].includes(parsed.hostname);
    if ((parsed.protocol !== 'https:' && !(parsed.protocol === 'http:' && loopback)) || parsed.origin !== env.SITE_ORIGIN || parsed.username || parsed.password) throw new Error('Invalid origin');
    origin = parsed.origin;
  } catch (_) { /* deliberately disabled without an explicit, safe origin */ }
  return {
    enabled: env.REPORTS_ENABLED === 'true' && !!env.GITHUB_TOKEN && !!origin,
    token: env.GITHUB_TOKEN || '', origin,
    trustProxy: env.TRUST_PROXY === 'true',
  };
}

function text(value, max) {
  if (typeof value !== 'string') return null;
  const clean = value.replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f]/g, '').trim();
  return clean.length <= max ? clean : null;
}
function neutralizeMentions(value) { return value.replace(/@(?=[A-Za-z0-9-])/g, '@\u200b'); }
export function validateReport(body) {
  if (!body || typeof body !== 'object' || Array.isArray(body)) return null;
  const title = text(body.title, 120);
  const platform = text(body.platform, 50);
  const version = text(body.version || '', 40);
  const description = text(body.description, 4000);
  const website = text(body.website || '', 500);
  if (title === null || platform === null || version === null || description === null || website === null ||
      title.length < 8 || description.length < 20 || !PLATFORMS.has(platform) || /[\r\n]/.test(title)) return null;
  return { title: neutralizeMentions(title), platform, version: neutralizeMentions(version), description: neutralizeMentions(description), website };
}

export function createHandler(config, { fetchImpl = fetch, now = Date.now } = {}) {
  const ips = new Map();
  let global = [];
  function allowedIp(ip) {
    const time = now();
    for (const [key, entries] of ips) {
      const recent = entries.filter((timestamp) => time - timestamp < HOUR);
      if (recent.length) ips.set(key, recent); else ips.delete(key);
    }
    const previous = ips.get(ip) || [];
    if (previous.length >= 3 || (!ips.has(ip) && ips.size >= 10000)) return false;
    previous.push(time); ips.set(ip, previous);
    return true;
  }
  function consumeGlobal() {
    const time = now();
    global = global.filter((timestamp) => time - timestamp < DAY);
    if (global.length >= 30) return false;
    global.push(time);
    return true;
  }
  function respond(req, res, status, value) {
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    res.setHeader('Cache-Control', 'no-store');
    res.setHeader('X-Content-Type-Options', 'nosniff');
    res.setHeader('Vary', 'Origin');
    if (config.origin && req.headers.origin === config.origin) {
      res.setHeader('Access-Control-Allow-Origin', config.origin);
      res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
      res.setHeader('Access-Control-Allow-Headers', 'Content-Type');
    }
    res.writeHead(status); res.end(JSON.stringify(value));
  }
  return async (req, res) => {
    const path = (req.url || '').split('?')[0];
    if (req.method === 'GET' && path === '/api/status') return respond(req, res, 200, { enabled: config.enabled });
    if (req.method === 'OPTIONS' && path === '/api/reports') {
      if (!config.origin || req.headers.origin !== config.origin) return respond(req, res, 403, { error: 'forbidden' });
      return respond(req, res, 204, {});
    }
    if (path !== '/api/reports' || req.method !== 'POST') return respond(req, res, 404, { error: 'not_found' });
    if (!config.enabled) return respond(req, res, 503, { error: 'disabled' });
    if (req.headers.origin !== config.origin) return respond(req, res, 403, { error: 'forbidden' });
    if (!/^application\/json(?:\s*;\s*charset=utf-8)?$/i.test(req.headers['content-type'] || '')) return respond(req, res, 415, { error: 'invalid_type' });
    const forwarded = config.trustProxy && typeof req.headers['x-real-ip'] === 'string' ? req.headers['x-real-ip'] : '';
    const ip = isIP(forwarded) ? forwarded : (req.socket.remoteAddress || 'unknown');
    if (!allowedIp(ip)) return respond(req, res, 429, { error: 'rate_limit' });
    if (Number(req.headers['content-length'] || 0) > MAX_BODY) { req.resume(); return respond(req, res, 413, { error: 'too_large' }); }
    let size = 0;
    const chunks = [];
    try {
      for await (const chunk of req) {
        size += chunk.length;
        if (size > MAX_BODY) {
          res.setHeader('Connection', 'close');
          respond(req, res, 413, { error: 'too_large' });
          req.destroy();
          return;
        }
        chunks.push(chunk);
      }
      const report = validateReport(JSON.parse(Buffer.concat(chunks).toString('utf8')));
      if (!report) return respond(req, res, 400, { error: 'invalid_report' });
      if (report.website) return respond(req, res, 202, { ok: true });
      if (!consumeGlobal()) return respond(req, res, 429, { error: 'rate_limit' });
      const payload = {
        title: `[Сайт] ${report.title}`,
        body: `### Устройство\n${report.platform}\n\n### Версия приложения\n${report.version || 'Не указана'}\n\n### Описание и шаги воспроизведения\n${report.description}\n\n---\nСообщение отправлено через форму сайта.`,
      };
      let response;
      try {
        response = await fetchImpl(ISSUE_ENDPOINT, {
        method: 'POST', redirect: 'error', signal: AbortSignal.timeout(15000),
        headers: { 'Accept': 'application/vnd.github+json', 'Authorization': `Bearer ${config.token}`, 'Content-Type': 'application/json', 'User-Agent': 'YummyTV-Site-Reports', 'X-GitHub-Api-Version': '2022-11-28' },
          body: JSON.stringify(payload),
        });
      } catch (_) { return respond(req, res, 502, { error: 'upstream_failed' }); }
      if (!response.ok) return respond(req, res, 502, { error: 'upstream_failed' });
      const created = await response.json().catch(() => ({}));
      return respond(req, res, 201, ISSUE_URL.test(created.html_url || '') ? { ok: true, issueUrl: created.html_url } : { ok: true });
    } catch (_) { return respond(req, res, 400, { error: 'invalid_or_unavailable' }); }
  };
}
export function startServer(config = readConfig(), port = Number(process.env.PORT || 3000)) {
  const server = http.createServer(createHandler(config));
  server.requestTimeout = 20000;
  server.headersTimeout = 10000;
  server.listen(port, '0.0.0.0', () => console.log(`Report API listening on ${port}; reporting ${config.enabled ? 'enabled' : 'disabled'}`));
  return server;
}
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) startServer();
