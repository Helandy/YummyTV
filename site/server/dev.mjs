// Local preview only. Production uses the separate nginx and API containers.
import http from 'node:http';
import { readFile, stat } from 'node:fs/promises';
import { dirname, extname, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';
import { createHandler, readConfig } from './server.mjs';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const api = createHandler(readConfig());
const types = { '.html': 'text/html; charset=utf-8', '.css': 'text/css; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.json': 'application/json; charset=utf-8', '.png': 'image/png', '.webp': 'image/webp', '.txt': 'text/plain; charset=utf-8' };
const server = http.createServer(async (req, res) => {
  let url;
  try { url = new URL(req.url || '/', 'http://localhost'); } catch (_) { res.writeHead(400).end(); return; }
  if (url.pathname.startsWith('/api/')) return api(req, res);
  if (req.method !== 'GET' && req.method !== 'HEAD') { res.writeHead(405).end(); return; }
  let path;
  try { path = resolve(root, `.${decodeURIComponent(url.pathname === '/' ? '/index.html' : url.pathname)}`); } catch (_) { res.writeHead(400).end(); return; }
  if (!path.startsWith(root + sep)) { res.writeHead(403).end(); return; }
  try {
    if (!(await stat(path)).isFile()) throw new Error('not a file');
    const bytes = await readFile(path);
    res.writeHead(200, { 'Content-Type': types[extname(path)] || 'application/octet-stream', 'X-Content-Type-Options': 'nosniff' });
    res.end(req.method === 'HEAD' ? undefined : bytes);
  } catch (_) { res.writeHead(404).end('Not found'); }
});
const port = Number(process.env.PORT || 4173);
server.listen(port, '0.0.0.0', () => console.log(`YummyTV site preview listening on ${port}; report API ${readConfig().enabled ? 'enabled' : 'disabled'}`));
