(function () {
    function update() {
        var output = document.querySelector('[data-mode-demo-status]');
        if (!output || !window.ShadwickMode) return;
        var mode = window.ShadwickMode.getMode();
        output.textContent = 'Preference: ' + mode.charAt(0).toUpperCase() + mode.slice(1)
            + ' · Currently ' + (window.ShadwickMode.isDark() ? 'dark' : 'light') + '.';
    }
    document.addEventListener('sw-mode-change', update);
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', update); else update();
})();
