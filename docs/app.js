(() => {
  const I18N = {
    en: {
      nav_privacy: "Privacy Policy",
      eyebrow: "100% Local-First · Material You · Android 8+",
      hero_title: "Your Garmin data, finally in calm human language.",
      hero_lead:
        "Readiness, Fitness Age, Health Radar with Recovery Mode, and Habit Correlations — all computed locally on your phone with zero cloud servers, zero AI subscriptions, and zero trackers.",
      cta_download: "Download Latest APK",
      cta_source: "View Source on GitHub",
      release_checking: "Checking GitHub Releases…",
      release_found: "Latest signed release: {ver} ({asset})",
      release_fallback: "Download directly from GitHub Releases (Filmowca/Garnew).",
      lab_title: "Live Theme Studio",
      mode_light: "Light",
      mode_dark: "Dark",
      feat_1_title: "Local Statistical Engines",
      feat_1_desc:
        "Rolling 30-day baselines, Z-scores excluding sick days, 5-pillar Fitness Age, and habit correlations run deterministically on-device.",
      feat_2_title: "Garmin Watch-Ready",
      feat_2_desc:
        "Concise morning briefs and interactive Health Radar alert actions that work directly from your Garmin watch.",
      feat_3_title: "Zero Tracking · Keystore",
      feat_3_desc:
        "No ads, no analytics, allowBackup disabled, and AES-256-GCM Android Keystore encryption for your Garmin Personal API key.",
      phone_demo_badge: "Demo Mode",
      tab_today: "Today",
      tab_health: "Health",
      tab_journal: "Journal",
      tab_trends: "Trends",
      footer_disclaimer:
        "Garnew is an independent informational wellness project not affiliated with Garmin Ltd. Not medical advice or a medical device. Copyright © 2026 Filmowca (Source-Available — Free for Personal Use).",
      // Mockup strings
      m_greeting: "Good morning",
      m_rhythm: "Today's rhythm",
      m_readiness: "Readiness",
      m_movement: "Movement",
      m_sleep: "Sleep",
      m_brief_title: "In brief",
      m_brief_body:
        "Overnight HRV dipped -19% and RHR rose +5 bpm. Ease off hard training today and aim for bed around 22:30 to clear 45 min of sleep debt.",
      m_radar_title: "Health Radar • Caution 🟡",
      m_radar_body: "HRV and RHR shifted outside your 30-day baseline. Tap Health to log symptoms or enable Recovery Mode.",
      m_age_title: "Fitness Age",
      m_age_val: "30.4 yrs",
      m_age_sub: "Chronological: 32.1 yrs · Slowing down (0.86x)",
      m_pillars: "5 Wellness Pillars",
      m_p1: "Daily Steps · 9,200/day (-1.1 yrs)",
      m_p2: "Resting Heart Rate · 54 bpm (-1.2 yrs)",
      m_p3: "Sleep Regularity · ±34 min (+0.5 yrs)",
      m_radar_norm: "Overnight HRV vs 30d Norm",
      m_radar_norm_sub: "Today 48 ms · Norm 62 ms (-22%)",
      m_recovery_btn_off: "Enable Recovery Mode",
      m_recovery_btn_on: "Recovery Mode Active ✓",
      m_checkin_title: "5-Second Check-in",
      m_checkin_sub: "Tap tags to toggle today's habits:",
      m_tags: ["Walk", "Magnesium", "Late dinner", "Alcohol", "Coffee >3PM"],
      m_corr_title: "What works for you",
      m_corr_1: "Walk → +11% Readiness, +16 min deep sleep",
      m_corr_2: "Alcohol → -16% Readiness, -18% HRV",
      m_corr_3: "Late dinner → -9% Readiness, +3 bpm RHR",
      m_trends_sleep: "Sleep Stages (7 days)",
      m_trends_sleep_why:
        "Why it looks like this: Avg 7h 12m with 20% deep sleep. Heading to bed 25 min earlier smooths out your weekly debt.",
      m_trends_hrv: "HRV & Personal 30d Band",
      m_trends_hrv_why:
        "Why it looks like this: Recent dip below the shaded green band tracks closely with late dinners and high daytime stress."
    },
    pl: {
      nav_privacy: "Polityka prywatności",
      eyebrow: "100% Local-First · Material You · Android 8+",
      hero_title: "Twoje dane z Garmina w spokojnym, ludzkim języku.",
      hero_lead:
        "Gotowość, Wiek Sprawnościowy, Radar Zdrowia z Trybem Regeneracji i Korelacje Nawyków — liczone w 100% lokalnie na telefonie, bez chmury, subskrypcji AI i trackerów.",
      cta_download: "Pobierz najnowsze APK",
      cta_source: "Zobacz kod na GitHubie",
      release_checking: "Sprawdzanie GitHub Releases…",
      release_found: "Najnowsze podpisane wydanie: {ver} ({asset})",
      release_fallback: "Pobierz bezpośrednio z GitHub Releases (Filmowca/Garnew).",
      lab_title: "Studio Motywów na żywo",
      mode_light: "Jasny",
      mode_dark: "Ciemny",
      feat_1_title: "Lokalne silniki statystyczne",
      feat_1_desc:
        "Kroczące 30-dniowe normy, Z-score z wykluczeniem dni choroby, 5-filarowy Wiek Sprawnościowy i korelacje nawyków działają lokalnie.",
      feat_2_title: "Gotowe pod zegarek Garmin",
      feat_2_desc:
        "Zwięzły poranny skrót i interaktywne przyciski alertu Radaru Zdrowia działające prosto z zegarka Garmin.",
      feat_3_title: "Zero śledzenia · Keystore",
      feat_3_desc:
        "Brak reklam i analityki, wyłączony allowBackup oraz szyfrowanie klucza Garmin Personal API w Android Keystore.",
      phone_demo_badge: "Tryb Demo",
      tab_today: "Dziś",
      tab_health: "Zdrowie",
      tab_journal: "Dziennik",
      tab_trends: "Trendy",
      footer_disclaimer:
        "Garnew to niezależny projekt informacyjny (wellness) niepowiązany z Garmin Ltd. Nie stanowi porady ani wyrobu medycznego. Copyright © 2026 Filmowca (Source-Available — Free for Personal Use).",
      m_greeting: "Dzień dobry",
      m_rhythm: "Dzisiejszy rytm",
      m_readiness: "Gotowość",
      m_movement: "Ruch",
      m_sleep: "Sen",
      m_brief_title: "W skrócie",
      m_brief_body:
        "Nocne HRV spadło o -19%, a RHR wzrosło o +5 bpm. Zwolnij dziś tempo i połóż się ok. 22:30, aby odrobić 45 min długu sennego.",
      m_radar_title: "Radar Zdrowia • Uwaga 🟡",
      m_radar_body: "HRV i RHR odchyliły się od 30-dniowej bazy. Otwórz Zdrowie, aby zaznaczyć objawy lub włączyć Tryb Regeneracji.",
      m_age_title: "Wiek Sprawnościowy",
      m_age_val: "30,4 lat",
      m_age_sub: "Metrykalny: 32,1 lat · Spowalniasz (0,86x)",
      m_pillars: "5 filarów formy",
      m_p1: "Codzienne kroki · 9 200/dzień (-1,1 roku)",
      m_p2: "Tętno spoczynkowe · 54 bpm (-1,2 roku)",
      m_p3: "Regularność snu · ±34 min (+0,5 roku)",
      m_radar_norm: "Nocne HRV vs norma 30d",
      m_radar_norm_sub: "Dziś 48 ms · Norma 62 ms (-22%)",
      m_recovery_btn_off: "Włącz Tryb Regeneracji",
      m_recovery_btn_on: "Tryb Regeneracji aktywny ✓",
      m_checkin_title: "Check-in w 5 sekund",
      m_checkin_sub: "Kliknij tagi z dzisiejszego dnia:",
      m_tags: ["Spacer", "Magnez", "Późna kolacja", "Alkohol", "Kawa >15:00"],
      m_corr_title: "Co na Ciebie działa",
      m_corr_1: "Spacer → +11% Gotowość, +16 min snu głębokiego",
      m_corr_2: "Alkohol → -16% Gotowość, -18% HRV",
      m_corr_3: "Późna kolacja → -9% Gotowość, +3 bpm RHR",
      m_trends_sleep: "Fazy snu (7 dni)",
      m_trends_sleep_why:
        "Dlaczego tak wygląda: Śr. 7h 12m (20% snu głębokiego). Wcześniejszy sen o 25 min szybko wyrówna tygodniowy dług.",
      m_trends_hrv: "HRV i osobiste pasmo 30d",
      m_trends_hrv_why:
        "Dlaczego tak wygląda: Ostatni spadek poniżej zielonego pasma pokrywa się z późną kolacją i stresem w pracy."
    }
  };

  let lang = navigator.language && navigator.language.toLowerCase().startsWith("pl") ? "pl" : "en";
  let activeTab = "today";
  let recoveryMode = false;
  let selectedTags = new Set([0, 1]);
  let latestReleaseInfo = null;

  const htmlEl = document.documentElement;
  const screenEl = document.getElementById("phoneScreen");
  const phoneTitleEl = document.getElementById("phoneTitle");
  const releaseMetaEl = document.getElementById("releaseMeta");
  const downloadBtn = document.getElementById("downloadBtn");

  function t(key) {
    return I18N[lang][key] || I18N.en[key] || key;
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

  function ringSvg(pct, val, color) {
    const r = 30;
    const c = 2 * Math.PI * r;
    const dash = (pct / 100) * c;
    return `
      <svg viewBox="0 0 74 74" aria-hidden="true">
        <circle cx="37" cy="37" r="${r}" fill="none" stroke="var(--surface-hi)" stroke-width="7"/>
        <circle cx="37" cy="37" r="${r}" fill="none" stroke="${color}" stroke-width="7"
          stroke-linecap="round" stroke-dasharray="${dash.toFixed(1)} ${c.toFixed(1)}"
          transform="rotate(-90 37 37)"/>
        <text x="37" y="42" text-anchor="middle" fill="var(--text)" font-size="14" font-weight="800">${val}</text>
      </svg>`;
  }

  function renderPhone() {
    const titleMap = {
      today: "Garnew",
      health: t("tab_health"),
      journal: t("tab_journal"),
      trends: t("tab_trends")
    };
    phoneTitleEl.textContent = titleMap[activeTab] || "Garnew";

    if (activeTab === "today") {
      screenEl.innerHTML = `
        <div class="app-card">
          <h4>${t("m_greeting")} · ${t("m_rhythm")}</h4>
          <div class="rings-row">
            <div class="ring-wrap">
              ${ringSvg(recoveryMode ? 48 : 68, recoveryMode ? "48%" : "68%", recoveryMode ? "var(--alert)" : "var(--caution)")}
              <div class="ring-label">${t("m_readiness")}</div>
              <div class="ring-sub">HRV 48 ms</div>
            </div>
            <div class="ring-wrap">
              ${ringSvg(recoveryMode ? 100 : 72, recoveryMode ? "—" : "72%", "var(--primary)")}
              <div class="ring-label">${t("m_movement")}</div>
              <div class="ring-sub">${recoveryMode ? "Paused" : "5 400 / 7 500"}</div>
            </div>
            <div class="ring-wrap">
              ${ringSvg(86, "6h 45m", "var(--good)")}
              <div class="ring-label">${t("m_sleep")}</div>
              <div class="ring-sub">7h 30m</div>
            </div>
          </div>
        </div>
        <div class="app-card accent">
          <h4>✦ ${t("m_brief_title")}</h4>
          <p>${t("m_brief_body")}</p>
        </div>
        <div class="app-card alert">
          <h4>${t("m_radar_title")}</h4>
          <p>${t("m_radar_body")}</p>
        </div>
        <div class="app-card">
          <h4>${t("m_age_title")}: ${t("m_age_val")}</h4>
          <p>${t("m_age_sub")}</p>
        </div>
      `;
    } else if (activeTab === "health") {
      screenEl.innerHTML = `
        <div class="app-card accent">
          <h4>${t("m_age_title")}</h4>
          <div style="font-size:1.8rem;font-weight:800;margin:4px 0;">${t("m_age_val")}</div>
          <p>${t("m_age_sub")}</p>
        </div>
        <div class="app-card">
          <h4>${t("m_pillars")}</h4>
          <p style="margin-bottom:6px">• ${t("m_p1")}</p>
          <p style="margin-bottom:6px">• ${t("m_p2")}</p>
          <p>• ${t("m_p3")}</p>
        </div>
        <div class="app-card">
          <h4>${t("m_radar_norm")}</h4>
          <p>${t("m_radar_norm_sub")}</p>
          <div class="norm-bar">
            <div class="norm-band"></div>
            <div class="norm-dot" style="left:22%;background:var(--alert)"></div>
          </div>
          <button type="button" id="recoveryToggleBtn" class="pill-btn ${recoveryMode ? "active" : ""}" style="margin-top:10px;border:1px solid var(--border);width:100%;">
            ${recoveryMode ? t("m_recovery_btn_on") : t("m_recovery_btn_off")}
          </button>
        </div>
      `;
      const btn = document.getElementById("recoveryToggleBtn");
      if (btn) {
        btn.addEventListener("click", () => {
          recoveryMode = !recoveryMode;
          renderPhone();
        });
      }
    } else if (activeTab === "journal") {
      const tags = I18N[lang].m_tags;
      screenEl.innerHTML = `
        <div class="app-card">
          <h4>${t("m_checkin_title")}</h4>
          <p>${t("m_checkin_sub")}</p>
          <div class="chip-wrap">
            ${tags
              .map(
                (label, idx) =>
                  `<button type="button" class="tag-chip ${selectedTags.has(idx) ? "selected" : ""}" data-tag-idx="${idx}">${label}</button>`
              )
              .join("")}
          </div>
        </div>
        <div class="app-card">
          <h4>${t("m_corr_title")}</h4>
          <div class="corr-row good"><span style="font-size:.78rem;font-weight:700">${t("m_corr_1")}</span></div>
          <div class="corr-row bad"><span style="font-size:.78rem;font-weight:700">${t("m_corr_2")}</span></div>
          <div class="corr-row bad"><span style="font-size:.78rem;font-weight:700">${t("m_corr_3")}</span></div>
        </div>
      `;
      screenEl.querySelectorAll("[data-tag-idx]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const i = Number(btn.getAttribute("data-tag-idx"));
          if (selectedTags.has(i)) selectedTags.delete(i);
          else selectedTags.add(i);
          renderPhone();
        });
      });
    } else {
      screenEl.innerHTML = `
        <div class="app-card">
          <h4>${t("m_trends_sleep")}</h4>
          <svg viewBox="0 0 280 90" style="width:100%;height:90px;margin:8px 0">
            <line x1="0" y1="22" x2="280" y2="22" stroke="var(--primary)" stroke-dasharray="4 4" stroke-width="1.5"/>
            ${[64, 72, 58, 76, 68, 55, 62]
              .map((h, i) => `<rect x="${12 + i * 38}" y="${90 - h}" width="22" height="${h}" rx="5" fill="var(--primary)" opacity="${0.55 + (i % 3) * 0.15}"/>`)
              .join("")}
          </svg>
          <p>${t("m_trends_sleep_why")}</p>
        </div>
        <div class="app-card">
          <h4>${t("m_trends_hrv")}</h4>
          <svg viewBox="0 0 280 90" style="width:100%;height:90px;margin:8px 0">
            <rect x="0" y="24" width="280" height="34" rx="6" fill="var(--good)" opacity="0.16"/>
            <polyline fill="none" stroke="var(--good)" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"
              points="10,42 54,34 98,38 142,29 186,44 230,58 270,68"/>
            <circle cx="270" cy="68" r="5" fill="var(--alert)"/>
          </svg>
          <p>${t("m_trends_hrv_why")}</p>
        </div>
      `;
    }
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

  // Event wiring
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
    btn.addEventListener("click", () => {
      activeTab = btn.getAttribute("data-tab") || "today";
      document.querySelectorAll(".nav-item").forEach((b) => b.classList.toggle("active", b === btn));
      renderPhone();
    });
  });

  applyTranslations();
  fetchLatestRelease();
})();
