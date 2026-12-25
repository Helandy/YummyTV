import test from 'node:test';
import assert from 'node:assert/strict';
import { selectRelease } from './release.mjs';
const good = { tag_name: 'v1.33', draft: false, prerelease: false, assets: [{ state: 'uploaded', name: 'YummyTV-1.33-release.apk', browser_download_url: 'https://github.com/Helandy/YummyTV/releases/download/v1.33/YummyTV-1.33-release.apk' }] };
test('selects only the official matching APK', () => assert.equal(selectRelease(good).assets[0].browser_download_url, good.assets[0].browser_download_url));
test('rejects untrusted URL, wrong name, missing assets and prereleases', () => {
  for (const value of [
    { ...good, prerelease: true }, { ...good, draft: true }, { ...good, tag_name: '../x' }, { ...good, assets: [] },
    { ...good, assets: [{ ...good.assets[0], browser_download_url: 'https://evil.example/YummyTV.apk' }] },
    { ...good, assets: [{ ...good.assets[0], name: 'YummyTV-1.32-release.apk' }] },
    { ...good, assets: [{ ...good.assets[0], state: 'new' }] },
  ]) assert.throws(() => selectRelease(value));
});
