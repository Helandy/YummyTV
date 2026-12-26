import test from 'node:test';
import assert from 'node:assert/strict';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { generate, selectRelease } from './release.mjs';

const good = {
  tag_name: 'v1.33',
  draft: false,
  prerelease: false,
  assets: [{
    state: 'uploaded',
    name: 'YummyTV-1.33-release.apk',
    browser_download_url: 'https://github.com/Helandy/YummyTV/releases/download/v1.33/YummyTV-1.33-release.apk',
  }],
};

test('selects the official matching APK', () => {
  assert.equal(selectRelease(good).assets[0].browser_download_url, good.assets[0].browser_download_url);
});

test('includes optional official IPA asset alongside APK when uploaded', () => {
  const ipa = {
    state: 'uploaded',
    name: 'YummyTV-1.33-release-unsigned.ipa',
    browser_download_url: 'https://github.com/Helandy/YummyTV/releases/download/v1.33/YummyTV-1.33-release-unsigned.ipa',
  };
  const selected = selectRelease({ ...good, assets: [...good.assets, ipa] });
  assert.equal(selected.assets.length, 2);
  assert.equal(selected.assets[1].browser_download_url, ipa.browser_download_url);
});

test('rejects untrusted IPA download URL and ignores non-uploaded IPA', () => {
  assert.throws(() => selectRelease({
    ...good,
    assets: [
      ...good.assets,
      { state: 'uploaded', name: 'YummyTV-1.33-release-unsigned.ipa', browser_download_url: 'https://evil.example/YummyTV.ipa' },
    ],
  }));
  const selected = selectRelease({
    ...good,
    assets: [
      ...good.assets,
      { state: 'new', name: 'YummyTV-1.33-release-unsigned.ipa', browser_download_url: 'https://github.com/Helandy/YummyTV/releases/download/v1.33/YummyTV-1.33-release-unsigned.ipa' },
    ],
  });
  assert.equal(selected.assets.length, 1);
});

test('accepts official release APK when versionName has an extra patch segment (e.g. v1.31 -> 1.31.0)', () => {
  const release = {
    tag_name: 'v1.31',
    draft: false,
    prerelease: false,
    assets: [{
      state: 'uploaded',
      name: 'YummyTV-1.31.0-release.apk',
      browser_download_url: 'https://github.com/Helandy/YummyTV/releases/download/v1.31/YummyTV-1.31.0-release.apk',
    }],
  };
  assert.equal(selectRelease(release).assets[0].name, 'YummyTV-1.31.0-release.apk');
});

test('rejects untrusted URL, non-release APK name, missing assets and prereleases', () => {
  for (const value of [
    { ...good, prerelease: true },
    { ...good, draft: true },
    { ...good, tag_name: '../x' },
    { ...good, assets: [] },
    { ...good, assets: [{ ...good.assets[0], browser_download_url: 'https://evil.example/YummyTV.apk' }] },
    { ...good, assets: [{ ...good.assets[0], name: 'YummyTV-1.33-debug.apk' }] },
    { ...good, assets: [{ ...good.assets[0], name: 'other.apk' }] },
    { ...good, assets: [{ ...good.assets[0], state: 'new' }] },
  ]) assert.throws(() => selectRelease(value));
});

test('generate writes fallback manifest instead of failing when GitHub API is unavailable', async () => {
  const dir = await mkdtemp(join(tmpdir(), 'yummytv-release-'));
  const target = join(dir, 'release.json');
  try {
    await generate(target, { fetchImpl: async () => ({ ok: false, status: 503 }) });
    const parsed = JSON.parse(await readFile(target, 'utf8'));
    assert.equal(parsed.release, null);
    assert.ok(Date.parse(parsed.generated_at) > 0);
  } finally {
    await rm(dir, { recursive: true, force: true });
  }
});
