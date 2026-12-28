// Google Analytics and the cookie notice. Analytics loads on arrival, only on the live domain, so
// previews and local builds send nothing. "Accept" only hides the notice.
// Why it works this way: docs/decisions/website.md.
(() => {
  const { id, host } = document.currentScript.dataset;
  const KEY = "heirloom-cookie-notice";
  const COOKIE_SECONDS = 395 * 24 * 60 * 60;
  const notice = document.getElementById("consent");

  function gtag() {
    window.dataLayer.push(arguments);
  }

  function startAnalytics() {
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

  function accepted() {
    try {
      return localStorage.getItem(KEY) === "accepted";
    } catch {
      return false;
    }
  }

  // The notice is fixed over the page, so leave room under the footer and under whatever has focus.
  function makeRoom() {
    const room = notice.hidden ? "" : `${notice.offsetHeight}px`;
    document.body.style.paddingBottom = room;
    document.documentElement.style.scrollPaddingBottom = room;
  }

  function showNotice() {
    notice.hidden = false;
    makeRoom();
    addEventListener("resize", makeRoom);
    notice.querySelector("button").addEventListener("click", () => {
      try {
        localStorage.setItem(KEY, "accepted");
      } catch {
        // Storage is blocked, so the notice comes back on the next page.
      }
      notice.hidden = true;
      makeRoom();
    });
  }

  if (location.hostname === host) {
    startAnalytics();
    addEventListener("click", countDownload);
    addEventListener("auxclick", countDownload);
  }
  if (!accepted()) showNotice();

  function countDownload(event) {
    if (event.button < 2 && event.target.closest('a[href$="/heirloom.apk"]')) {
      gtag("event", "download_android");
    }
  }
})();
