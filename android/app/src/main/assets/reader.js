// Επιστρέφει το καθαρό κείμενο του άρθρου, ή null αν η σελίδα δεν είναι άρθρο.
// Χρειάζεται τη Readability (Mozilla) στο ίδιο scope.
window.__morningReader = function () {
  var type = document.querySelector('meta[property="og:type"]');
  if (!document.body || !type || type.content.toLowerCase() !== 'article') return null;

  // Ό,τι δεν δείχνει η σελίδα (π.χ. κλειδωμένο κείμενο συνδρομητών) δεν το δείχνουμε ούτε εδώ.
  var hidden = [];
  document.body.querySelectorAll('p,div,section,aside,ul,h2,h3').forEach(function (el) {
    if (el.getClientRects().length === 0 && el.textContent.trim()) {
      el.setAttribute('data-mr-hidden', ''); hidden.push(el);
    }
  });
  var copy = document.cloneNode(true);
  hidden.forEach(function (el) { el.removeAttribute('data-mr-hidden'); });
  copy.querySelectorAll('[data-mr-hidden],script,style,noscript,img,picture,figure,video,audio,iframe,svg,form,' +
    'button,[id*="comment" i],[class*="comment" i],[id*="disqus" i],[id*="hyvor" i],[class*="related" i],' +
    '[class*="newsletter" i],[class*="a2a_" i],[id*="qc-cmp" i]').forEach(function (el) {
    if (el !== copy.body && el !== copy.documentElement) el.remove();
  });

  var result = new Readability(copy, { charThreshold: 250 }).parse();
  if (!result || !result.textContent || result.textContent.trim().length < 250) return null;

  // Κρατά μόνο απλές ετικέτες κειμένου, χωρίς ιδιότητες εκτός από https/http συνδέσμους.
  var keep = /^(P|H2|H3|H4|BLOCKQUOTE|UL|OL|LI|STRONG|B|EM|I|A|BR|TABLE|TBODY|THEAD|TR|TD|TH|SUP|SUB|HR)$/;
  function escape(s) { return s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;'); }
  function clean(node) {
    if (node.nodeType === 3) return escape(node.nodeValue);
    if (node.nodeType !== 1) return '';
    var inner = Array.prototype.map.call(node.childNodes, clean).join('');
    var tag = node.tagName === 'H1' ? 'H2' : node.tagName;
    if (tag === 'BR' || tag === 'HR') return '<' + tag + '>';
    if (!keep.test(tag)) return /^(DIV|SECTION|ARTICLE)$/.test(tag) ? inner + '\n' : inner;
    if (!inner.trim()) return '';
    if (tag === 'A') return /^https?:/.test(node.href) ? '<a href="' + escape(node.href) + '">' + inner + '</a>' : inner;
    return '<' + tag + '>' + inner + '</' + tag + '>';
  }
  // Αφαιρεί από το τέλος προτάσεις για άλλα άρθρα και «Ακολουθήστε μας».
  function trimEnd(body) {
    function lastText() {
      var walker = document.createTreeWalker(body, NodeFilter.SHOW_TEXT), last = null;
      while (walker.nextNode()) if (walker.currentNode.nodeValue.trim()) last = walker.currentNode;
      return last;
    }
    var walker = document.createTreeWalker(body, NodeFilter.SHOW_TEXT), follow = null;
    while (walker.nextNode()) if (/^\s*Ακολουθήστε (το|μας|την) /.test(walker.currentNode.nodeValue)) follow = walker.currentNode;
    if (follow && follow.parentNode.textContent.trim().length < 200) follow.parentNode.textContent = '';
    else if (follow) { while (follow.nextSibling) follow.nextSibling.remove(); follow.remove(); }
    for (var i = 0; i < 40; i++) {
      var node = lastText();
      var block = node && node.parentElement.closest('p,li,h1,h2,h3,h4,h5');
      if (!block || !body.contains(block)) return;
      var all = block.textContent.trim(), links = 0;
      block.querySelectorAll('a').forEach(function (a) { links += a.textContent.trim().length; });
      if (!/^H/.test(block.tagName) && links < all.length * 0.9 && !/^(διαβάστε|δείτε|διάβασε) (επίσης|ακόμα|ακόμη|περισσότερα|και)[^.]{0,20}$/i.test(all)) return;
      block.remove();
    }
  }
  var parsed = new DOMParser().parseFromString(result.content, 'text/html');
  trimEnd(parsed.body);
  var og = document.querySelector('meta[property="og:title"]');
  var site = document.querySelector('meta[property="og:site_name"]');
  var title = ((og && og.content) || result.title || document.title).trim();
  var host = location.hostname.replace(/^www\./, '');
  // «Τίτλος - Mononews.gr» και υπογραφή «Capital.gr»: το όνομα του site δεν χρειάζεται.
  var names = [host, site && site.content].filter(Boolean).map(function (s) { return s.toLowerCase(); });
  var cut = title.match(/^(.*\S)\s+[-|–]\s+([^-|–]+)$/);
  if (cut && names.indexOf(cut[2].trim().toLowerCase()) >= 0) title = cut[1];
  var byline = (result.byline || '').replace(/\s*\([^)]*@[^)]*\)/, '').trim().slice(0, 120);
  if (names.indexOf(byline.toLowerCase()) >= 0) byline = '';
  return {
    title: title,
    byline: byline,
    html: clean(parsed.body),
    length: result.textContent.trim().length
  };
};
