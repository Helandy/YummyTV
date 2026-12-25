/* Optional report API endpoint (must end in /api/):
   - null: disabled (default for static GitHub Pages — no /api/status requests, directs users to GitHub Issues).
   - 'api/': same-origin backend (Docker / local dev.mjs).
   - 'https://api.example.org/api/': separate HTTPS backend.
   Never put tokens or other secrets in this file. */
window.YUMMY_SITE_CONFIG = { reportsApi: null };
