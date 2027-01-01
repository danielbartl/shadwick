/*
 * The landing page's sample frames: the hero's sample app and the skin gallery's cards, same-origin documents whose
 * look the page sets. A frame takes the page's look before its first paint; after that the page calls
 * ShadwickSample.show({skin, theme, mode}) when its look changes or the hero's tour shows another. Gallery cards keep
 * their own skin (data-sample-skin on <html>) and report their height, so the gallery can line them up.
 */
(function () {
  'use strict';
  var root = document.documentElement;
  var system = window.matchMedia('(prefers-color-scheme: dark)');
  var fixedSkin = root.hasAttribute('data-sample-skin');
  var site = null;
  var shown = null;
  var request = 0;
  try { site = window.parent !== window ? window.parent.ShadwickSite : null; } catch (error) { site = null; }

  function bundle(skin) {
    return site && site.bundle(skin) ? new URL(site.bundle(skin), window.parent.location.href).href : null;
  }
  function look(next) {
    shown = next;
    if (next.theme === 'default') root.removeAttribute('data-theme');
    else root.setAttribute('data-theme', next.theme);
    root.classList.toggle('dark', next.mode === 'dark' || (next.mode !== 'light' && system.matches));
  }
  // Loads the skin's bundle beside the current one and swaps once it has arrived.
  function skin(name) {
    var active = document.getElementById('component-styles');
    var href = bundle(name);
    if (fixedSkin || !href || active.href === href) return;
    var sequence = ++request;
    var next = document.createElement('link');
    next.rel = 'stylesheet';
    next.href = href;
    next.addEventListener('load', function () {
      if (sequence !== request) { next.remove(); return; }
      active.removeAttribute('id');
      next.id = 'component-styles';
      active.remove();
    }, {once: true});
    next.addEventListener('error', function () { next.remove(); }, {once: true});
    active.after(next);
  }

  window.ShadwickSample = {
    show: function (next) {
      look(next);
      skin(next.skin);
    }
  };
  if (site) {
    var initial = fixedSkin ? site.withSkin(site.get(), root.getAttribute('data-sample-skin')) : site.get();
    look(initial);
    // Still in <head>: the first paint waits for the chosen bundle (blocking="render" for Chromium, as in look.js).
    var link = document.getElementById('component-styles');
    if (!fixedSkin && bundle(initial.skin) && link.href !== bundle(initial.skin)) {
      link.setAttribute('blocking', 'render');
      link.href = bundle(initial.skin);
    }
  } else if (location.hash === '#dark' || location.hash === '#light') {
    // Opened on its own, as social-card.html frames them: Clover in the mode the address names.
    look({skin: null, theme: 'clover', mode: location.hash.slice(1)});
  }
  system.addEventListener('change', function () { if (shown) look(shown); });

  if (!fixedSkin || window.parent === window) return;
  function report() {
    var card = document.querySelector('.sample-card');
    if (!card) return;
    var padding = parseFloat(getComputedStyle(document.body).paddingTop) * 2;
    window.parent.postMessage({type: 'shadwick-sample-height', height: Math.ceil(card.getBoundingClientRect().height + padding)}, location.origin);
  }
  window.addEventListener('DOMContentLoaded', function () {
    report();
    if ('ResizeObserver' in window) new ResizeObserver(report).observe(document.querySelector('.sample-card'));
    if (document.fonts) document.fonts.ready.then(report);
  });
})();
