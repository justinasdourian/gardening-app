// Google Analytics and the cookie banner. Where the law requires it, nothing from Google loads until
// "Accept"; elsewhere it loads on arrival and "No thanks" turns it off. It only loads on the live
// domain, so previews and local builds send nothing. Why: docs/decisions/website.md.
(() => {
  const { id, host } = document.currentScript.dataset;
  const KEY = "heirloom-analytics";
  const KEEP_MS = 182 * 24 * 60 * 60 * 1000;
  const COOKIE_SECONDS = 395 * 24 * 60 * 60;
  // The EU and EEA, the UK, Switzerland, their territories, Canada (for Quebec), and unknown or Tor.
  const ASK = new Set(("AT BE BG HR CY CZ DK EE FI FR DE GR HU IE IT LV LT LU MT NL PL PT RO SK SI ES SE " +
    "IS LI NO GB CH CA " +
    "AX GF GP MQ RE YT MF BL PM NC PF WF TF AW CW SX BQ GL FO SJ " +
    "GI GG JE IM AI BM VG KY FK MS PN SH TC GS IO XX T1").split(" "));

  const banner = document.getElementById("consent");
  const settings = document.getElementById("cookie-settings"); // on the Privacy page only
  let loaded = false;
  let chosen = false;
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
    gtag("consent", "default", {
      analytics_storage: "granted",
      ad_storage: "denied",
      ad_user_data: "denied",
      ad_personalization: "denied",
    });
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

  // The banner is fixed over the page, so leave room under the footer and under whatever has focus.
  function makeRoom() {
    const room = banner.hidden ? "" : `${banner.offsetHeight}px`;
    document.body.style.paddingBottom = room;
    document.documentElement.style.scrollPaddingBottom = room;
  }

  function show(visible) {
    banner.hidden = !visible;
    makeRoom();
  }

  banner.addEventListener("click", (event) => {
    const choice = event.target.closest("[data-consent]")?.dataset.consent;
    if (!choice) return;
    chosen = true;
    save(choice);
    show(false);
    if (reopened) settings.focus();
    reopened = false;
    if (choice === "granted") start();
    else stop();
  });

  if (settings) {
    settings.hidden = false;
    settings.addEventListener("click", () => {
      reopened = true;
      show(true);
      banner.focus();
    });
  }

  addEventListener("resize", makeRoom);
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
    show(true);
    mustAsk().then((ask) => {
      if (!ask && !chosen) start();
    });
  }
})();
