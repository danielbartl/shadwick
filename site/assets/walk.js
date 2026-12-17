// How it works: the step in the middle of the window decides what the stage shows. The stage (wide screens only)
// is decorative and inert; without script, or on narrower screens, every step shows its own code instead.
(() => {
  'use strict';
  const walk = document.querySelector('.walk');
  if (!walk || !('IntersectionObserver' in window)) return;
  const stage = walk.querySelector('.walk-stage');
  const app = stage.querySelector('[data-walk-app]');
  const code = stage.querySelector('[data-walk-code]');
  const caption = stage.querySelector('[data-walk-caption]');
  const counter = stage.querySelector('[data-walk-current]');
  const steps = Array.from(walk.querySelectorAll('.walk-step'));
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  // The last step shows themes in turn, dark and light where the page is light.
  const LOOKS = [['harbor', true], ['paper', false], ['console', true], ['clover', false]];
  let lookTimer = null;
  let shown = 0;

  const inList = (attribute, n) => attribute.split(',').includes(String(n));
  function look(index) {
    const [theme, dark] = LOOKS[index];
    app.setAttribute('data-theme', theme);
    app.classList.toggle('dark', dark || ShadwickMode.isDark());
  }
  function tour(on) {
    clearInterval(lookTimer);
    lookTimer = null;
    if (!on) {
      app.removeAttribute('data-theme');
      app.classList.remove('dark');
      return;
    }
    let index = 0;
    look(index);
    if (!reduced.matches) lookTimer = setInterval(() => look(index = (index + 1) % LOOKS.length), 2200);
  }
  function show(n) {
    if (n === shown) return;
    shown = n;
    const step = steps[n - 1];
    stage.dataset.step = String(n);
    counter.textContent = String(n).padStart(2, '0');
    steps.forEach(other => other.classList.toggle('is-active', other === step));
    code.replaceChildren(step.querySelector('.walk-code').cloneNode(true));
    caption.replaceChildren(...Array.from(step.querySelector('.walk-caption').childNodes, node => node.cloneNode(true)));
    stage.querySelectorAll('[data-from]').forEach(element => {
      const from = Number(element.dataset.from);
      element.hidden = n < from;
      element.classList.toggle('is-new', n === from);
    });
    stage.querySelectorAll('[data-only]').forEach(element => { element.hidden = !inList(element.dataset.only, n); });
    stage.querySelectorAll('[data-mark]').forEach(element => { element.classList.toggle('is-marked', inList(element.dataset.mark, n)); });
    tour(n === steps.length);
  }

  walk.classList.add('is-js');
  const observer = new IntersectionObserver(entries => {
    entries.forEach(entry => { if (entry.isIntersecting) show(steps.indexOf(entry.target) + 1); });
  }, {rootMargin: '-45% 0px -45% 0px'});
  steps.forEach(step => observer.observe(step));
  document.addEventListener('sw-mode-change', () => { if (shown === steps.length) tour(true); });
  show(1);
})();
