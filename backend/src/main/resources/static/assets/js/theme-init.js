(function () {
    'use strict';
    try {
        var mode = localStorage.getItem('simmen-theme') || 'light';
        var isSystemDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
        var resolved = mode === 'system' ? (isSystemDark ? 'dark' : 'light') : (mode === 'dark' ? 'dark' : 'light');
        var root = document.documentElement;
        root.dataset.theme = resolved;
        root.dataset.bsTheme = resolved;
        root.dataset.themeMode = mode;
        var csMeta = document.querySelector('meta[name="color-scheme"]');
        if (csMeta) {
            csMeta.content = mode === 'system' ? 'light dark' : resolved;
        }
    } catch (e) {}
})();
