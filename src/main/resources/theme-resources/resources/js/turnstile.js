(function () {
  var API_URL = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";
  var FIELD = "cf-turnstile-response";
  var HOLDER_ID = "ksenox-turnstile-holder";

  if (window.__ksenoxTurnstileInit) {
    return;
  }
  window.__ksenoxTurnstileInit = true;

  function siteKeyFromOwnSrc() {
    var scripts = document.querySelectorAll('script[src*="turnstile.js"]');
    for (var i = 0; i < scripts.length; i++) {
      var src = scripts[i].getAttribute("src") || "";
      var match = src.match(/[?&]sitekey=([^&]+)/);
      if (match) {
        return decodeURIComponent(match[1]);
      }
    }
    return null;
  }

  function findForm() {
    return (
      document.querySelector("#kc-register-form") ||
      document.querySelector("#kc-form-login") ||
      document.querySelector("form")
    );
  }

  function insertHolder(form) {
    var holder = document.createElement("div");
    holder.id = HOLDER_ID;
    holder.style.margin = "16px 0";

    var submit = form.querySelector('input[type="submit"], button[type="submit"]');
    if (submit) {
      var anchor = submit;
      while (anchor.parentElement && anchor.parentElement !== form) {
        anchor = anchor.parentElement;
      }
      form.insertBefore(holder, anchor);
    } else {
      form.appendChild(holder);
    }

    return holder;
  }

  function mount() {
    var siteKey = siteKeyFromOwnSrc();
    if (!siteKey) {
      return;
    }

    var form = findForm();
    if (!form || document.getElementById(HOLDER_ID)) {
      return;
    }

    insertHolder(form);

    window.onloadTurnstileCallback = function () {
      var holder = document.getElementById(HOLDER_ID);
      if (!holder || holder.childElementCount > 0) {
        return;
      }
      window.turnstile.render("#" + HOLDER_ID, {
        sitekey: siteKey,
        "response-field-name": FIELD
      });
    };

    var script = document.createElement("script");
    script.src = API_URL + "&onload=onloadTurnstileCallback";
    script.async = true;
    script.defer = true;
    document.head.appendChild(script);
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", mount);
  } else {
    mount();
  }
})();
