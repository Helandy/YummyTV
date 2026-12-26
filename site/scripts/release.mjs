import { writeFile } from 'node:fs/promises';
import { pathToFileURL } from 'node:url';

export const API = 'https://api.github.com/repos/Helandy/YummyTV/releases/latest';
const TAG_PATTERN = /^v?\d+(?:\.\d+){1,3}(?:[-.][A-Za-z0-9]+)*$/;
const APK_PATTERN = /^YummyTV-\d+(?:\.\d+){1,3}(?:[-.][A-Za-z0-9]+)*-release\.apk$/;
const IPA_PATTERN = /^YummyTV-[A-Za-z0-9._-]+\.ipa$/i;

export function selectRelease(release) {
  if (!release || release.draft || release.prerelease || typeof release.tag_name !== 'string' ||
      !TAG_PATTERN.test(release.tag_name)) {
    throw new Error('Invalid stable release');
  }
  const version = release.tag_name.replace(/^v/, '');
  const exactName = `YummyTV-${version}-release.apk`;
  const candidates = Array.isArray(release.assets)
    ? release.assets.filter((item) => item && item.state === 'uploaded' && typeof item.name === 'string' && APK_PATTERN.test(item.name))
    : [];
  const asset = candidates.find((item) => item.name === exactName) || (candidates.length === 1 ? candidates[0] : null);
  if (!asset) throw new Error(`Official release APK for ${release.tag_name} is not uploaded`);
  const expected = `https://github.com/Helandy/YummyTV/releases/download/${encodeURIComponent(release.tag_name)}/${encodeURIComponent(asset.name)}`;
  if (asset.browser_download_url !== expected) throw new Error(`Untrusted download URL for ${asset.name}`);
  const assets = [{ name: asset.name, state: 'uploaded', browser_download_url: expected }];

  const exactIpaName = `YummyTV-${version}-release-unsigned.ipa`;
  const ipaCandidates = Array.isArray(release.assets)
    ? release.assets.filter((item) => item && item.state === 'uploaded' && typeof item.name === 'string' && IPA_PATTERN.test(item.name))
    : [];
  const ipaAsset = ipaCandidates.find((item) => item.name === exactIpaName) || (ipaCandidates.length ? ipaCandidates[0] : null);
  if (ipaAsset) {
    const expectedIpa = `https://github.com/Helandy/YummyTV/releases/download/${encodeURIComponent(release.tag_name)}/${encodeURIComponent(ipaAsset.name)}`;
    if (ipaAsset.browser_download_url !== expectedIpa) throw new Error(`Untrusted download URL for ${ipaAsset.name}`);
    assets.push({ name: ipaAsset.name, state: 'uploaded', browser_download_url: expectedIpa });
  }

  return {
    tag_name: release.tag_name,
    draft: false,
    prerelease: false,
    assets,
  };
}

export async function generate(path = 'site/release.json', { fetchImpl = fetch } = {}) {
  const headers = {
    'Accept': 'application/vnd.github+json',
    'User-Agent': 'YummyTV-Pages-release-metadata',
    'X-GitHub-Api-Version': '2022-11-28',
  };
  if (process.env.GITHUB_TOKEN) headers.Authorization = `Bearer ${process.env.GITHUB_TOKEN}`;
  let release = null;
  try {
    const response = await fetchImpl(API, { headers, signal: AbortSignal.timeout(15000), redirect: 'error' });
    if (!response.ok) throw new Error(`GitHub returned HTTP ${response.status}`);
    release = selectRelease(await response.json());
    console.log(`Prepared ${release.tag_name} (${release.assets[0].name}) from GitHub Releases`);
  } catch (error) {
    console.warn(`Could not prepare release.json metadata, writing fallback: ${error instanceof Error ? error.message : String(error)}`);
  }
  await writeFile(path, JSON.stringify({ generated_at: new Date().toISOString(), release }, null, 2) + '\n');
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  generate().catch((error) => { console.error(error.message); process.exitCode = 1; });
}
