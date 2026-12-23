// Πατά «Απόρριψη» στο παράθυρο cookies, όπως θα έκανε ο χρήστης. Ποτέ δεν πατά αποδοχή.
(function () {
  if (window.__consentRejecter) return;
  window.__consentRejecter = true;

  // Γνωστές πλατφόρμες: OneTrust, Didomi, Cookiebot, Google, InMobi, Complianz, CookieYes, Usercentrics.
  var known = [
    '#onetrust-reject-all-handler', '.ot-pc-refuse-all-handler', '#didomi-notice-disagree-button',
    '.didomi-continue-without-agreeing', '#CybotCookiebotDialogBodyButtonDecline', '.fc-cta-do-not-consent',
    '#disagree-btn', '.cmplz-deny', '.cky-btn-reject', '[data-testid="uc-deny-all-button"]'
  ].join(',');
  // Με κείμενο μόνο μέσα σε παράθυρο cookies, για να μην πατηθεί π.χ. «Διαφωνώ» σε σχόλιο.
  var boxes = '[id*="qc-cmp" i],[class*="qc-cmp" i],[id*="cookie" i],[class*="cookie" i],[id*="consent" i],' +
    '[class*="consent" i],[id*="gdpr" i],[class*="gdpr" i],[id*="didomi" i],[class*="fc-dialog" i],[id^="sp_message" i]';
  var reject = /^(απορριψη( ολων)?( των cookies)?|απορριπτω( ολα)?|διαφωνω|δεν συμφωνω|δεν αποδεχομαι|μη αποδοχη|αρνηση|αρνουμαι|συνεχεια χωρις (αποδοχη|συγκαταθεση)|μονο (τα )?(απαραιτητα|αναγκαια)( cookies)?|reject( all)?( cookies)?|decline( all)?|disagree|i do not (accept|consent)|do not consent|deny( all)?|(use )?(only )?necessary( cookies)?( only)?)$/;
  var more = /^(περισσοτερες επιλογες|επιλογες|ρυθμισεις( cookies)?|διαχειριση( επιλογων| cookies)?|προσαρμογη|more options|manage( options| cookies| preferences)?|options|settings|customi[sz]e)$/;
  var openedMore = false, done = false;

  function text(el) {
    return (el.innerText || el.value || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '')
      .toLowerCase().replace(/[^\p{L}\s]/gu, ' ').replace(/\s+/g, ' ').trim();
  }
  function visible(el) { return el.getClientRects().length > 0; }
  function stop() { done = true; observer.disconnect(); clearInterval(timer); }

  function run() {
    if (done || !document.body) return;
    var button = Array.prototype.find.call(document.querySelectorAll(known), visible);
    if (!button) {
      var scope = /^consent\./.test(location.hostname) || (window.top !== window && /consent|cmp|privacy/.test(location.hostname))
        ? [document.body] : document.querySelectorAll(boxes);
      var candidates = [];
      Array.prototype.forEach.call(scope, function (box) {
        if (box !== document.body && (box === document.documentElement || box.contains(document.body))) return;
        candidates.push.apply(candidates, box.querySelectorAll('button,a,[role="button"],input[type="submit"],input[type="button"]'));
      });
      candidates = candidates.filter(visible);
      button = candidates.find(function (el) { return reject.test(text(el)); });
      if (!button && !openedMore) {
        var options = candidates.find(function (el) { return el.tagName !== 'A' && more.test(text(el)); });
        if (options) { openedMore = true; options.click(); }
        return;
      }
    }
    if (button) { stop(); button.click(); }
  }

  var pending = false;
  var observer = new MutationObserver(function () {
    if (pending || done) return;
    pending = true;
    setTimeout(function () { pending = false; run(); }, 50);
  });
  observer.observe(document, { childList: true, subtree: true });
  var timer = setInterval(run, 500);
  setTimeout(function () { if (!done) stop(); }, 30000);
})();
