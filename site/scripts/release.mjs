import { writeFile } from 'node:fs/promises';
import { pathToFileURL } from 'node:url';

export const API = 'https://api.github.com/repos/Helandy/YummyTV/releases/latest';
export function selectRelease(release) {
  if (!release || release.draft || release.prerelease || typeof release.tag_name !== 'string' ||
      !/^v?\d+(?:\.\d+){1,3}(?:[-.][A-Za-z0-9]+)*$/.test(release.tag_name)) throw new Error('Invalid stable release');
  const name = `YummyTV-${release.tag_name.replace(/^v/, '')}-release.apk`;
  const asset = release.assets?.find((item) => item.name === name && item.state === 'uploaded');
  const expected = `https://github.com/Helandy/YummyTV/releases/download/${encodeURIComponent(release.tag_name)}/${encodeURIComponent(name)}`;
  if (!asset || asset.browser_download_url !== expected) throw new Error(`Official APK ${name} is not uploaded`);
  return { tag_name: release.tag_name, draft: false, prerelease: false, assets: [{ name, state: 'uploaded', browser_download_url: expected }] };
}
export async function generate(path = 'site/release.json') {
  const headers = { 'Accept': 'application/vnd.github+json', 'User-Agent': 'YummyTV-Pages-release-metadata', 'X-GitHub-Api-Version': '2022-11-28' };
  if (process.env.GITHUB_TOKEN) headers.Authorization = `Bearer ${process.env.GITHUB_TOKEN}`;
  const response = await fetch(API, { headers, signal: AbortSignal.timeout(15000), redirect: 'error' });
  if (!response.ok) throw new Error(`GitHub returned HTTP ${response.status}`);
  const release = selectRelease(await response.json());
  await writeFile(path, JSON.stringify({ generated_at: new Date().toISOString(), release }, null, 2) + '\n');
  console.log(`Prepared ${release.tag_name} from GitHub Releases`);
}
if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  generate().catch((error) => { console.error(error.message); process.exitCode = 1; });
}
