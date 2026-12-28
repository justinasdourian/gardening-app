// Google Analytics, and the banner that asks for it. Nothing from Google loads until this file adds it,
// and it only adds it on the live domain, so previews and local builds send nothing.
// Why it works this way: docs/decisions/website.md.
(() => {
  const { id, host } = document.currentScript.dataset;
  const KEY = "heirloom-analytics";
  const KEEP_MS = 182 * 24 * 60 * 60 * 1000;
  const COOKIE_SECONDS = 395 * 24 * 60 * 60;
  // Country codes where we ask first: the EU and EEA, the UK, Switzerland, their territories, and Canada
  // (for Quebec, which the country code can't tell apart). Unknown places are asked too.
  const ASK = new Set(("AT BE BG HR CY CZ DK EE FI FR DE GR HU IE IT LV LT LU MT NL PL PT RO SK SI ES SE " +
    "IS LI NO GB CH CA " +
    "AX GF GP MQ RE YT MF BL PM NC PF WF TF AW CW SX BQ GL FO SJ " +
    "GI GG JE IM AI BM VG KY FK MS PN SH TC GS IO XX T1").split(" "));

  const banner = document.getElementById("consent");
  const settings = document.getElementById("cookie-settings");
  let loaded = false;
  let reopened = false;

  function gtag() {
    window.dataLayer.push(arguments);
  }

  function savedChoice() {
    try {
      const saved = JSON.parse(localStorage.getItem(KEY));
      return saved && Date.now() - saved.at < KEEP_MS ? saved.choice : null;
    } catch {
      return null;
    }
  }

  function save(choice) {
    try {
      localStorage.setItem(KEY, JSON.stringify({ choice, at: Date.now() }));
    } catch {
      // Storage is blocked, so the choice lasts for this page only.
    }
  }

  function start() {
    if (loaded || location.hostname !== host) return;
    loaded = true;
    window.dataLayer = window.dataLayer || [];
    const denied = { ad_storage: "denied", ad_user_data: "denied", ad_personalization: "denied" };
    gtag("consent", "default", { ...denied, analytics_storage: "denied" });
    gtag("consent", "update", { analytics_storage: "granted" });
    gtag("js", new Date());
    gtag("config", id, {
      allow_google_signals: false,
      allow_ad_personalization_signals: false,
      cookie_expires: COOKIE_SECONDS,
      cookie_update: false,
    });
    const tag = document.createElement("script");
    tag.async = true;
    tag.src = `https://www.googletagmanager.com/gtag/js?id=${encodeURIComponent(id)}`;
    document.head.append(tag);
  }

  function deleteCookies() {
    const parts = location.hostname.split(".");
    const domains = ["", ...parts.map((_, i) => `; domain=.${parts.slice(i).join(".")}`)];
    for (const cookie of document.cookie.split(";")) {
      const name = cookie.split("=")[0].trim();
      if (name !== "_ga" && !name.startsWith("_ga_")) continue;
      for (const domain of domains) document.cookie = `${name}=; path=/; max-age=0${domain}`;
    }
  }

  // A tag that is already running can't be unloaded, so the page reloads without it.
  function stop() {
    window[`ga-disable-${id}`] = true;
    deleteCookies();
    if (loaded) location.reload();
  }

  async function mustAsk() {
    try {
      const response = await fetch("/cdn-cgi/trace", { cache: "no-store", signal: AbortSignal.timeout(3000) });
      const country = response.ok && /^loc=(\w\w)$/m.exec(await response.text());
      return !country || ASK.has(country[1]);
    } catch {
      return true;
    }
  }

  banner.addEventListener("click", (event) => {
    const choice = event.target.closest("[data-consent]")?.dataset.consent;
    if (!choice) return;
    save(choice);
    banner.hidden = true;
    if (reopened) settings.focus();
    reopened = false;
    if (choice === "granted") start();
    else stop();
  });

  settings.hidden = false;
  settings.addEventListener("click", () => {
    reopened = true;
    banner.hidden = false;
    banner.focus();
  });

  // A choice made in another tab applies here too.
  addEventListener("storage", (event) => {
    if (event.key === KEY && savedChoice() === "denied") stop();
  });

  function countDownload(event) {
    if (loaded && event.button < 2 && event.target.closest('a[href$="/heirloom.apk"]')) {
      gtag("event", "download_android");
    }
  }
  addEventListener("click", countDownload);
  addEventListener("auxclick", countDownload);

  const choice = savedChoice();
  if (choice === "granted") {
    start();
  } else if (choice === "denied") {
    deleteCookies();
  } else {
    mustAsk().then((ask) => {
      // She may have opened the settings and chosen while the country was loading.
      if (savedChoice()) return;
      if (ask) banner.hidden = false;
      else start();
    });
  }
})();
