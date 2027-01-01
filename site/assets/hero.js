// The hero: a sample app (hero-sample.html, in a frame) beside a picker for the page's look. Until the visitor picks
// a skin, a theme or a mode, the sample tours other looks; a pick applies to the whole page (look.js) and is kept,
// and from then on the sample simply follows the page.
(() => {
  'use strict';
  const site = window.ShadwickSite;
  const studio = document.querySelector('[data-look-studio]');
  if (!site || !studio) return;
  const picker = studio.querySelector('#look-picker');
  const frame = studio.querySelector('.hero-frame');
  const status = picker.querySelector('[data-look-status]');
  const pause = picker.querySelector('[data-look-pause]');
  const groups = Array.from(picker.querySelectorAll('[data-look-part]'));
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)');

  // A round of looks, ending on the page's own (null).
  const TOUR = [
    {skin: 'lyra', theme: 'console', mode: 'dark'},
    {skin: 'sera', theme: 'paper', mode: 'light'},
    {skin: 'maia', theme: 'harbor', mode: 'dark'},
    {skin: 'sketch', theme: 'clover', mode: 'light'},
    {skin: 'nova', theme: 'default', mode: 'dark'},
    {skin: 'siva', theme: 'default', mode: 'light'},
    {skin: 'luma', theme: 'harbor', mode: 'light'},
    {skin: 'mira', theme: 'console', mode: 'light'},
    {skin: 'rhea', theme: 'paper', mode: 'dark'},
    null
  ];
  const INTERVAL = 3600;

  let shown = null;   // the look the sample shows on its own, or null: the page's
  let index = -1;
  let timer = null;
  let paused = false; // by the Pause button
  let held = false;   // while the pointer or the focus is in the studio
  let visible = true;

  function name(part, value) {
    const input = picker.querySelector(`[data-look-part="${part}"] input[value="${value}"]`);
    return input ? input.parentElement.textContent.trim() : value;
  }
  function describe(look) {
    return `${name('skin', look.skin)} skin, ${name('theme', look.theme)} theme, ${name('mode', look.mode).toLowerCase()} mode`;
  }
  function current() {
    return shown || site.get();
  }
  function render() {
    const look = current();
    groups.forEach(group => {
      group.querySelectorAll('input').forEach(input => { input.checked = input.value === look[group.dataset.lookPart]; });
    });
    status.textContent = shown ? `Showing the ${describe(look)}. Pick any part to keep it.`
      : site.picked() ? `This page now wears the ${describe(look)}.` : `The site’s own look: the ${describe(look)}.`;
  }
  function sample(look) {
    try { if (frame.contentWindow.ShadwickSample) frame.contentWindow.ShadwickSample.show(look); } catch { /* not loaded yet */ }
  }
  function show(look) {
    shown = look;
    sample(look || site.get());
    render();
  }
  function touring() {
    return !reduced.matches && !site.picked();
  }
  function sync() {
    const run = touring() && !paused && !held && visible && !document.hidden;
    if (run && !timer) {
      timer = setInterval(() => {
        index = (index + 1) % TOUR.length;
        show(TOUR[index]);
      }, INTERVAL);
    } else if (!run && timer) {
      clearInterval(timer);
      timer = null;
    }
    pause.hidden = !touring();
    pause.setAttribute('aria-pressed', String(paused));
    pause.querySelector('span').textContent = paused ? 'Play the tour' : 'Pause the tour';
    const icon = pause.querySelector('use');
    icon.setAttribute('href', icon.getAttribute('href').replace(/#(?:pause|play)$/, paused ? '#play' : '#pause'));
  }

  // A pick keeps the look on show with that part changed. Picking the part already checked keeps a toured look
  // as it is: that fires no change event, so clicks count too (a repeated pick changes nothing).
  async function pick(group, input) {
    const part = group.dataset.lookPart;
    const chosen = part === 'skin' ? site.withSkin(current(), input.value)
      : Object.assign({}, current(), {[part]: input.value});
    shown = null;
    if (!(await site.set(chosen))) status.textContent = 'That skin could not load. Please try again.';
  }
  groups.forEach(group => {
    group.addEventListener('change', event => { if (event.target.matches('input')) pick(group, event.target); });
    group.addEventListener('click', event => { if (shown && event.target.matches('input')) pick(group, event.target); });
  });
  pause.addEventListener('click', () => {
    paused = !paused;
    sync();
  });
  studio.addEventListener('pointerenter', () => { held = true; sync(); });
  studio.addEventListener('pointerleave', () => { held = false; sync(); });
  studio.addEventListener('focusin', () => { held = true; sync(); });
  studio.addEventListener('focusout', event => {
    if (!studio.contains(event.relatedTarget)) { held = false; sync(); }
  });
  document.addEventListener('visibilitychange', sync);
  reduced.addEventListener('change', () => { if (!touring() && shown) show(null); sync(); });
  if ('IntersectionObserver' in window) {
    new IntersectionObserver(entries => { visible = entries[0].isIntersecting; sync(); }).observe(frame);
  }
  // The page's look changed here, in the skin gallery or through the header's mode menu.
  function followPage() {
    if (!touring() && shown) shown = null;
    if (!shown) sample(site.get());
    render();
    sync();
  }
  document.addEventListener('shadwick-site-look', followPage);
  document.addEventListener('sw-mode-change', followPage);
  frame.addEventListener('load', () => sample(current()));

  picker.hidden = false;
  render();
  sync();
})();
