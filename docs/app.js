(() => {
  const I18N = {
    en: {
      nav_privacy: "Privacy Policy",
      eyebrow: "Material 3 Expressive · 100% Local-First · Android 8+",
      hero_title: "Your Garmin data, glanceable in 2 seconds.",
      hero_lead:
        "Organic Material 3 Expressive visuals, spring physics, Readiness, Fitness Age, Health Radar, and Habit Correlations — zero walls of text, zero cloud servers, zero ads.",
      cta_download: "Download Latest APK",
      cta_source: "View Source on GitHub",
      release_checking: "Checking GitHub Releases…",
      release_found: "Latest signed release: {ver} ({asset})",
      release_fallback: "Download directly from GitHub Releases (Filmowca/Garnew).",
      lab_title: "Live Theme Studio",
      mode_light: "Light",
      mode_dark: "Dark",
      feat_1_title: "Glanceable First",
      feat_1_desc:
        "Hero rings, wavy progress bars, tornado pillar charts, and 3–6 word micro-captions — tap any card for deeper BottomSheet context.",
      feat_2_title: "Expressive Spring Motion",
      feat_2_desc:
        "Bouncy spatial springs, shape-morphing chips, touch-scrubbable charts with haptics, and subtle organic Scallop hero shapes.",
      feat_3_title: "Zero Tracking · Keystore",
      feat_3_desc:
        "No ads, no analytics, allowBackup disabled, and AES-256-GCM Android Keystore encryption for your Garmin Personal API key.",
      phone_demo_badge: "Demo",
      tab_today: "Today",
      tab_health: "Health",
      tab_journal: "Journal",
      tab_trends: "Trends",
      footer_disclaimer:
        "Garnew is an independent informational wellness project not affiliated with Garmin Ltd. Not medical advice or a medical device. Copyright © 2026 Filmowca (Source-Available — Free for Personal Use).",
      m_readiness: "Readiness",
      m_short_ok: "Great base for movement",
      m_short_rec: "Recovery mode active",
      m_move: "Movement",
      m_sleep: "Sleep",
      m_debt: "Debt: 25m",
      m_radar_caution: "Mild strain",
      m_bedtime: "Bedtime: 22:45",
      m_quick: "Quick check-in",
      m_age_title: "Fitness Age",
      m_age_val: "30.4",
      m_age_delta: "-1.7 yrs",
      m_age_pace: "0.86x ↓",
      m_pillars: "5 Wellness Pillars",
      m_p1: "Resting Heart Rate",
      m_p2: "Daily Steps",
      m_p3: "Sleep Regularity",
      m_radar_title: "Health Radar · 3/5 OK",
      m_recovery_off: "Recovery Mode",
      m_recovery_on: "Recovery Active ✓",
      m_tags: ["Walk", "Magnesium", "Late dinner", "Alcohol", "Coffee >3PM"],
      m_what_works: "What works for you",
      m_with: "With",
      m_without: "Without",
      m_pending: "Collecting · 2/4 days",
      m_trends_sleep: "7h 18m · Steady rhythm",
      m_trends_hrv: "HRV 56 · All in baseline",
      m_details: "Details",
      m_sheet_title: "Today's insight",
      m_sheet_body:
        "Overnight HRV (56 ms) and resting heart rate (55 bpm) sit in your healthy 30-day range. Heading to bed near 22:45 keeps your rhythm steady.",
      m_close: "Close"
    },
    pl: {
      nav_privacy: "Polityka prywatności",
      eyebrow: "Material 3 Expressive · 100% Local-First · Android 8+",
      hero_title: "Dane z Garmina czytelne w 2 sekundy.",
      hero_lead:
        "Organiczny design Material 3 Expressive, sprężynowe animacje, Gotowość, Wiek Sprawnościowy, Radar Zdrowia i Korelacje Nawyków — zero ścian tekstu, zero chmury, zero reklam.",
      cta_download: "Pobierz najnowsze APK",
      cta_source: "Zobacz kod na GitHubie",
      release_checking: "Sprawdzanie GitHub Releases…",
      release_found: "Najnowsze podpisane wydanie: {ver} ({asset})",
      release_fallback: "Pobierz bezpośrednio z GitHub Releases (Filmowca/Garnew).",
      lab_title: "Studio Motywów na żywo",
      mode_light: "Jasny",
      mode_dark: "Ciemny",
      feat_1_title: "Najpierw obraz",
      feat_1_desc:
        "Pierścienie Hero, falowane paski, wykresy filarów i krótkie mikro-podpisy (3–6 słów) — szczegóły otwierają się w BottomSheet po kliknięciu.",
      feat_2_title: "Sprężynowa fizyka M3",
      feat_2_desc:
        "Płynne sprężyny przestrzenne, morfujące pigułki, dotykowe wykresy z haptyką i organiczne kształty Scallop.",
      feat_3_title: "Zero śledzenia · Keystore",
      feat_3_desc:
        "Brak reklam i analityki, wyłączony allowBackup oraz szyfrowanie klucza Garmin Personal API w Android Keystore.",
      phone_demo_badge: "Demo",
      tab_today: "Dziś",
      tab_health: "Zdrowie",
      tab_journal: "Dziennik",
      tab_trends: "Trendy",
      footer_disclaimer:
        "Garnew to niezależny projekt informacyjny (wellness) niepowiązany z Garmin Ltd. Nie stanowi porady ani wyrobu medycznego. Copyright © 2026 Filmowca (Source-Available — Free for Personal Use).",
      m_readiness: "Gotowość",
      m_short_ok: "Świetna baza na ruch",
      m_short_rec: "Aktywny Tryb Regeneracji",
      m_move: "Ruch",
      m_sleep: "Sen",
      m_debt: "Dług: 25m",
      m_radar_caution: "Obciążenie",
      m_bedtime: "Pora snu: 22:45",
      m_quick: "Szybki check-in",
      m_age_title: "Wiek Sprawnościowy",
      m_age_val: "30,4",
      m_age_delta: "-1,7 roku",
      m_age_pace: "0,86x ↓",
      m_pillars: "5 filarów formy",
      m_p1: "Tętno spoczynkowe",
      m_p2: "Codzienne kroki",
      m_p3: "Regularność snu",
      m_radar_title: "Radar Zdrowia · 3/5 OK",
      m_recovery_off: "Tryb Regeneracji",
      m_recovery_on: "Regeneracja aktywna ✓",
      m_tags: ["Spacer", "Magnez", "Późna kolacja", "Alkohol", "Kawa >15:00"],
      m_what_works: "Co na Ciebie działa",
      m_with: "Z tagiem",
      m_without: "Bez",
      m_pending: "Zbieranie · 2/4 dni",
      m_trends_sleep: "7h 18m · Stabilny rytm",
      m_trends_hrv: "HRV 56 · W Twojej normie",
      m_details: "Szczegóły",
      m_sheet_title: "Dzisiejsze podsumowanie",
      m_sheet_body:
        "Nocne HRV (56 ms) i tętno spoczynkowe (55 bpm) mieszczą się w Twojej 30-dniowej bazie. Położenie się ok. 22:45 utrzyma świetny rytm.",
      m_close: "Zamknij"
    }
  };

  let lang = navigator.language && navigator.language.toLowerCase().startsWith("pl") ? "pl" : "en";
  let activeTab = "today";
  let recoveryMode = false;
  let selectedTags = new Set([0, 1]);
  let showSheet = false;
  let periodDays = 7;
  let latestReleaseInfo = null;

  const htmlEl = document.documentElement;
  const screenEl = document.getElementById("phoneScreen");
  const phoneTitleEl = document.getElementById("phoneTitle");
  const releaseMetaEl = document.getElementById("releaseMeta");
  const downloadBtn = document.getElementById("downloadBtn");

  function t(key) {
    return I18N[lang][key] || I18N.en[key] || key;
  }

  function scallopPath(lobes = 10, depth = 5.5) {
    const pts = [];
    for (let i = 0; i <= 120; i++) {
      const a = (Math.PI * 2 * i) / 120;
      const r = 48 - depth + depth * Math.cos(lobes * a);
      const x = 50 + r * Math.cos(a);
      const y = 50 + r * Math.sin(a);
      pts.push(`${i === 0 ? "M" : "L"}${x.toFixed(1)},${y.toFixed(1)}`);
    }
    return pts.join(" ") + " Z";
  }

  function wavyBarSvg(pct, color) {
    const w = 130;
    const endX = (w * pct) / 100;
    let d = `M 2 9`;
    for (let x = 2; x <= endX; x += 4) {
      const y = 9 + Math.sin(x * 0.32) * 2.8;
      d += ` L ${x.toFixed(1)} ${y.toFixed(1)}`;
    }
    return `
      <svg viewBox="0 0 ${w} 18" style="width:100%;height:14px;display:block">
        <line x1="${(endX + 4).toFixed(1)}" y1="9" x2="${w - 2}" y2="9" stroke="var(--surface-hi)" stroke-width="4" stroke-linecap="round"/>
        <path d="${d}" fill="none" stroke="${color}" stroke-width="4" stroke-linecap="round"/>
      </svg>`;
  }

  function heroRingSvg(score, color) {
    const r = 48;
    const c = 2 * Math.PI * r;
    const arcLen = c * 0.75;
    const fill = (score / 100) * arcLen;
    return `
      <svg viewBox="0 0 120 120" style="width:124px;height:124px;display:block;margin:0 auto">
        <circle cx="60" cy="60" r="${r}" fill="none" stroke="var(--surface-hi)" stroke-width="11"
          stroke-dasharray="${arcLen.toFixed(1)} ${c.toFixed(1)}" stroke-linecap="round"
          transform="rotate(135 60 60)"/>
        <circle cx="60" cy="60" r="${r}" fill="none" stroke="${color}" stroke-width="11"
          stroke-dasharray="${fill.toFixed(1)} ${c.toFixed(1)}" stroke-linecap="round"
          transform="rotate(135 60 60)"/>
        <text x="60" y="64" text-anchor="middle" fill="var(--text)" font-size="26" font-weight="800">${score}%</text>
        <text x="60" y="80" text-anchor="middle" fill="var(--muted)" font-size="9.5" font-weight="700">${t("m_readiness")}</text>
      </svg>`;
  }

  function applyTranslations() {
    htmlEl.lang = lang;
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const k = el.getAttribute("data-i18n");
      if (k && I18N[lang][k]) el.textContent = I18N[lang][k];
    });
    document.querySelectorAll("[data-lang]").forEach((btn) => {
      btn.classList.toggle("active", btn.getAttribute("data-lang") === lang);
    });
    updateReleaseMetaText();
    renderPhone();
  }

  function renderPhone() {
    const titleMap = {
      today: "Garnew",
      health: t("tab_health"),
      journal: t("tab_journal"),
      trends: t("tab_trends")
    };
    phoneTitleEl.textContent = titleMap[activeTab] || "Garnew";

    let html = "";
    if (activeTab === "today") {
      const score = recoveryMode ? 48 : 82;
      const accent = recoveryMode ? "var(--alert)" : "var(--good)";
      const pillBg = recoveryMode ? "var(--alert-bg)" : "var(--good-bg)";
      const tags = I18N[lang].m_tags;

      html = `
        <div class="app-card interactive" id="heroReadinessCard">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px">
            <span class="status-pill" style="background:var(--surface-hi);color:var(--muted)">HRV 62 ms · RHR 54</span>
            <span class="status-pill" style="background:var(--surface-hi);color:var(--primary)">? ${t("m_details")}</span>
          </div>
          ${heroRingSvg(score, accent)}
          <div style="text-align:center;margin-top:4px">
            <span class="status-pill" style="background:${pillBg};color:${accent}">
              ${recoveryMode ? "🔴" : "🟢"} ${recoveryMode ? t("m_short_rec") : t("m_short_ok")}
            </span>
          </div>
        </div>

        <div class="bento-2">
          <div class="app-card">
            <div class="micro-caption">${t("m_move")}</div>
            <div class="big-num" style="margin:4px 0 6px">${recoveryMode ? "—" : "5 420"}</div>
            ${wavyBarSvg(recoveryMode ? 100 : 72, "var(--primary)")}
            <div class="micro-caption" style="margin-top:4px">${recoveryMode ? "Paused" : "/ 7 500"}</div>
          </div>
          <div class="app-card">
            <div class="micro-caption">${t("m_sleep")}</div>
            <div class="big-num" style="margin:4px 0 4px">7h 18m</div>
            <div class="sleep-strip">
              <div style="flex:20;background:#3456a1"></div>
              <div style="flex:23;background:#7251b5"></div>
              <div style="flex:52;background:#6ba3d6"></div>
              <div style="flex:5;background:#e58c5a"></div>
            </div>
            <span class="status-pill" style="background:var(--good-bg);color:var(--good);font-size:.66rem">${t("m_debt")}</span>
          </div>
        </div>

        <div class="bento-2">
          <div class="app-card alert interactive" id="radarTileBtn" style="padding:11px 12px">
            <div style="font-size:.76rem;font-weight:800">🟡 ${t("m_radar_caution")}</div>
            <div class="micro-caption">3/5 OK</div>
          </div>
          <div class="app-card accent" style="padding:11px 12px">
            <div style="font-size:.76rem;font-weight:800">🌙 ${t("m_bedtime")}</div>
            <div class="micro-caption">${t("m_sleep")}</div>
          </div>
        </div>

        <div>
          <div class="micro-caption" style="margin:0 0 6px 4px">${t("m_quick")}</div>
          <div class="chip-wrap" style="margin-top:0">
            ${tags
              .slice(0, 4)
              .map(
                (label, idx) =>
                  `<button type="button" class="tag-chip ${selectedTags.has(idx) ? "selected" : ""}" data-tag-idx="${idx}">${selectedTags.has(idx) ? "✓ " : ""}${label}</button>`
              )
              .join("")}
          </div>
        </div>

        <div class="app-card interactive" id="ageMiniCard" style="display:flex;align-items:center;gap:12px;padding:12px 14px">
          <div class="scallop-hero" style="width:66px;height:66px;margin:0;flex-shrink:0">
            <svg class="scallop-bg" viewBox="0 0 100 100"><path d="${scallopPath(10, 6)}" fill="var(--good-bg)"/></svg>
            <div class="scallop-content" style="font-size:1.15rem;font-weight:800;color:var(--good)">${t("m_age_val")}</div>
          </div>
          <div style="flex:1">
            <div style="font-size:.86rem;font-weight:800">${t("m_age_title")}</div>
            <div style="display:flex;gap:6px;margin-top:5px">
              <span class="status-pill" style="background:var(--good-bg);color:var(--good)">${t("m_age_delta")}</span>
              <span class="status-pill" style="background:var(--surface-hi);color:var(--good)">${t("m_age_pace")}</span>
            </div>
          </div>
        </div>
      `;
    } else if (activeTab === "health") {
      html = `
        <div class="app-card accent" style="text-align:center">
          <div class="scallop-hero">
            <svg class="scallop-bg" viewBox="0 0 100 100"><path d="${scallopPath(12, 5.5)}" fill="var(--good-bg)"/></svg>
            <div class="scallop-content">
              <div style="font-size:1.9rem;font-weight:800;color:var(--good)">${t("m_age_val")}</div>
              <div style="font-size:.68rem;font-weight:700;color:var(--good)">${t("m_age_delta")}</div>
            </div>
          </div>
          <span class="status-pill" style="background:var(--bg);color:var(--text)">${t("m_age_pace")}</span>
        </div>

        <div class="app-card">
          <h4>${t("m_pillars")}</h4>
          <div class="diverging-row">
            <div class="diverging-top"><span>${t("m_p1")}</span><span style="color:var(--good)">-1.2</span></div>
            <div class="diverging-track">
              <div class="diverging-fill" style="right:50%;width:34%;background:var(--good)"></div>
              <div class="diverging-center"></div>
            </div>
          </div>
          <div class="diverging-row">
            <div class="diverging-top"><span>${t("m_p2")}</span><span style="color:var(--good)">-1.0</span></div>
            <div class="diverging-track">
              <div class="diverging-fill" style="right:50%;width:28%;background:var(--good)"></div>
              <div class="diverging-center"></div>
            </div>
          </div>
          <div class="diverging-row">
            <div class="diverging-top"><span>${t("m_p3")}</span><span style="color:var(--alert)">+0.5</span></div>
            <div class="diverging-track">
              <div class="diverging-fill" style="left:50%;width:18%;background:var(--alert)"></div>
              <div class="diverging-center"></div>
            </div>
          </div>
        </div>

        <div class="app-card">
          <h4>${t("m_radar_title")}</h4>
          <div class="micro-caption">HRV 48 ms (-22%)</div>
          <div class="norm-bar"><div class="norm-band"></div><div class="norm-dot" style="left:22%;background:var(--alert)"></div></div>
          <button type="button" id="recoveryToggleBtn" class="pill-btn ${recoveryMode ? "active" : ""}" style="margin-top:10px;border:1px solid var(--border);width:100%">
            ${recoveryMode ? t("m_recovery_on") : t("m_recovery_off")}
          </button>
        </div>
      `;
    } else if (activeTab === "journal") {
      const tags = I18N[lang].m_tags;
      html = `
        <div class="app-card" style="padding:10px">
          <div class="day-strip">
            ${[18, 19, 20, 21, 22, 23, 24]
              .map(
                (d, i) =>
                  `<div class="day-pill ${i === 6 ? "today" : ""}">${d}<div class="day-dot" style="opacity:${i < 6 ? 1 : 0.35}"></div></div>`
              )
              .join("")}
          </div>
        </div>

        <div class="app-card">
          <h4>${t("m_quick")}</h4>
          <div class="chip-wrap">
            ${tags
              .map(
                (label, idx) =>
                  `<button type="button" class="tag-chip ${selectedTags.has(idx) ? "selected" : ""}" data-tag-idx="${idx}">${selectedTags.has(idx) ? "✓ " : ""}${label}</button>`
              )
              .join("")}
          </div>
        </div>

        <div class="app-card">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <strong style="font-size:.86rem">${tags[0]}</strong>
            <span class="status-pill" style="background:var(--good-bg);color:var(--good)">+11%</span>
          </div>
          <div class="comp-bar"><span>${t("m_with")}</span><div class="comp-track"><div class="comp-fill" style="width:82%;background:var(--good)"></div></div></div>
          <div class="comp-bar"><span>${t("m_without")}</span><div class="comp-track"><div class="comp-fill" style="width:64%;background:var(--muted)"></div></div></div>
        </div>

        <div class="app-card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px">
            <strong style="font-size:.82rem">${tags[3]}</strong>
            <span class="micro-caption">${t("m_pending")}</span>
          </div>
          ${wavyBarSvg(50, "var(--primary)")}
        </div>
      `;
    } else {
      const bars = periodDays === 7 ? [64, 72, 58, 76, 68, 55, 66] : [60, 70, 62, 74, 58, 68, 72, 64, 52, 68, 75, 66];
      html = `
        <div style="display:flex;justify-content:flex-end">
          <div class="mode-switch">
            <button type="button" class="pill-btn ${periodDays === 7 ? "active" : ""}" id="p7Btn">7D</button>
            <button type="button" class="pill-btn ${periodDays === 30 ? "active" : ""}" id="p30Btn">30D</button>
          </div>
        </div>

        <div class="app-card">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <h4>${t("m_trends_sleep")}</h4>
            <span class="status-pill interactive" id="trendDetailBtn" style="background:var(--surface-hi);color:var(--primary);cursor:pointer">?</span>
          </div>
          <svg viewBox="0 0 280 90" style="width:100%;height:88px;margin-top:8px">
            <line x1="0" y1="22" x2="280" y2="22" stroke="var(--primary)" stroke-dasharray="4 4" stroke-width="1.5"/>
            ${bars
              .map((h, i) => {
                const slot = 264 / bars.length;
                const bw = Math.max(10, slot * 0.65);
                return `<rect x="${(8 + i * slot).toFixed(1)}" y="${90 - h}" width="${bw.toFixed(1)}" height="${h}" rx="5" fill="var(--primary)" opacity="${0.55 + (i % 3) * 0.15}"/>`;
              })
              .join("")}
          </svg>
        </div>

        <div class="app-card">
          <h4>${t("m_trends_hrv")}</h4>
          <svg viewBox="0 0 280 90" style="width:100%;height:88px;margin-top:8px">
            <rect x="0" y="24" width="280" height="34" rx="8" fill="var(--good)" opacity="0.16"/>
            <polyline fill="none" stroke="var(--good)" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"
              points="10,44 54,34 98,38 142,29 186,44 230,50 270,38"/>
            <circle cx="270" cy="38" r="5.5" fill="var(--good)" stroke="#fff" stroke-width="2"/>
          </svg>
        </div>
      `;
    }

    if (showSheet) {
      html += `
        <div class="sheet-backdrop">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px">
            <strong style="font-size:.9rem">${t("m_sheet_title")}</strong>
            <button type="button" id="closeSheetBtn" class="pill-btn active">${t("m_close")}</button>
          </div>
          <p style="font-size:.78rem;color:var(--muted);margin:0">${t("m_sheet_body")}</p>
        </div>
      `;
    }

    screenEl.innerHTML = html;

    // Bind dynamic handlers
    const heroCard = document.getElementById("heroReadinessCard");
    if (heroCard) heroCard.addEventListener("click", () => { showSheet = true; renderPhone(); });
    const trendDetail = document.getElementById("trendDetailBtn");
    if (trendDetail) trendDetail.addEventListener("click", () => { showSheet = true; renderPhone(); });
    const closeSheet = document.getElementById("closeSheetBtn");
    if (closeSheet) closeSheet.addEventListener("click", () => { showSheet = false; renderPhone(); });
    const radarBtn = document.getElementById("radarTileBtn");
    if (radarBtn) radarBtn.addEventListener("click", () => switchTab("health"));
    const ageCard = document.getElementById("ageMiniCard");
    if (ageCard) ageCard.addEventListener("click", () => switchTab("health"));
    const recBtn = document.getElementById("recoveryToggleBtn");
    if (recBtn) recBtn.addEventListener("click", () => { recoveryMode = !recoveryMode; renderPhone(); });
    const p7 = document.getElementById("p7Btn");
    if (p7) p7.addEventListener("click", () => { periodDays = 7; renderPhone(); });
    const p30 = document.getElementById("p30Btn");
    if (p30) p30.addEventListener("click", () => { periodDays = 30; renderPhone(); });

    screenEl.querySelectorAll("[data-tag-idx]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const i = Number(btn.getAttribute("data-tag-idx"));
        if (selectedTags.has(i)) selectedTags.delete(i);
        else selectedTags.add(i);
        renderPhone();
      });
    });
  }

  function switchTab(tab) {
    activeTab = tab;
    showSheet = false;
    document.querySelectorAll(".nav-item").forEach((b) =>
      b.classList.toggle("active", b.getAttribute("data-tab") === tab)
    );
    renderPhone();
  }

  function updateReleaseMetaText() {
    if (latestReleaseInfo) {
      releaseMetaEl.textContent = t("release_found")
        .replace("{ver}", latestReleaseInfo.ver)
        .replace("{asset}", latestReleaseInfo.asset);
    } else {
      releaseMetaEl.textContent = t("release_fallback");
    }
  }

  async function fetchLatestRelease() {
    try {
      const resp = await fetch("https://api.github.com/repos/Filmowca/Garnew/releases/latest", {
        headers: { Accept: "application/vnd.github+json" }
      });
      if (!resp.ok) throw new Error("HTTP " + resp.status);
      const data = await resp.json();
      const assets = Array.isArray(data.assets) ? data.assets : [];
      const valid = assets.filter((a) => {
        const n = (a.name || "").toLowerCase();
        return n.endsWith(".apk") && !n.includes("-galaxy-") && !n.includes("unsigned");
      });
      const chosen =
        valid.find((a) => a.name.toLowerCase().endsWith("-github-release.apk")) ||
        valid.find((a) => a.name.toLowerCase().endsWith("-release.apk"));
      if (chosen && chosen.browser_download_url) {
        downloadBtn.href = chosen.browser_download_url;
        latestReleaseInfo = { ver: data.tag_name || "v1.0.0", asset: chosen.name };
      }
    } catch (_) {
      latestReleaseInfo = null;
    }
    updateReleaseMetaText();
  }

  document.querySelectorAll("[data-lang]").forEach((btn) => {
    btn.addEventListener("click", () => {
      lang = btn.getAttribute("data-lang") || "en";
      applyTranslations();
    });
  });

  document.querySelectorAll("[data-palette-btn]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const p = btn.getAttribute("data-palette-btn");
      htmlEl.setAttribute("data-palette", p);
      document.querySelectorAll("[data-palette-btn]").forEach((b) => b.classList.toggle("active", b === btn));
    });
  });

  document.querySelectorAll("[data-mode-btn]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const m = btn.getAttribute("data-mode-btn");
      htmlEl.setAttribute("data-mode", m);
      document.querySelectorAll("[data-mode-btn]").forEach((b) => b.classList.toggle("active", b === btn));
    });
  });

  document.querySelectorAll(".nav-item").forEach((btn) => {
    btn.addEventListener("click", () => switchTab(btn.getAttribute("data-tab") || "today"));
  });

  applyTranslations();
  fetchLatestRelease();
})();
