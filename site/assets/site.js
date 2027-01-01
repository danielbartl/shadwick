// The landing page: its component preview's demos, the skin gallery, copy buttons and the narrow-screen menu.
// The look (skin, theme, mode) belongs to the whole page: look.js and mode.js apply it, hero.js lets the visitor pick.
(() => {
  'use strict';
  const site = window.ShadwickSite;
  const preview = document.querySelector('#component-preview');
  const layoutSelect = document.querySelector('#layout');
  const dialog = document.querySelector('#project-dialog');
  const confirmation = document.querySelector('#confirm-dialog');
  const sheet = document.querySelector('#details-sheet');
  const attachmentPreview = document.querySelector('#attachment-preview');
  const invoicePreview = document.querySelector('#studio-invoice-preview');

  // The overlays and toasts are in <body>, so they take the page's look as they are.
  function notify(message) {
    Shadwick.toast(message, {variant: 'success', title: 'A little progress', duration: 6000});
  }
  const capital = word => word.charAt(0).toUpperCase() + word.slice(1);
  function describeLook() {
    const look = site.get();
    const resolved = ShadwickMode.isDark() ? 'Dark' : 'Light';
    document.querySelector('#preview-description').textContent =
      `${capital(look.skin)} · ${capital(look.theme)} · ${look.mode === 'system' ? `System (${resolved})` : resolved}`;
  }
  document.querySelector('.demo-submit').disabled = false;
  document.querySelector('#open-project').disabled = false;
  document.querySelector('#open-confirm').disabled = false;
  document.querySelector('#project-actions').disabled = false;
  document.querySelector('#open-sheet').disabled = false;
  layoutSelect.disabled = false;
  layoutSelect.addEventListener('change', () => {
    const navigation = document.querySelector('#studio-sidebar');
    const header = document.querySelector('.studio-workspace');
    const surface = document.querySelector('.studio-surface');
    const inHeader = layoutSelect.value === 'header';
    if (navigation.matches(':popover-open')) navigation.hidePopover();
    navigation.querySelectorAll('[popover]:popover-open').forEach(popup => Shadwick.closePopover(popup.id));
    preview.dataset.layout = layoutSelect.value;
    if (inHeader) {
      navigation.dataset.placement = 'header';
      preview.insertBefore(header, surface);
      header.insertBefore(navigation, header.querySelector('.sw-site-header-end'));
    } else {
      delete navigation.dataset.placement;
      preview.insertBefore(navigation, surface);
      surface.prepend(header);
    }
    [navigation.querySelector('.sw-sidebar-header'), navigation.querySelector('.sw-sidebar-footer')].forEach(part => {
      part.toggleAttribute('data-panel-only', inHeader);
    });
  });
  describeLook();
  document.addEventListener('shadwick-site-look', describeLook);
  document.addEventListener('sw-mode-change', describeLook);

  document.querySelector('#close-java').addEventListener('click', () => Shadwick.closePopover('java-popover'));

  const accountRoots = Array.from(document.querySelectorAll('.studio-account'));
  function previewAccount(signedIn, source) {
    accountRoots.forEach(root => {
      root.querySelector('.sw-user-menu-dropdown').hidden = !signedIn;
      root.querySelector('[data-account-sign-in]').hidden = signedIn;
    });
    (source.querySelector(signedIn ? '.sw-user-menu-trigger' : '[data-account-sign-in]')).focus();
  }
  document.querySelectorAll('[data-account-action]').forEach(button => {
    button.disabled = false;
    button.addEventListener('click', () => {
      const root = button.closest('.studio-account');
      Shadwick.closePopover(button.closest('[popover]').id);
      if (button.dataset.accountAction === 'sign-out') {
        previewAccount(false, root);
      } else {
        const sidebar = document.querySelector('.studio-sidebar');
        if (sidebar.matches(':popover-open')) sidebar.hidePopover();
        expandPreview();
        document.querySelector(button.dataset.accountAction === 'account' ? '#demo-name' : '#demo-quiet').focus();
      }
    });
  });
  document.querySelectorAll('[data-account-sign-in]').forEach(button => {
    button.disabled = false;
    button.addEventListener('click', () => {
      previewAccount(true, button.closest('.studio-account'));
    });
  });

  const preferences = document.querySelector('.choice-demo');
  preferences.addEventListener('change', () => {
    const updates = document.querySelector('#demo-updates').checked ? 'on' : 'off';
    const quiet = document.querySelector('#demo-quiet').checked ? 'on' : 'off';
    const digest = preferences.querySelector('input[name="digest"]:checked').value;
    document.querySelector('#demo-preferences-status').textContent =
      `Email updates ${updates} · Quiet hours ${quiet} · ${digest} digest.`;
  });

  const profileForm = document.querySelector('#profile-form');
  function validate(input, errorId, message) {
    const valid = input.validity.valid && input.value.trim().length > 0;
    input.setAttribute('aria-invalid', String(!valid));
    document.getElementById(errorId).textContent = valid ? '' : message;
    return valid;
  }
  profileForm.addEventListener('submit', event => {
    event.preventDefault();
    const name = document.querySelector('#demo-name');
    const email = document.querySelector('#demo-email');
    const nameValid = validate(name, 'demo-name-error', 'Please enter your name.');
    const emailValid = validate(email, 'demo-email-error', 'Please enter a valid email address.');
    const seats = document.querySelector('#demo-seats');
    const seatsValid = validate(seats, 'demo-seats-error', 'Choose between 1 and 10 seats.');
    if (!nameValid || !emailValid || !seatsValid) { (!nameValid ? name : !emailValid ? email : seats).focus(); return; }
    const plan = document.querySelector('#demo-plan');
    const teams = Array.from(document.querySelector('#demo-teams').selectedOptions, option => option.text);
    const teamSummary = teams.length ? `Teams: ${teams.join(', ')}.` : 'No teams selected.';
    notify(`Looking good, ${name.value.trim().split(/\s+/)[0]}. ${plan.selectedOptions[0].text} plan selected. ${teamSummary} This demo stays in your browser.`);
  });
  document.querySelectorAll('[data-demo-variant]').forEach(button => {
    button.addEventListener('click', () => notify(`${button.dataset.demoVariant} button. Same Wicket API, a different expression.`));
  });

  const projectName = document.querySelector('#project-name');
  const projectDate = document.querySelector('#project-date');
  document.querySelector('#open-project').addEventListener('click', () => {
    document.querySelector('#project-form').reset();
    document.querySelector('#project-error').textContent = '';
    projectName.removeAttribute('aria-invalid');
    projectDate.removeAttribute('aria-invalid');
    document.querySelector('#project-date-error').textContent = '';
    dialog.showModal();
    projectName.focus();
  });
  document.querySelectorAll('[data-close-dialog]').forEach(button => button.addEventListener('click', () => dialog.close()));
  document.querySelector('#project-form').addEventListener('submit', event => {
    event.preventDefault();
    if (!validate(projectName, 'project-error', 'Give your idea a name.')) { projectName.focus(); return; }
    const dateValid = projectDate.validity.valid;
    projectDate.setAttribute('aria-invalid', String(!dateValid));
    document.querySelector('#project-date-error').textContent = dateValid ? '' : 'Choose a valid launch date.';
    if (!dateValid) { projectDate.focus(); return; }
    dialog.close();
    const launch = projectDate.value ? ` Launch date: ${projectDate.value}.` : '';
    const file = document.querySelector('#project-file').files[0];
    const attachment = file ? ` Reference: ${file.name}.` : '';
    notify(`“${projectName.value.trim()}” is a great start.${launch}${attachment} Demo only — nothing was saved.`);
  });
  dialog.addEventListener('close', () => document.querySelector('#open-project').focus());
  document.querySelector('#open-confirm').addEventListener('click', () => confirmation.showModal());
  document.querySelector('#menu-delete').addEventListener('click', () => confirmation.showModal());
  document.querySelectorAll('[data-menu-action]').forEach(item => {
    item.addEventListener('click', () => notify(`${item.dataset.menuAction} selected. Demo only — nothing was saved.`));
  });
  document.querySelector('#confirm-delete').addEventListener('click', () => {
    confirmation.close();
    notify('Deletion confirmed. Demo only — nothing was deleted.');
  });
  document.querySelector('#open-sheet').addEventListener('click', () => sheet.showModal());
  document.querySelectorAll('[data-close-overlay]').forEach(button => {
    button.addEventListener('click', () => button.closest('dialog').close());
  });
  // Native closedby handles this in current browsers; keep the same behavior in older ones.
  for (const overlay of [dialog, sheet, attachmentPreview, invoicePreview]) {
    let backdropPointer = false;
    const outside = event => {
      const rect = overlay.getBoundingClientRect();
      return event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom;
    };
    overlay.addEventListener('pointerdown', event => { backdropPointer = event.target === overlay && outside(event); });
    overlay.addEventListener('click', event => {
      if (backdropPointer && event.target === overlay && outside(event)) overlay.close();
      backdropPointer = false;
    });
  }

  // On narrow screens the preview starts with its most telling examples; the rest is one tap away.
  const more = document.querySelector('#studio-expand');
  const compactQuery = window.matchMedia('(max-width: 760px)');
  function expandPreview() {
    delete preview.dataset.compact;
    more.setAttribute('aria-expanded', 'true');
    more.querySelector('span').textContent = 'Show fewer examples';
  }
  function compactPreview() {
    preview.dataset.compact = '';
    more.setAttribute('aria-expanded', 'false');
    more.querySelector('span').textContent = 'Show the full preview';
  }
  more.hidden = false;
  if (compactQuery.matches) compactPreview(); else expandPreview();
  more.addEventListener('click', () => {
    if (more.getAttribute('aria-expanded') === 'true') {
      compactPreview();
      preview.scrollIntoView({block: 'nearest'});
    } else {
      expandPreview();
    }
    more.focus();
  });
  // A month link or fragment that targets a tucked-away example reveals it first.
  window.addEventListener('hashchange', () => {
    const target = location.hash && document.getElementById(decodeURIComponent(location.hash.slice(1)));
    if (target && target.closest('.studio-extra')) expandPreview();
  });

  // The native header menu closes after navigation, on Escape and when focus or a click leaves it.
  const siteMenu = document.querySelector('.site-menu');
  siteMenu.addEventListener('click', event => { if (event.target.closest('a')) siteMenu.open = false; });
  siteMenu.addEventListener('keydown', event => {
    if (event.key === 'Escape' && siteMenu.open) { siteMenu.open = false; siteMenu.querySelector('summary').focus(); }
  });
  document.addEventListener('click', event => { if (siteMenu.open && !siteMenu.contains(event.target)) siteMenu.open = false; });
  siteMenu.addEventListener('focusout', event => { if (event.relatedTarget && !siteMenu.contains(event.relatedTarget)) siteMenu.open = false; });

  // Skin gallery: each sample is a real bundle in its own frame, in the page's theme and mode. Try picks the
  // skin for the whole page, as the hero's picker does.
  const tiles = Array.from(document.querySelectorAll('.skin-tile'));
  function syncGallery() {
    const look = site.get();
    tiles.forEach(tile => {
      const current = tile.dataset.skin === look.skin;
      tile.toggleAttribute('data-current', current);
      tile.querySelector('[data-skin-choice]').setAttribute('aria-pressed', String(current));
      const frame = tile.querySelector('iframe');
      try { if (frame.contentWindow.ShadwickSample) frame.contentWindow.ShadwickSample.show(site.withSkin(look, tile.dataset.skin)); } catch { /* not loaded yet */ }
    });
  }
  tiles.forEach(tile => {
    const button = tile.querySelector('[data-skin-choice]');
    button.hidden = false;
    button.addEventListener('click', async () => {
      const {skin, theme} = site.withSkin(site.get(), button.dataset.skinChoice);
      if (!(await site.set({skin, theme}))) notify('This skin could not load. Please try again.');
    });
  });
  syncGallery();
  document.addEventListener('shadwick-site-look', syncGallery);
  document.addEventListener('sw-mode-change', syncGallery);
  // Same-origin samples report their card height; every frame takes the tallest so rows line up.
  const sampleHeights = new Map();
  let heightRules = null;
  try {
    heightRules = new CSSStyleSheet();
    document.adoptedStyleSheets = [...document.adoptedStyleSheets, heightRules];
  } catch { /* Without constructable stylesheets every frame keeps the default height. */ }
  window.addEventListener('message', event => {
    if (event.origin !== location.origin || !event.data || event.data.type !== 'shadwick-sample-height') return;
    const frame = tiles.map(tile => tile.querySelector('iframe')).find(candidate => candidate.contentWindow === event.source);
    const height = Number(event.data.height);
    if (!frame || !Number.isFinite(height) || height < 120 || height > 900) return;
    sampleHeights.set(frame, height);
    if (heightRules) heightRules.replaceSync(`.skin-gallery { --sample-height: ${Math.max(...sampleHeights.values())}px; }`);
  });

  async function copy(text) {
    if (navigator.clipboard && window.isSecureContext) { await navigator.clipboard.writeText(text); return; }
    // The fallback also supports a local HTTP preview without the Clipboard API.
    const field = document.createElement('textarea');
    field.value = text;
    field.setAttribute('readonly', '');
    field.className = 'clipboard-fallback';
    document.body.appendChild(field);
    field.select();
    const succeeded = document.execCommand('copy');
    field.remove();
    if (!succeeded) throw new Error('Clipboard unavailable');
  }
  document.querySelectorAll('[data-copy], [data-copy-text]').forEach(button => {
    button.addEventListener('click', async () => {
      const text = button.dataset.copyText ?? document.getElementById(button.dataset.copy).textContent;
      try { await copy(text); notify('Copied. Go make something good.'); }
      catch { notify('Copy is unavailable here. You can select and copy the code directly.'); }
      button.focus();
    });
  });
})();
