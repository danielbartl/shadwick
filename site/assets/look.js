/*
 * The website's look, set as an application sets it: a skin (which Shadwick bundle the page loads), a theme (token
 * stylesheet; here data-theme on <html>) and a mode (the library's mode.js, on <html>). The site's own look is Vega
 * on Clover, following the system, until the visitor picks another. Skin and theme are kept in localStorage under
 * shadwick-site-look, the mode by mode.js under shadwick-site-mode. External and parser-blocking right after the
 * bundle's <link>, so a returning visitor's look applies before the first paint.
 */
(function () {
  'use strict';
  if (window.ShadwickSite) return;
  var KEY = 'shadwick-site-look';
  var MODE_KEY = 'shadwick-site-mode';
  var SKINS = ['vega', 'lyra', 'nova', 'maia', 'mira', 'luma', 'rhea', 'sera', 'sketch', 'siva'];
  // Skins with colours of their own, which a theme would replace: they start without one.
  var COLOURED = ['siva'];
  var THEMES = ['clover', 'default', 'harbor', 'paper', 'console'];
  var MODES = ['light', 'dark', 'system'];
  var DEFAULTS = {skin: 'vega', theme: 'clover', mode: 'system'};
  var root = document.documentElement;
  var link = document.getElementById('component-styles');
  var bundles = {};
  SKINS.forEach(function (skin) { bundles[skin] = link && link.getAttribute('data-skin-' + skin); });

  function read(key) {
    try { return window.localStorage.getItem(key); } catch (error) { return null; }
  }
  function write(key, value) {
    try { window.localStorage.setItem(key, value); } catch (error) { /* The page still follows the choice. */ }
  }
  function valid(look) {
    return {
      skin: look && SKINS.indexOf(look.skin) >= 0 ? look.skin : DEFAULTS.skin,
      theme: look && THEMES.indexOf(look.theme) >= 0 ? look.theme : DEFAULTS.theme
    };
  }
  function stored() {
    try { return JSON.parse(read(KEY)); } catch (error) { return null; }
  }
  function theme(element, name) {
    if (name === 'default') element.removeAttribute('data-theme');
    else element.setAttribute('data-theme', name);
  }
  function mode() {
    return window.ShadwickMode ? window.ShadwickMode.getMode() : DEFAULTS.mode;
  }

  var current = valid(stored());
  root.setAttribute('data-skin', current.skin);
  theme(root, current.theme);
  // Still in <head>: the first paint waits for the chosen bundle. Firefox keeps a parser-made link blocking with its new
  // address; Chromium needs blocking="render" for that.
  if (current.skin !== DEFAULTS.skin && bundles[current.skin]) {
    link.setAttribute('blocking', 'render');
    link.href = bundles[current.skin];
  }

  // Later changes load the new bundle beside the old one and swap once it has arrived, so nothing shows unstyled.
  var request = 0;
  function loadSkin(skin) {
    var sequence = ++request;
    var active = document.getElementById('component-styles');
    if (!bundles[skin] || active.getAttribute('href') === bundles[skin]) return Promise.resolve('loaded');
    return new Promise(function (resolve) {
      var next = document.createElement('link');
      next.rel = 'stylesheet';
      next.href = bundles[skin];
      next.addEventListener('load', function () {
        if (sequence !== request) { next.remove(); resolve('replaced'); return; }
        active.removeAttribute('id');
        next.id = 'component-styles';
        active.remove();
        resolve('loaded');
      }, {once: true});
      next.addEventListener('error', function () { next.remove(); resolve(sequence === request ? 'failed' : 'replaced'); }, {once: true});
      active.after(next);
    });
  }

  window.ShadwickSite = {
    skins: SKINS,
    themes: THEMES,
    modes: MODES,
    defaults: DEFAULTS,
    bundle: function (skin) { return bundles[skin]; },
    applyTheme: theme,
    // A look with another skin: its theme stays, unless the skin brings colours of its own to show.
    withSkin: function (look, skin) {
      var coloured = COLOURED.indexOf(skin) >= 0 && look.skin !== skin;
      return {skin: skin, theme: coloured ? 'default' : look.theme, mode: look.mode};
    },
    get: function () { return {skin: current.skin, theme: current.theme, mode: mode()}; },
    picked: function () { return read(KEY) !== null || read(MODE_KEY) !== null; },
    // Applies and keeps any of skin, theme and mode; resolves false if the skin's bundle could not load.
    set: function (change) {
      var next = valid({skin: change.skin || current.skin, theme: change.theme || current.theme});
      write(KEY, JSON.stringify(next));
      theme(root, next.theme);
      current.theme = next.theme;
      if (change.mode && MODES.indexOf(change.mode) >= 0 && window.ShadwickMode) window.ShadwickMode.setMode(change.mode);
      var announce = function () {
        document.dispatchEvent(new CustomEvent('shadwick-site-look', {detail: window.ShadwickSite.get()}));
      };
      if (next.skin === current.skin) { announce(); return Promise.resolve(true); }
      return loadSkin(next.skin).then(function (outcome) {
        // A later choice replaced this one before its bundle arrived: that choice reports.
        if (outcome === 'replaced') return true;
        if (outcome === 'loaded') {
          current.skin = next.skin;
          root.setAttribute('data-skin', next.skin);
        } else {
          write(KEY, JSON.stringify(current));
        }
        announce();
        return outcome === 'loaded';
      });
    }
  };
})();
