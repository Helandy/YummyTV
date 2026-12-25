(() => {
  'use strict';
  const RELEASE_PAGE = 'https://github.com/Helandy/YummyTV/releases/latest';
  const API_RELEASE = 'https://api.github.com/repos/Helandy/YummyTV/releases/latest';
  const CLOCK_SKEW_MS = 15 * 60 * 1000;
  const TAG_PATTERN = /^v?\d+(?:\.\d+){1,3}(?:[-.][A-Za-z0-9]+)*$/;
  const APK_PATTERN = /^YummyTV-\d+(?:\.\d+){1,3}(?:[-.][A-Za-z0-9]+)*-release\.apk$/;
  const IPA_PATTERN = /^YummyTV-[A-Za-z0-9._-]+\.ipa$/i;
  const LANG_KEY = 'yummytv_site_lang';
  const $all = (selector) => Array.from(document.querySelectorAll(selector));

  const I18N_EN = {
    'page.title': 'YummyTV — your anime, your screen',
    skip: 'Skip to content',
    'nav.interface': 'Interface',
    'nav.features': 'Features',
    'nav.install': 'Install',
    'nav.support': 'Support',
    'header.download': 'Download',
    'hero.overline': 'UNOFFICIAL YUMMYANIME CLIENT',
    'hero.title1': 'Your anime.',
    'hero.title2': 'Your screen.',
    'hero.desc': 'Big stories deserve the right screen. Watch your favorite titles on Android, Android TV, or iPhone — with an interface built for you.',
    'hero.cta': 'Download the app',
    'hero.explore': 'Explore the app',
    'hero.tvCaption': 'YUMMYTV / HOME',
    'hero.float1Title': 'Continue watching',
    'hero.float1Sub': 'Right where you left off',
    'hero.float2': 'Stories await',
    'hero.caption': 'BUILT FOR BIG AND SMALL SCREENS',
    'ticker.offline': 'OFFLINE',
    'ticker.watch': 'WATCH YOUR WAY',
    'showcase.overline': 'INTERFACE',
    'showcase.title1': 'One world.',
    'showcase.title2': 'Every screen.',
    'features.overline': 'FEATURES',
    'features.title1': 'Everything you need',
    'features.title2': 'for a great story.',
    'features.subtitle': 'Less friction, more time for what you actually want to watch.',
    'f1.title': 'Android, Android TV & iOS',
    'f1.desc': 'Dedicated layouts for TV remotes, D-pad, and touchscreens on Android and iPhone, plus Android TV Home and Watch Next.',
    'f2.title': 'Player & 25+ Sources',
    'f2.desc': 'Built-in Media3 / ExoPlayer with voiceover & quality selection up to 4K, gestures, Picture-in-Picture, and auto-skip intros.',
    'f3.title': 'Anime4K & Subtitles',
    'f3.desc': 'Real-time Anime4K upscaling shaders, external OpenSubtitles support, and Filler / Recap markers via Tenrai.',
    'f4.title': 'Offline & MP4 Export',
    'f4.desc': 'Download episodes to your device for offline viewing, manage the queue in Downloads, and play local files.',
    'f5.title': 'Library & Subscriptions',
    'f5.desc': 'YummyAnime account sync, watchlists, next-episode countdowns, and alerts for your favorite dubbing studios.',
    'f6.title': 'Smart Catalog & Order',
    'f6.desc': 'Filter by genre, year, studio, and director; browse franchise viewing order, top charts, and airing schedules.',
    'f7.title': 'Community Built In',
    'f7.desc': 'Spoiler-safe comments, reviews, news, blogger videos, user profiles, friends, and direct messages.',
    'f8.title': 'Tailored to You',
    'f8.desc': 'Dark and light themes, card sizes, poster quality, video scaling, and built-in GitHub Releases updates.',
    'install.overline': 'INSTALL',
    'install.title1': 'A few steps —',
    'install.title2': 'and you’re watching.',
    'install.subtitle': 'Install the APK on Android and Android TV, or sideload the build on iOS.',
    'step1.title': 'Download release',
    'step1.desc': 'APK for Android & Android TV or IPA for iOS — all builds are published in official GitHub Releases.',
    'step2.title': 'Send to device',
    'step2.desc': 'Send to TV via LocalSend, USB, or browser; install on iPhone with AltStore, SideStore, or Sideloadly.',
    'step3.title': 'Open and install',
    'step3.desc': 'Allow installation from the chosen source on Android, or trust the signing certificate in iOS Settings.',
    'dl.overline': 'READY TO WATCH?',
    'dl.title1': 'Start your',
    'dl.title2': 'next story.',
    'dl.sub': 'One APK for Android & Android TV · also available for iOS (IPA on GitHub Releases).',
    'dl.cta': 'Download for Android',
    'dl.ctaIos': 'Download for iOS',
    'dl.verify': 'Verify release on GitHub ↗',
    'support.overline': 'SUPPORT',
    'support.title1': 'Something went',
    'support.title2': 'off script?',
    'support.subtitle': 'Tell us what happened — it helps make YummyTV better.',
    'support.foundTitle': 'Found a bug?',
    'support.foundDesc': 'Describe what happened and include steps to reproduce. Reports are published to public GitHub Issues.',
    'support.privacy': 'Do not include passwords, tokens, private messages, or sensitive data.',
    'support.openIssues': 'View open issues ↗',
    'report.overline': 'PROJECT FEEDBACK',
    'report.title': 'Report an issue',
    'report.unavailable': 'Reports are accepted directly in the project’s GitHub Issues.',
    'report.formDown': 'The form is currently unavailable. You can open an issue on GitHub instead.',
    'report.fieldTitle': 'Short summary',
    'report.phTitle': 'e.g. Catalog fails to open',
    'report.fieldDevice': 'Device',
    'report.optDefault': 'Select device',
    'report.optTv': 'Android TV / TV box',
    'report.optMobile': 'Android / phone',
    'report.optIos': 'iOS / iPhone',
    'report.optOther': 'Other',
    'report.fieldVersion': 'App version',
    'report.phVersion': 'e.g. 1.33',
    'report.fieldDesc': 'What happened?',
    'report.phDesc': 'Describe the issue and steps to reproduce it',
    'report.note': 'By submitting, you publish this report publicly on GitHub.',
    'report.submit': 'Send report',
    'report.fallback': 'Or create an issue on GitHub ↗',
    'footer.line1': 'Unofficial YummyAnime client.',
    'footer.line2': 'The app does not host or distribute any content.',
    'footer.releases': 'Releases ↗',
    'footer.community': 'Community ↗',
    'footer.end': 'MADE FOR YOUR STORIES ✦',
  };

  const SLIDES_EN = {
    'screenshots/tv/home.webp': { title: 'Home', desc: 'Curated collections, seasonal picks, and quick Continue Watching right on the home screen.' },
    'screenshots/tv/details.webp': { title: 'Title Page', desc: 'Synopsis, ratings, genres, airing status, and instant episode launch.' },
    'screenshots/tv/episodes.webp': { title: 'Episodes', desc: 'Pick episodes and dubbing studios with clear watch progress.' },
    'screenshots/tv/player.webp': { title: 'Player', desc: 'Built-in player designed for TV remotes with quality and audio switching.' },
    'screenshots/tv/catalog.webp': { title: 'Catalog', desc: 'Search and filter by genre, year, and status tailored for D-pad navigation.' },
    'screenshots/tv/library.webp': { title: 'Library', desc: 'Watching, Planned, Completed lists, and history in one place.' },
    'screenshots/tv/collections.webp': { title: 'Collections', desc: 'Themed curations and community lists on the big screen.' },
    'screenshots/tv/schedule.webp': { title: 'Schedule', desc: 'Weekly release calendar for ongoing anime episodes.' },
    'screenshots/tv/viewing-order.webp': { title: 'Viewing Order', desc: 'All seasons, movies, and OVAs of a franchise in chronological order.' },
    'screenshots/mobile/home.webp': { title: 'Home', desc: 'Seasonal anime, Continue Watching, and fresh episodes from your lists.' },
    'screenshots/mobile/details.webp': { title: 'Title Page', desc: 'Poster, ratings, quick list actions, and one-tap playback.' },
    'screenshots/mobile/title-info.webp': { title: 'Title Info', desc: 'Release details, studio, tags, and related franchise entries.' },
    'screenshots/mobile/voices.webp': { title: 'Dubs & Subs', desc: 'Choose dubbing studio, subtitles, and episode in a couple of taps.' },
    'screenshots/mobile/player.webp': { title: 'Player', desc: 'Fullscreen player with touch gestures, quick seek, and Picture-in-Picture.' },
    'screenshots/mobile/player-settings.webp': { title: 'Player Settings', desc: 'Fine-tune quality, playback speed, intro skip, and gesture controls.' },
    'screenshots/mobile/catalog.webp': { title: 'Catalog', desc: 'Fast search across the full database with filters and sorting.' },
    'screenshots/mobile/community.webp': { title: 'Community', desc: 'Comments, reviews, news, and discussions right inside the app.' },
    'screenshots/mobile/downloads.webp': { title: 'Downloads', desc: 'Save episodes to your device for offline viewing anywhere.' },
    'screenshots/mobile/profile.webp': { title: 'Profile', desc: 'Stats, watchlists, friends, and YummyAnime account sync.' },
  };

  let currentLang = 'ru';
  let currentReleaseAsset = undefined;
  let reportAvailabilityState = 'github';
  let rerenderShowcase = null;

  const ruDefaults = new Map();
  const ruPlaceholders = new Map();
  const ruTitle = document.title;

  function captureDefaults() {
    $all('[data-i18n]').forEach((node) => {
      ruDefaults.set(node, node.textContent);
    });
    $all('[data-i18n-placeholder]').forEach((node) => {
      ruPlaceholders.set(node, node.getAttribute('placeholder') || '');
    });
  }

  function updateReleaseText() {
    $all('[data-release-status]').forEach((node) => {
      if (currentReleaseAsset === undefined) {
        node.textContent = currentLang === 'en' ? 'Checking latest release…' : 'Проверяем последнюю версию…';
      } else if (currentReleaseAsset) {
        node.textContent = currentLang === 'en'
          ? `${currentReleaseAsset.tag} · latest version`
          : `${currentReleaseAsset.tag} · последняя версия`;
      } else {
        node.textContent = currentLang === 'en'
          ? 'Latest version on GitHub Releases'
          : 'Актуальная версия на GitHub Releases';
      }
    });
  }

  function updateReportAvailabilityText() {
    const availability = document.getElementById('report-availability');
    if (!availability) return;
    if (reportAvailabilityState === 'down') {
      availability.textContent = currentLang === 'en'
        ? I18N_EN['report.formDown']
        : 'Форма пока недоступна. Можно создать обращение на GitHub.';
    } else {
      availability.textContent = currentLang === 'en'
        ? I18N_EN['report.unavailable']
        : 'Обращения принимаются напрямую в GitHub Issues проекта.';
    }
  }

  function applyLanguage(lang, persist = true) {
    currentLang = lang === 'en' ? 'en' : 'ru';
    document.documentElement.lang = currentLang;
    document.title = currentLang === 'en' ? I18N_EN['page.title'] : ruTitle;

    $all('[data-i18n]').forEach((node) => {
      const key = node.dataset.i18n;
      if (currentLang === 'en' && Object.prototype.hasOwnProperty.call(I18N_EN, key)) {
        node.textContent = I18N_EN[key];
      } else if (ruDefaults.has(node)) {
        node.textContent = ruDefaults.get(node);
      }
    });

    $all('[data-i18n-placeholder]').forEach((node) => {
      const key = node.dataset.i18nPlaceholder;
      if (currentLang === 'en' && Object.prototype.hasOwnProperty.call(I18N_EN, key)) {
        node.setAttribute('placeholder', I18N_EN[key]);
      } else if (ruPlaceholders.has(node)) {
        node.setAttribute('placeholder', ruPlaceholders.get(node));
      }
    });

    $all('[data-lang-btn]').forEach((btn) => {
      const active = btn.dataset.langBtn === currentLang;
      btn.classList.toggle('is-active', active);
      btn.setAttribute('aria-pressed', String(active));
    });

    updateReleaseText();
    updateReportAvailabilityText();
    if (typeof rerenderShowcase === 'function') rerenderShowcase();

    if (persist) {
      try { localStorage.setItem(LANG_KEY, currentLang); } catch (_) { /* ignore storage errors */ }
    }
  }

  function setupLanguage() {
    captureDefaults();
    $all('[data-lang-btn]').forEach((btn) => {
      btn.addEventListener('click', () => applyLanguage(btn.dataset.langBtn, true));
    });
    let initial = 'ru';
    try {
      const param = new URLSearchParams(window.location.search).get('lang');
      const saved = localStorage.getItem(LANG_KEY);
      if (param === 'en' || param === 'ru') initial = param;
      else if (saved === 'en' || saved === 'ru') initial = saved;
    } catch (_) { /* default to ru */ }
    if (initial !== 'ru') applyLanguage(initial, false);
  }

  // Do not trust arbitrary URLs from JSON. Build the asset URL only from a validated
  // stable release tag and its matching official release APK filename.
  function officialAsset(data) {
    if (!data || data.draft === true || data.prerelease === true) return null;
    const tag = data.tag_name;
    if (typeof tag !== 'string' || !TAG_PATTERN.test(tag)) return null;
    const exactName = `YummyTV-${tag.replace(/^v/, '')}-release.apk`;
    const candidates = Array.isArray(data.assets)
      ? data.assets.filter((entry) => entry && entry.state === 'uploaded' && typeof entry.name === 'string' && APK_PATTERN.test(entry.name))
      : [];
    const asset = candidates.find((entry) => entry.name === exactName) || (candidates.length === 1 ? candidates[0] : null);
    if (!asset) return null;
    const expected = `https://github.com/Helandy/YummyTV/releases/download/${encodeURIComponent(tag)}/${encodeURIComponent(asset.name)}`;
    if (asset.browser_download_url !== expected) return null;
    const ipaCandidates = Array.isArray(data.assets)
      ? data.assets.filter((entry) => entry && entry.state === 'uploaded' && typeof entry.name === 'string' && IPA_PATTERN.test(entry.name))
      : [];
    const ipaAsset = ipaCandidates.length ? ipaCandidates[0] : null;
    let iosHref = null;
    if (ipaAsset) {
      const expectedIos = `https://github.com/Helandy/YummyTV/releases/download/${encodeURIComponent(tag)}/${encodeURIComponent(ipaAsset.name)}`;
      if (ipaAsset.browser_download_url === expectedIos) iosHref = expectedIos;
    }
    return { tag, name: asset.name, href: expected, iosHref };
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
    currentReleaseAsset = asset;
    $all('[data-download]').forEach((link) => { link.href = asset ? asset.href : RELEASE_PAGE; });
    $all('[data-download-ios]').forEach((link) => { link.href = (asset && asset.iosHref) ? asset.iosHref : RELEASE_PAGE; });
    updateReleaseText();
  }

  async function loadRelease() {
    // GitHub Pages generates release.json on every release and push to main.
    // A Docker or local checkout has no generated manifest, so the browser uses the official API.
    try {
      const manifest = await json('release.json');
      const generatedAt = Date.parse(manifest && manifest.generated_at);
      const validTime = Number.isFinite(generatedAt) && (Date.now() - generatedAt) >= -CLOCK_SKEW_MS;
      const asset = validTime ? officialAsset(manifest.release) : null;
      if (asset) return setDownload(asset);
    } catch (_) { /* use official API */ }
    try {
      const asset = officialAsset(await json(API_RELEASE));
      setDownload(asset);
    } catch (_) { setDownload(null); }
  }

  function reportApiBase() {
    const configured = window.YUMMY_SITE_CONFIG && window.YUMMY_SITE_CONFIG.reportsApi;
    if (typeof configured !== 'string' || !configured.trim()) return null;
    try {
      const url = new URL(configured.trim(), document.baseURI);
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
    if (!api) {
      reportAvailabilityState = 'github';
      updateReportAvailabilityText();
      return;
    }
    try {
      const status = await json(new URL('status', api));
      if (!status.enabled) throw new Error('disabled');
      availability.hidden = true;
      form.hidden = false;
      indicator.classList.add('is-active');
    } catch (_) {
      reportAvailabilityState = 'down';
      updateReportAvailabilityText();
      return;
    }
    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      if (!form.reportValidity()) return;
      const button = form.querySelector('button[type="submit"]');
      const fields = new FormData(form);
      const payload = Object.fromEntries(['title', 'platform', 'version', 'description', 'website'].map((key) => [key, String(fields.get(key) || '')]));
      button.disabled = true;
      setMessage(result, currentLang === 'en' ? 'Sending report…' : 'Отправляем сообщение…');
      const controller = new AbortController();
      const timer = setTimeout(() => controller.abort(), 20000);
      try {
        const response = await fetch(new URL('reports', api), {
          method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload),
          signal: controller.signal, credentials: 'omit',
        });
        const body = await response.json().catch(() => ({}));
        if (!response.ok) {
          const msg = currentLang === 'en'
            ? (response.status === 429 ? 'Too many requests. Please try later.' : (response.status === 400 ? 'Please check the form fields.' : 'Failed to send report. Try again later.'))
            : (response.status === 429 ? 'Слишком много запросов. Попробуй позже.' : (response.status === 400 ? 'Проверь заполнение полей.' : 'Не удалось отправить сообщение. Попробуй позже.'));
          throw new Error(msg);
        }
        form.reset();
        // URL is output as text, not inserted as HTML; accept only the configured public repository.
        result.textContent = currentLang === 'en' ? 'Report sent. ' : 'Сообщение отправлено. ';
        if (typeof body.issueUrl === 'string' && /^https:\/\/github\.com\/Helandy\/YummyTV\/issues\/\d+$/.test(body.issueUrl)) {
          const link = document.createElement('a');
          link.href = body.issueUrl; link.target = '_blank'; link.rel = 'noopener noreferrer';
          link.textContent = currentLang === 'en' ? 'Open issue ↗' : 'Открыть обращение ↗';
          result.appendChild(link);
        }
      } catch (error) { setMessage(result, error instanceof Error ? error.message : (currentLang === 'en' ? 'Failed to send report.' : 'Не удалось отправить сообщение.')); }
      finally { clearTimeout(timer); button.disabled = false; }
    });
  }

  function setupShowcase() {
    const stage = document.querySelector('[data-showcase-stage]');
    if (!stage) return;

    const tabs = $all('[data-platform-tab]');
    const panels = new Map();
    const slidesByPlatform = new Map();

    $all('[data-platform-panel]').forEach((panel) => {
      const platform = panel.dataset.platformPanel;
      panels.set(platform, panel);
      const buttons = Array.from(panel.querySelectorAll('.slider-dot'));
      slidesByPlatform.set(platform, buttons.map((button, index) => ({
        index,
        button,
        src: button.dataset.src || '',
        width: Number(button.dataset.width) || 1920,
        height: Number(button.dataset.height) || 1080,
        title: button.dataset.title || '',
        desc: button.dataset.desc || '',
        landscape: button.dataset.orientation === 'landscape',
      })));
    });

    const chipNode = stage.querySelector('[data-stage-chip]');
    const titleNode = stage.querySelector('[data-stage-title]');
    const descNode = stage.querySelector('[data-stage-desc]');
    const counterNode = stage.querySelector('[data-stage-counter]');
    const tvStage = stage.querySelector('[data-tv-stage]');
    const tvImg = stage.querySelector('[data-tv-img]');
    const tvCaption = stage.querySelector('[data-tv-caption]');
    const mobileStage = stage.querySelector('[data-mobile-stage]');
    const mobileImg = stage.querySelector('[data-mobile-img]');
    const peekPrevImg = stage.querySelector('[data-peek-prev-img]');
    const peekNextImg = stage.querySelector('[data-peek-next-img]');
    const viewport = stage.querySelector('[data-stage-viewport]');

    const lightbox = document.getElementById('lightbox');
    const lbChip = lightbox ? lightbox.querySelector('[data-lightbox-chip]') : null;
    const lbTitle = lightbox ? lightbox.querySelector('[data-lightbox-title]') : null;
    const lbCounter = lightbox ? lightbox.querySelector('[data-lightbox-counter]') : null;
    const lbImg = lightbox ? lightbox.querySelector('[data-lightbox-img]') : null;
    const lbDesc = lightbox ? lightbox.querySelector('[data-lightbox-desc]') : null;
    const lbBody = lightbox ? lightbox.querySelector('[data-lightbox-body]') : null;

    const state = {
      platform: 'mobile',
      indexByPlatform: { tv: 0, mobile: 0, ios: 0 },
    };

    const platformLabel = (platform) => (platform === 'tv' ? 'ANDROID TV' : platform === 'ios' ? 'IOS' : 'ANDROID');
    const formatCounter = (index, total) => `${String(index + 1).padStart(2, '0')} / ${String(total).padStart(2, '0')}`;

    function slideCopy(slide) {
      if (currentLang === 'en' && Object.prototype.hasOwnProperty.call(SLIDES_EN, slide.src)) {
        return SLIDES_EN[slide.src];
      }
      return { title: slide.title, desc: slide.desc };
    }

    function currentSlides() {
      return slidesByPlatform.get(state.platform) || [];
    }

    function currentIndex() {
      return state.indexByPlatform[state.platform] || 0;
    }

    function updateLightbox() {
      if (!lightbox || !lightbox.open) return;
      const slides = currentSlides();
      const idx = currentIndex();
      const slide = slides[idx];
      if (!slide) return;
      const copy = slideCopy(slide);
      if (lbChip) lbChip.textContent = platformLabel(state.platform);
      if (lbTitle) lbTitle.textContent = copy.title;
      if (lbCounter) lbCounter.textContent = formatCounter(idx, slides.length);
      if (lbImg) {
        lbImg.src = slide.src;
        lbImg.width = slide.width;
        lbImg.height = slide.height;
        lbImg.alt = `${copy.title} — ${platformLabel(state.platform)}`;
      }
      if (lbDesc) lbDesc.textContent = copy.desc;
    }

    function render() {
      const platform = state.platform;
      const slides = currentSlides();
      if (!slides.length) return;
      const idx = ((currentIndex() % slides.length) + slides.length) % slides.length;
      state.indexByPlatform[platform] = idx;
      const slide = slides[idx];
      const copy = slideCopy(slide);
      const label = platformLabel(platform);

      stage.dataset.platform = platform;
      if (chipNode) chipNode.textContent = label;
      if (titleNode) titleNode.textContent = copy.title;
      if (descNode) descNode.textContent = copy.desc;
      if (counterNode) counterNode.textContent = formatCounter(idx, slides.length);

      tabs.forEach((tab) => {
        const active = tab.dataset.platformTab === platform;
        tab.classList.toggle('is-active', active);
        tab.setAttribute('aria-selected', String(active));
      });

      panels.forEach((panel, key) => {
        panel.hidden = key !== platform;
      });

      slides.forEach((entry, i) => {
        const active = i === idx;
        const entryCopy = slideCopy(entry);
        entry.button.classList.toggle('is-active', active);
        entry.button.setAttribute('title', entryCopy.title);
        entry.button.setAttribute('aria-label', entryCopy.title);
        if (active) {
          entry.button.setAttribute('aria-current', 'true');
        } else {
          entry.button.removeAttribute('aria-current');
        }
      });

      if (platform === 'tv') {
        if (tvStage) tvStage.hidden = false;
        if (mobileStage) mobileStage.hidden = true;
        if (tvImg) {
          tvImg.src = slide.src;
          tvImg.alt = `${copy.title} — Android TV`;
        }
        if (tvCaption) tvCaption.textContent = `YUMMYTV / ${copy.title.toUpperCase()}`;
      } else {
        if (tvStage) tvStage.hidden = true;
        if (mobileStage) {
          mobileStage.hidden = false;
          mobileStage.classList.toggle('is-landscape', slide.landscape);
        }
        if (mobileImg) {
          mobileImg.src = slide.src;
          mobileImg.width = slide.width;
          mobileImg.height = slide.height;
          mobileImg.alt = `${copy.title} — ${platform === 'ios' ? 'iOS' : 'Android'}`;
        }
        const prevSlide = slides[(idx - 1 + slides.length) % slides.length];
        const nextSlide = slides[(idx + 1) % slides.length];
        if (peekPrevImg && prevSlide) peekPrevImg.src = prevSlide.src;
        if (peekNextImg && nextSlide) peekNextImg.src = nextSlide.src;
      }

      updateLightbox();
    }

    function step(delta) {
      const slides = currentSlides();
      if (!slides.length) return;
      state.indexByPlatform[state.platform] = (currentIndex() + delta + slides.length) % slides.length;
      render();
    }

    function openLightbox(platform, index) {
      if (!lightbox || typeof lightbox.showModal !== 'function') return;
      if (platform && slidesByPlatform.has(platform)) {
        state.platform = platform;
        if (Number.isInteger(index)) state.indexByPlatform[platform] = index;
        render();
      }
      if (!lightbox.open) lightbox.showModal();
      updateLightbox();
    }

    tabs.forEach((tab) => {
      tab.addEventListener('click', () => {
        const nextPlatform = tab.dataset.platformTab;
        if (!nextPlatform || !slidesByPlatform.has(nextPlatform)) return;
        state.platform = nextPlatform;
        render();
      });
    });

    slidesByPlatform.forEach((slides, platform) => {
      slides.forEach((entry) => {
        entry.button.addEventListener('click', () => {
          state.platform = platform;
          state.indexByPlatform[platform] = entry.index;
          render();
        });
      });
    });

    stage.querySelectorAll('[data-stage-prev]').forEach((btn) => btn.addEventListener('click', () => step(-1)));
    stage.querySelectorAll('[data-stage-next]').forEach((btn) => btn.addEventListener('click', () => step(1)));
    stage.querySelectorAll('[data-stage-zoom]').forEach((btn) => btn.addEventListener('click', () => openLightbox()));

    $all('[data-open-lightbox]').forEach((trigger) => {
      trigger.addEventListener('click', () => {
        const platform = trigger.dataset.openLightbox || 'tv';
        const index = Number.parseInt(trigger.dataset.openIndex || '0', 10);
        openLightbox(platform, Number.isFinite(index) ? index : 0);
      });
    });

    if (lightbox) {
      const closeBtn = lightbox.querySelector('[data-lightbox-close]');
      const prevBtn = lightbox.querySelector('[data-lightbox-prev]');
      const nextBtn = lightbox.querySelector('[data-lightbox-next]');
      if (closeBtn) closeBtn.addEventListener('click', () => lightbox.close());
      if (prevBtn) prevBtn.addEventListener('click', () => step(-1));
      if (nextBtn) nextBtn.addEventListener('click', () => step(1));
      lightbox.addEventListener('click', (event) => {
        if (event.target === lightbox) lightbox.close();
      });
    }

    function attachSwipe(target) {
      if (!target) return;
      let startX = 0;
      let startY = 0;
      target.addEventListener('touchstart', (event) => {
        if (event.touches.length !== 1) return;
        startX = event.touches[0].clientX;
        startY = event.touches[0].clientY;
      }, { passive: true });
      target.addEventListener('touchend', (event) => {
        if (!event.changedTouches.length) return;
        const dx = event.changedTouches[0].clientX - startX;
        const dy = event.changedTouches[0].clientY - startY;
        if (Math.abs(dx) > 44 && Math.abs(dx) > Math.abs(dy) * 1.2) {
          step(dx < 0 ? 1 : -1);
        }
      }, { passive: true });
    }

    attachSwipe(viewport);
    attachSwipe(lbBody);

    document.addEventListener('keydown', (event) => {
      if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return;
      const inLightbox = Boolean(lightbox && lightbox.open);
      const section = document.getElementById('screenshots');
      const inShowcase = Boolean(section && section.contains(document.activeElement));
      if (!inLightbox && !inShowcase) return;
      event.preventDefault();
      step(event.key === 'ArrowRight' ? 1 : -1);
    });

    rerenderShowcase = render;
    render();
  }

  setupLanguage();
  loadRelease();
  setupReport();
  setupShowcase();
})();
