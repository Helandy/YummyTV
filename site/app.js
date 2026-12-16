(() => {
  'use strict';
  const RELEASE_PAGE = 'https://github.com/Helandy/YummyTV/releases/latest';
  const API_RELEASE = 'https://api.github.com/repos/Helandy/YummyTV/releases/latest';
  const MAX_MANIFEST_AGE = 26 * 60 * 60 * 1000;
  const $all = (selector) => Array.from(document.querySelectorAll(selector));

  // Do not trust arbitrary URLs from JSON. Build the asset URL only from a validated
  // stable release tag and its exactly matching official APK filename.
  function officialAsset(data) {
    if (!data || data.draft === true || data.prerelease === true) return null;
    const tag = data.tag_name;
    if (typeof tag !== 'string' || !/^v?\d+(?:\.\d+){1,3}(?:[-.][A-Za-z0-9]+)*$/.test(tag)) return null;
    const name = `YummyTV-${tag.replace(/^v/, '')}-release.apk`;
    const asset = Array.isArray(data.assets) ? data.assets.find((entry) => entry && entry.name === name && entry.state === 'uploaded') : null;
    if (!asset) return null;
    const expected = `https://github.com/Helandy/YummyTV/releases/download/${encodeURIComponent(tag)}/${encodeURIComponent(name)}`;
    if (asset.browser_download_url !== expected) return null;
    return { tag, name, href: expected };
  }

  async function json(url, timeout = 8000) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeout);
    try {
      const response = await fetch(url, { signal: controller.signal, cache: 'no-store', credentials: 'omit' });
      if (!response.ok) throw new Error('unavailable');
      return await response.json();
    } finally { clearTimeout(timer); }
  }

  function setDownload(asset) {
    $all('[data-download]').forEach((link) => { link.href = asset ? asset.href : RELEASE_PAGE; });
    $all('[data-release-status]').forEach((node) => {
      node.textContent = asset ? `${asset.tag} · официальный APK` : 'Актуальная версия на GitHub Releases';
    });
  }

  async function loadRelease() {
    // GitHub Pages generates this file on every release and on a schedule. A Docker
    // checkout has no generated manifest, so the browser uses the official API.
    try {
      const manifest = await json('release.json');
      const age = Date.now() - Date.parse(manifest.generated_at);
      const asset = age >= 0 && age <= MAX_MANIFEST_AGE ? officialAsset(manifest.release) : null;
      if (asset) return setDownload(asset);
    } catch (_) { /* use official API */ }
    try {
      const asset = officialAsset(await json(API_RELEASE));
      setDownload(asset);
    } catch (_) { setDownload(null); }
  }

  function reportApiBase() {
    const configured = window.YUMMY_SITE_CONFIG && window.YUMMY_SITE_CONFIG.reportsApi;
    try {
      const url = new URL(configured || 'api/', document.baseURI);
      const loopback = ['localhost', '127.0.0.1', '[::1]'].includes(url.hostname);
      if (url.protocol !== 'https:' && !(url.protocol === 'http:' && loopback)) return null;
      if (url.username || url.password || url.search || url.hash || !url.pathname.endsWith('/api/')) return null;
      return url;
    } catch (_) { return null; }
  }

  function setMessage(node, text) { node.textContent = text; }

  async function setupReport() {
    const api = reportApiBase();
    const availability = document.getElementById('report-availability');
    const result = document.getElementById('report-result');
    const form = document.getElementById('report-form');
    const indicator = document.querySelector('.report-indicator');
    if (!api) { setMessage(availability, 'Форма пока недоступна. Можно создать обращение на GitHub.'); return; }
    try {
      const status = await json(new URL('status', api));
      if (!status.enabled) throw new Error('disabled');
      availability.hidden = true;
      form.hidden = false;
      indicator.classList.add('is-active');
    } catch (_) {
      setMessage(availability, 'Форма пока недоступна. Можно создать обращение на GitHub.');
      return;
    }
    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!form.reportValidity()) return;
      const button = form.querySelector('button[type="submit"]');
      const fields = new FormData(form);
      const payload = Object.fromEntries(['title', 'platform', 'version', 'description', 'website'].map((key) => [key, String(fields.get(key) || '')]));
      button.disabled = true;
      setMessage(result, 'Отправляем сообщение…');
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 20000);
      try {
        const response = await fetch(new URL('reports', api), {
          method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload),
          signal: controller.signal, credentials: 'omit',
        });
        const body = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(response.status === 429 ? 'Слишком много запросов. Попробуй позже.' : (response.status === 400 ? 'Проверь заполнение полей.' : 'Не удалось отправить сообщение. Попробуй позже.'));
        form.reset();
        // URL is output as text, not inserted as HTML; accept only the configured public repository.
        result.textContent = 'Сообщение отправлено. ';
        if (typeof body.issueUrl === 'string' && /^https:\/\/github\.com\/Helandy\/YummyTV\/issues\/\d+$/.test(body.issueUrl)) {
          const link = document.createElement('a');
          link.href = body.issueUrl; link.target = '_blank'; link.rel = 'noopener noreferrer';
          link.textContent = 'Открыть обращение ↗'; result.appendChild(link);
        }
      } catch (error) { setMessage(result, error instanceof Error ? error.message : 'Не удалось отправить сообщение.'); }
      finally { clearTimeout(timer); button.disabled = false; }
    });
  }
  loadRelease();
  setupReport();
})();
