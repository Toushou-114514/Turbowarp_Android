/*
 * Turbowarp Android injection layer.
 *
 * Loaded from <head> so the language override happens before the editor bundle
 * reads navigator.language.
 *
 *  - forces the app language onto the editor
 *  - applies the app accent colour / high contrast to the editor
 *  - keeps the editor's project title in sync with the app
 *  - replaces TurboWarp's "save to computer" with the native bridge
 *  - hides the TurboWarp-only menu entries
 */
(function () {
    'use strict';

    var L = {
        save: 'Save',
        saving: 'Saving...',
        failed: 'Save failed',
        notReady: 'Editor is still loading',
        loadFailed: 'Could not open the project'
    };

    function bridge(name) {
        try {
            return (window.TWAndroid && TWAndroid[name]) ? TWAndroid[name] : null;
        } catch (e) {
            return null;
        }
    }

    /* ------------------------------------------------ 1. language (earliest) */

    var LOCALE = '';
    try {
        if (bridge('locale')) LOCALE = TWAndroid.locale();
    } catch (e) { }
    if (LOCALE) {
        var fix = function (prop, value) {
            try {
                Object.defineProperty(window.navigator, prop, {
                    get: function () { return value; },
                    configurable: true
                });
            } catch (e) { }
        };
        fix('language', LOCALE);
        fix('languages', [LOCALE]);
        try { document.documentElement.lang = LOCALE; } catch (e) { }
    }

    /* ------------------------------------------------- 2. dark mode (earliest) */

    var DARK = false;
    try {
        if (bridge('dark')) DARK = TWAndroid.dark() === '1';
    } catch (e) { }
    try {
        if (DARK) localStorage.setItem('tw:theme', '{"gui":"dark"}');
        else localStorage.removeItem('tw:theme');
    } catch (e) { }

    try {
        if (bridge('label')) {
            L.save = TWAndroid.label('save') || L.save;
            L.saving = TWAndroid.label('saving') || L.saving;
            L.failed = TWAndroid.label('failed') || L.failed;
            L.notReady = TWAndroid.label('notready') || L.notReady;
            L.loadFailed = TWAndroid.label('loadfailed') || L.loadFailed;
        }
    } catch (e) { }

    function log(m) {
        try { TWAndroid.log(String(m)); } catch (e) { }
    }

    function toast(m) {
        try { TWAndroid.toast(String(m)); } catch (e) { }
    }

    // ---------------------------------------------------------------- helpers

    function base64(u8) {
        // Chunked encode to avoid stack overflow from
        // String.fromCharCode.apply(null, largeArray) on big projects.
        var out = '';
        var CHUNK = 0x1000; // 4 KiB per apply() call, well under engine limits
        for (var i = 0; i < u8.length; i += CHUNK) {
            out += String.fromCharCode.apply(
                null, u8.subarray(i, Math.min(i + CHUNK, u8.length)));
        }
        return btoa(out);
    }

    function withTimeout(promise, ms, fallback) {
        return new Promise(function (resolve) {
            var done = false;
            var t = setTimeout(function () {
                if (done) return;
                done = true;
                resolve(fallback);
            }, ms);
            Promise.resolve(promise).then(function (v) {
                if (done) return;
                done = true;
                clearTimeout(t);
                resolve(v);
            }, function () {
                if (done) return;
                done = true;
                clearTimeout(t);
                resolve(fallback);
            });
        });
    }

    function waitForVm() {
        return new Promise(function (resolve) {
            var tries = 0;
            // 30 s * 300 ms = 9 s of polling, then a slow fallback that never gives
            // up outright: large projects can take a while to initialise and a
            // silent timeout used to leave the user staring at a blank editor.
            var fast = setInterval(function () {
                tries++;
                if (window.vm && window.vm.initialized) {
                    clearInterval(fast);
                    resolve(window.vm);
                } else if (tries > 30) {
                    clearInterval(fast);
                    slow();
                }
            }, 300);
            function slow() {
                var slowTries = 0;
                var timer = setInterval(function () {
                    slowTries++;
                    if (window.vm && window.vm.initialized) {
                        clearInterval(timer);
                        resolve(window.vm);
                    } else if (slowTries > 60) {
                        clearInterval(timer);
                        toast(L.notReady);
                        log('vm never became ready (' + Math.round((tries * 0.3) + (slowTries * 2)) + 's)');
                        resolve(null);
                    }
                }, 2000);
            }
        });
    }

    // ---------------------------------------------------------------- theming

    function hexToRgb(hex) {
        var h = String(hex || '').replace('#', '');
        if (h.length === 3) h = h[0] + h[0] + h[1] + h[1] + h[2] + h[2];
        var n = parseInt(h, 16);
        if (isNaN(n)) return [255, 76, 76];
        return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
    }

    function shade(hex, f) {
        var c = hexToRgb(hex);
        return 'rgb(' + Math.round(c[0] * f) + ',' + Math.round(c[1] * f) + ',' + Math.round(c[2] * f) + ')';
    }

    function tint(hex, f) {
        var c = hexToRgb(hex);
        return 'rgb(' + Math.round(c[0] + (255 - c[0]) * f) + ',' +
            Math.round(c[1] + (255 - c[1]) * f) + ',' +
            Math.round(c[2] + (255 - c[2]) * f) + ')';
    }

    function applyFont() {
        var key = '';
        try { if (bridge('font')) key = TWAndroid.font() || ''; } catch (e) { }
        if (!key || key === 'system') return;
        if (document.getElementById('tw-font-style')) return;
        var file = key + '.ttf';
        // Google fonts are downloaded/cached on the native side; ask for the
        // local cache filename (blocking call, runs off the UI thread natively).
        if (key.indexOf('g:') === 0) {
            try {
                var local = TWAndroid.ensureFont && TWAndroid.ensureFont();
                if (!local) return;                 // not downloaded yet -> keep default
                file = local;                        // e.g. gf_Roboto.ttf
            } catch (e) { return; }
        }
        var safe = file.replace(/[^A-Za-z0-9_.?=&-]/g, '');
        var st = document.createElement('style');
        st.id = 'tw-font-style';
        st.textContent =
            "@font-face{font-family:'TWF';src:url('/__font/" + safe + "') format('truetype');" +
            "font-display:swap;}" +
            "html,body{font-family:'TWF',-apple-system,'Segoe UI',sans-serif !important;}";
        (document.head || document.documentElement).appendChild(st);
        log('font applied: ' + key);
    }

    window.__twReapplyFont = function () {
        var old = document.getElementById('tw-font-style');
        if (old) old.parentNode.removeChild(old);
        applyFont();
    };

    window.__twRefreshAppearance = function () {
        applyTheme();
    };

    function applyTheme() {
        var accent = '#ff4c4c';
        var hc = false;
        var darkMode = '0';
        try {
            if (bridge('accent')) accent = TWAndroid.accent() || accent;
            if (bridge('highContrast')) hc = TWAndroid.highContrast() === '1';
            if (bridge('dark')) darkMode = TWAndroid.dark() || '0';
        } catch (e) { }

        var dark = shade(accent, 0.78);
        var c = hexToRgb(accent);
        var rgba = function (a) {
            return 'rgba(' + c[0] + ',' + c[1] + ',' + c[2] + ',' + a + ')';
        };

        var map = {
            '--motion-primary': accent,
            '--motion-primary-default': accent,
            '--motion-primary-transparent': rgba(0.9),
            '--motion-primary-transparent-default': rgba(0.9),
            '--motion-tertiary': dark,
            '--motion-tertiary-default': dark,
            '--looks-secondary': accent,
            '--looks-secondary-default': accent,
            '--looks-transparent': rgba(0.35),
            '--looks-transparent-default': rgba(0.35),
            '--looks-light-transparent': rgba(0.15),
            '--looks-light-transparent-default': rgba(0.15),
            '--looks-secondary-dark': dark,
            '--looks-secondary-dark-default': dark,
            '--drop-highlight': tint(accent, 0.35),
            '--drop-highlight-default': tint(accent, 0.35),
            '--menu-bar-background': accent,
            '--menu-bar-background-default': accent,
            '--ui-modal-header-background': accent,
            '--ui-modal-header-background-default': accent
        };
        if (hc) {
            // Pair foreground and background by the actual UI mode. Using black
            // text on a black menu bar (or the reverse) made controls unreadable.
            var isDark = darkMode === '1';
            var hcText = isDark ? '#ffffff' : '#000000';
            var hcSurface = isDark ? '#000000' : '#ffffff';
            var hcAccent = isDark ? '#ffffff' : '#000000';
            var hcOnAccent = isDark ? '#000000' : '#ffffff';
            map['--text-primary'] = hcText;
            map['--text-primary-default'] = hcText;
            map['--text-primary-transparent'] = isDark ? 'rgba(255,255,255,0.85)' : 'rgba(0,0,0,0.85)';
            map['--text-primary-transparent-default'] = map['--text-primary-transparent'];
            map['--menu-bar-background'] = hcSurface;
            map['--menu-bar-background-default'] = hcSurface;
            map['--ui-black-transparent'] = isDark ? 'rgba(0,0,0,0.45)' : 'rgba(0,0,0,0.25)';
            map['--ui-black-transparent-default'] = map['--ui-black-transparent'];
            map['--menu-bar-foreground'] = hcText;
            map['--motion-primary'] = hcAccent;
            map['--motion-primary-default'] = hcAccent;
            map['--looks-secondary'] = hcAccent;
            map['--looks-secondary-default'] = hcAccent;
            root = document.documentElement;
            saveOnColor = hcOnAccent;
            if (root) root.style.setProperty('--tw-hc-on-accent', hcOnAccent);
        }

        var saveOnColor = '#ffffff';
        var root = document.documentElement;
        saveOnColor = '#ffffff';
        if (!root) return;
        for (var k in map) {
            if (Object.prototype.hasOwnProperty.call(map, k)) {
                root.style.setProperty(k, map[k]);
            }
        }
        var btn = document.getElementById('tw-save-btn');
        if (btn) {
            btn.style.background = hc ? (darkMode === '1' ? '#ffffff' : '#000000') : accent;
            btn.style.color = hc ? saveOnColor : '#ffffff';
        }
    }

    // ------------------------------------------------------------- thumbnails

    window.__twSnapshot = function () {
        return new Promise(function (resolve) {
            try {
                var r = window.vm && window.vm.renderer;
                if (!r) return resolve('');
                if (r.requestSnapshot) {
                    var done = false;
                    var guard = setTimeout(function () {
                        if (!done) { done = true; resolve(legacySnapshot()); }
                    }, 1500);
                    r.requestSnapshot(function (dataUrl) {
                        if (done) return;
                        done = true;
                        clearTimeout(guard);
                        resolve(!dataUrl ? legacySnapshot() : dataUrl);
                    });
                } else {
                    resolve(legacySnapshot());
                }
            } catch (e) {
                resolve('');
            }
        });
    };

    function legacySnapshot() {
        try {
            var c = window.vm && window.vm.renderer && window.vm.renderer.canvas;
            return c ? c.toDataURL('image/png') : '';
        } catch (e) {
            return '';
        }
    }

    // ------------------------------------------------------------ project title

    var titleKnown = null;

    function titleInput() {
        return document.querySelector('input[class*="project-title-input"]');
    }

    function readTitle() {
        var el = titleInput();
        return el ? el.value.trim() : '';
    }

    function pushTitle(name) {
        var el = titleInput();
        if (!el || !name || el.value === name) return;
        try {
            var setter = Object.getOwnPropertyDescriptor(
                window.HTMLInputElement.prototype, 'value').set;
            setter.call(el, name);
            el.dispatchEvent(new Event('input', { bubbles: true }));
            titleKnown = name;
        } catch (e) {
            log('title set failed: ' + e);
        }
    }

    function hookTitle() {
        var el = titleInput();
        if (!el || el.__twTitleHooked) return;
        el.__twTitleHooked = true;
        if (titleKnown === null) {
            try { titleKnown = TWAndroid.projectTitle(); } catch (e) { titleKnown = ''; }
            if (titleKnown) pushTitle(titleKnown);
        }
        var pendingTimer = null;
        var send = function () {
            var v = el.value.trim();
            if (!v || v === titleKnown) return;
            titleKnown = v;
            try { TWAndroid.setTitle(v); } catch (e) { }
        };
        el.addEventListener('input', function () {
            if (pendingTimer) clearTimeout(pendingTimer);
            pendingTimer = setTimeout(send, 600);
        });
        el.addEventListener('blur', function () {
            if (pendingTimer) clearTimeout(pendingTimer);
            send();
        });
    }

    // ------------------------------------------------------------------- save

    window.__twSave = function () {
        var vm = window.vm;
        if (!vm || !vm.saveProjectSb3) {
            toast(L.notReady);
            return;
        }
        toast(L.saving);
        var name = readTitle();
        try { TWAndroid.startSave(name); } catch (e) { }
        withTimeout(vm.saveProjectSb3(), 30000, null).then(function (blob) {
            if (!blob) {
                toast(L.failed);
                try { TWAndroid.endSave(''); } catch (e) { }
                return;
            }
            return blob.arrayBuffer().then(function (buffer) {
                var bytes = new Uint8Array(buffer);
                var CHUNK = 64 * 1024;
                var i = 0;
                // 异步分片发送，避免同步 for 循环阻塞 UI 线程（大项目会 ANR）。
                function sendNext() {
                    if (i >= bytes.length) {
                        return withTimeout(window.__twSnapshot(), 2500, '').then(function (thumb) {
                            TWAndroid.endSave(thumb || '');
                        });
                    }
                    var end = Math.min(i + CHUNK, bytes.length);
                    try { TWAndroid.chunk(base64(bytes.subarray(i, end))); } catch (e) {
                        log('chunk send failed: ' + e);
                        toast(L.failed);
                        try { TWAndroid.endSave(''); } catch (e2) { }
                        return;
                    }
                    i = end;
                    setTimeout(sendNext, 0);
                }
                return sendNext();
            });
        }).catch(function (e) {
            log('save error: ' + e);
            toast(L.failed + ': ' + e);
            try { TWAndroid.endSave(''); } catch (e2) { }
        });
    };

    // ------------------------------------------------------------------- load

    var loadStarted = false;

    window.__twLoad = function () {
        if (loadStarted) return;
        loadStarted = true;
        waitForVm().then(function (vm) {
            if (!vm) {
                toast(L.notReady);
                log('vm never became ready');
                return;
            }
            fetch('/__local/project.sb3?t=' + Date.now(), { cache: 'no-store' })
                .then(function (res) {
                    if (!res.ok) throw new Error('http ' + res.status);
                    return res.arrayBuffer();
                })
                .then(function (buffer) {
                    if (buffer.byteLength < 100) throw new Error('empty project');
                    vm.loadProject(buffer).then(function () {
                        log('project loaded (' + buffer.byteLength + ' bytes)');
                        setTimeout(hookTitle, 800);
                    }).catch(function (e) {
                        log('vm.loadProject failed: ' + e);
                        dropProject(buffer);
                    });
                })
                .catch(function (e) {
                    log('load failed: ' + e);
                    if (String(e).indexOf('http 404') >= 0 || String(e).indexOf('empty') >= 0) {
                        toast(L.loadFailed + ': 项目不存在或已损坏');
                        return;
                    }
                    TWAndroid.reportProblem(L.loadFailed + ': ' + e);
                });
        });
    };

    function dropProject(buffer) {
        // Load an .sb3 buffer into the editor. Prefer the editor's own loadProject API
        // so the material/costume/sound galleries populate correctly; fall back to
        // dispatching drag events across likely drop zones; last resort is a
        // synthetic file-input change event.
        var done = false;
        function finish() {
            if (done) return;
            done = true;
            log('dropProject finished');
        }

        // 1. Native loadProject API (best - populates galleries correctly)
        try {
            var vm = window.vm;
            if (vm && vm.loadProject) {
                vm.loadProject(buffer).then(function () {
                    log('loadProject succeeded');
                    finish();
                }).catch(function (e) {
                    log('loadProject failed: ' + e);
                    // fall through to drag fallback
                    attemptDrag();
                });
                return;
            }
        } catch (e) {
            log('loadProject threw: ' + e);
        }

        // 2. Drag-and-drop fallback
        attemptDrag();

        function attemptDrag() {
            try {
                var file = new File([buffer], 'project.sb3',
                    { type: 'application/x-scratch-project' });
                var dt = new DataTransfer();
                dt.items.add(file);
                try {
                    if (dt.items[0] && dt.items[0].getAsFile) {
                        var f = dt.items[0].getAsFile();
                        if (f) log('drag transfer item size: ' + f.size);
                    }
                } catch (e) { }

                var points = [
                    [window.innerWidth / 2, window.innerHeight / 2],
                    [window.innerWidth * 0.30, window.innerHeight * 0.55],
                    [window.innerWidth * 0.70, window.innerHeight * 0.55],
                    [window.innerWidth / 2, window.innerHeight * 0.75]
                ];
                var dispatched = 0;
                for (var i = 0; i < points.length; i++) {
                    var target = document.elementFromPoint(
                        Math.round(points[i][0]), Math.round(points[i][1]));
                    if (!target || target === document.body) continue;
                    var root = target;
                    while (root.parentElement && root.parentElement !== document.body
                        && root.parentElement !== target) {
                        root = root.parentElement;
                    }
                    [root, target].forEach(function (el) {
                        if (!el) return;
                        el.dispatchEvent(new DragEvent('dragenter', {
                            bubbles: true, cancelable: true, dataTransfer: dt
                        }));
                        el.dispatchEvent(new DragEvent('dragover', {
                            bubbles: true, cancelable: true, dataTransfer: dt
                        }));
                        el.dispatchEvent(new DragEvent('drop', {
                            bubbles: true, cancelable: true, dataTransfer: dt
                        }));
                        dispatched++;
                    });
                }
                log('drop dispatched at ' + dispatched + ' targets');
            } catch (e) {
                log('drop failed: ' + e);
            }
        }

        // 3. Last resort: file-input change event (input.files is read-only,
        // so we dispatch a synthetic event with the file in DataTransfer).
        setTimeout(function () {
            if (done) return;
            try {
                var input = document.querySelector('input[type="file"]');
                if (input) {
                    var dt = new DataTransfer();
                    dt.items.add(new File([buffer], 'project.sb3',
                        { type: 'application/x-scratch-project' }));
                    var ev = new Event('change', { bubbles: true, cancelable: true });
                    ev.dataTransfer = dt;
                    input.dispatchEvent(ev);
                    log('load dispatched via file-input change event');
                    finish();
                } else {
                    log('no file input found');
                    finish();
                }
            } catch (e) {
                log('file-input change event failed: ' + e);
                finish();
            }
        }, 500);
    }

    // -------------------------------------------------- remove TurboWarp-only UI

    var HIDE_RULES = [
        // "See Project Page" / "查看作品页面"
        function (t) { return /project\s*page/i.test(t) || t.indexOf('作品页面') >= 0; },
        // "TurboWarp Feedback" / "TurboWarp 反馈"
        function (t) { return /turbowarp\s*feedback/i.test(t) || (t.indexOf('TurboWarp') >= 0 && t.indexOf('反馈') >= 0); },
        // TurboWarp's own save / export entries (the app has its own save)
        function (t) { return /^保存到(文件|电脑|计算机|本地)|^另存为|^打包作品/.test(t); },
        function (t) { return /^save (as|to)/i.test(t) || /^package project/i.test(t); }
    ];

    function shouldHide(t) {
        for (var i = 0; i < HIDE_RULES.length; i++) {
            try { if (HIDE_RULES[i](t)) return true; } catch (e) { }
        }
        return false;
    }

    // never collapse the menu bar itself or the app root, even if their text happens
    // to match while the editor is still rendering
    function protectedNode(el) {
        if (!el || !el.classList) return true;
        if (el.id === 'app') return true;
        var cls = String(el.className && el.className.baseVal !== undefined
            ? el.className.baseVal : (el.className || ''));
        if (cls.indexOf('gui_menu-bar') >= 0) return true;
        if (cls.indexOf('main-menu') >= 0) return true;
        var tokens = cls.split(/\s+/);
        for (var i = 0; i < tokens.length; i++) {
            // the bar container itself (menu-bar_menu-bar_abc123), not its items
            if (tokens[i] === 'menu-bar_menu-bar' || /^menu-bar_menu-bar_[A-Za-z0-9]+$/.test(tokens[i])) {
                return true;
            }
        }
        return false;
    }

    function looksLikeMenuEntry(el) {
        var cur = el;
        for (var i = 0; i < 4 && cur && cur !== document.body; i++) {
            var cls = (cur.className || '').toString();
            if (cls.indexOf('menu') >= 0) return true;
            cur = cur.parentElement;
        }
        return false;
    }

    function norm(s) {
        return (s || '').replace(/\s+/g, ' ').trim();
    }

    var hiddenTops = [];
    var sweepCount = 0;

    function sweep() {
        // re-apply hiding if React rewrote our style
        for (var h = 0; h < hiddenTops.length; h++) {
            var node = hiddenTops[h];
            if (!node.isConnected) { hiddenTops.splice(h, 1); h--; continue; }
            if (node.style.display !== 'none') node.style.display = 'none';
        }
        // Only menu surfaces can contain the entries we hide, so scope the query
        // to them instead of walking every div/a/button/span/li in the editor DOM.
        var scopes = document.querySelectorAll(
            '[class*="menu-bar"] [class*="menu"], [class*="main-menu"]');
        if (!scopes.length) {
            // The menu has not been rendered yet; retry on a slower cadence.
            sweepCount++;
            if (sweepCount % 2 === 0) return;
            scopes = document.querySelectorAll('[class*="menu"]');
        }
        var nodes;
        try {
            nodes = scopes.length
                ? scopes
                : document.querySelectorAll('div,a,button,span,li');
        } catch (e) {
            return;
        }
        for (var i = 0; i < nodes.length; i++) {
            var el = nodes[i];
            if (el.__twHidden) continue;
            if (el.childElementCount > 8) continue;
            var text = norm(el.textContent);
            if (!text || text.length > 40) continue;
            if (!shouldHide(text)) continue;
            if ((el.closest && el.closest('#tw-editor-actions'))) continue;
            if (!looksLikeMenuEntry(el)) continue;
            var top = el;
            var climbed = 0;
            while (climbed < 3 && top.parentElement && top.parentElement !== document.body &&
                norm(top.parentElement.textContent) === text &&
                !protectedNode(top.parentElement)) {
                top = top.parentElement;
                climbed++;
            }
            if (protectedNode(top)) continue;
            if (top.childElementCount > 4) continue;
            if (top.getBoundingClientRect().height > 64) continue;
            top.style.display = 'none';
            top.__twHidden = true;
            hiddenTops.push(top);
        }
    }

    // ------------------------------------------------- editor top-right actions

    var T = {
        back: '返回',
        settings: '设置',
        zoom: '网页缩放',
        reset: '重置',
        close: '关闭'
    };
    if (LOCALE && LOCALE.indexOf('zh') !== 0) {
        T.back = 'Back';
        T.settings = 'Settings';
        T.zoom = 'Page zoom';
        T.reset = 'Reset';
        T.close = 'Close';
    }

    var ZOOM_KEY = 'tw:zoom';
    var zoom = 1;
    try {
        var savedZoom = parseFloat(localStorage.getItem(ZOOM_KEY));
        if (savedZoom >= 0.6 && savedZoom <= 1.6) zoom = savedZoom;
    } catch (e) { }
    var appliedZoom = 0;

    // Page zoom. #app is scaled with transform and its layout box widened to
    // 100vw/z, so the editor reflows instead of being clipped by the
    // overflow:hidden body. The floating actions live outside #app and keep
    // their real size.
    function applyZoom(z, persist) {
        z = Math.min(1.6, Math.max(0.6, z));
        zoom = z;
        if (persist) {
            try { localStorage.setItem(ZOOM_KEY, String(z)); } catch (e) { }
        }
        var pct = document.getElementById('tw-zoom-pct');
        if (pct) pct.textContent = Math.round(z * 100) + '%';
        var slider = document.getElementById('tw-zoom-slider');
        if (slider && parseFloat(slider.value) !== Math.round(z * 100)) {
            slider.value = String(Math.round(z * 100));
        }
        var root = document.getElementById('app');
        if (!root || z === appliedZoom) return;
        appliedZoom = z;
        if (z === 1) {
            root.style.transform = '';
            root.style.width = '';
            root.style.height = '';
            root.style.transformOrigin = '';
        } else {
            root.style.transformOrigin = '0 0';
            root.style.transform = 'scale(' + z + ')';
            root.style.width = 'calc(100vw / ' + z + ')';
            root.style.height = 'calc(100vh / ' + z + ')';
        }
    }

    function icon(d) {
        var ns = 'http://www.w3.org/2000/svg';
        var svg = document.createElementNS(ns, 'svg');
        svg.setAttribute('viewBox', '0 0 24 24');
        svg.setAttribute('width', '20');
        svg.setAttribute('height', '20');
        svg.setAttribute('fill', 'currentColor');
        var path = document.createElementNS(ns, 'path');
        path.setAttribute('d', d);
        svg.appendChild(path);
        return svg;
    }

    function roundButton(id, label, svg) {
        var b = document.createElement('div');
        b.id = id;
        b.setAttribute('role', 'button');
        b.setAttribute('aria-label', label);
        b.setAttribute('title', label);
        b.style.cssText = [
            'width:34px',
            'height:34px',
            'display:flex',
            'align-items:center',
            'justify-content:center',
            'border-radius:17px',
            'background:rgba(20,22,26,.72)',
            'color:#ffffff',
            'cursor:pointer',
            'user-select:none',
            'box-sizing:border-box',
            'box-shadow:0 2px 6px rgba(0,0,0,.28)'
        ].join(';');
        b.appendChild(svg);
        return b;
    }

    function buildSettingsPanel() {
        if (document.getElementById('tw-editor-settings')) return;
        var bg = DARK ? '#24262c' : '#ffffff';
        var fg = DARK ? '#f1f2f4' : '#202227';
        var accent = '#ff4c4c';
        try { if (bridge('accent')) accent = TWAndroid.accent(); } catch (e) { }

        var p = document.createElement('div');
        p.id = 'tw-editor-settings';
        p.style.cssText = [
            'position:fixed',
            'right:10px',
            'width:248px',
            'box-sizing:border-box',
            'padding:14px',
            'border-radius:16px',
            'background:' + bg,
            'color:' + fg,
            'font-family:inherit',
            'box-shadow:0 8px 28px rgba(0,0,0,.4)',
            'z-index:2147483001',
            'display:none'
        ].join(';');

        var head = document.createElement('div');
        head.style.cssText = 'display:flex;align-items:center;justify-content:space-between;margin-bottom:12px;';
        var title = document.createElement('span');
        title.textContent = T.settings;
        title.style.cssText = 'font-size:15px;font-weight:700;';
        var close = document.createElement('span');
        close.id = 'tw-set-close';
        close.textContent = '×';
        close.setAttribute('role', 'button');
        close.setAttribute('aria-label', T.close);
        close.style.cssText = 'font-size:20px;line-height:18px;opacity:.6;cursor:pointer;padding:0 2px;';
        head.appendChild(title);
        head.appendChild(close);
        p.appendChild(head);

        var row = document.createElement('div');
        row.style.cssText = 'display:flex;align-items:center;justify-content:space-between;font-size:13px;opacity:.8;margin-bottom:6px;';
        var lab = document.createElement('span');
        lab.textContent = T.zoom;
        var pct = document.createElement('span');
        pct.id = 'tw-zoom-pct';
        pct.textContent = Math.round(zoom * 100) + '%';
        pct.style.cssText = 'font-variant-numeric:tabular-nums;font-weight:600;';
        row.appendChild(lab);
        row.appendChild(pct);
        p.appendChild(row);

        var slider = document.createElement('input');
        slider.id = 'tw-zoom-slider';
        slider.type = 'range';
        slider.min = '60';
        slider.max = '160';
        slider.step = '5';
        slider.value = String(Math.round(zoom * 100));
        slider.style.cssText = 'width:100%;margin:0 0 12px;accent-color:' + accent + ';';
        slider.addEventListener('input', function () {
            applyZoom(parseFloat(slider.value) / 100, true);
        });
        p.appendChild(slider);

        var reset = document.createElement('button');
        reset.id = 'tw-zoom-reset';
        reset.textContent = T.reset;
        reset.style.cssText = [
            'border:none',
            'padding:6px 12px',
            'border-radius:10px',
            'font-family:inherit',
            'font-size:12px',
            'cursor:pointer',
            'color:' + fg,
            'background:' + (DARK ? 'rgba(255,255,255,.12)' : 'rgba(0,0,0,.07)')
        ].join(';');
        reset.addEventListener('click', function () {
            applyZoom(1, true);
        });
        p.appendChild(reset);

        close.addEventListener('click', function () {
            p.style.display = 'none';
        });
        document.body.appendChild(p);

        // Tap anywhere outside the panel to dismiss it.
        document.addEventListener('mousedown', function (e) {
            if (p.style.display !== 'block') return;
            if (p.contains(e.target)) return;
            var btn = document.getElementById('tw-settings-btn');
            if (btn && btn.contains(e.target)) return;
            p.style.display = 'none';
        }, true);
    }

    function toggleSettings() {
        buildSettingsPanel();
        var p = document.getElementById('tw-editor-settings');
        if (!p) return;
        if (p.style.display === 'block') {
            p.style.display = 'none';
            return;
        }
        var actions = document.getElementById('tw-editor-actions');
        if (actions) {
            var r = actions.getBoundingClientRect();
            p.style.top = Math.round(r.bottom + 8) + 'px';
        }
        p.style.display = 'block';
        applyZoom(zoom, false);
    }

    function positionActions() {
        var actions = document.getElementById('tw-editor-actions');
        if (!actions) return;
        var bar = document.querySelector('[class*="menu-bar_menu-bar"]');
        if (!bar) return;
        var rect = bar.getBoundingClientRect();
        if (rect.height <= 0) return;
        var top = Math.max(4, rect.top + (rect.height - 34) / 2);
        actions.style.top = Math.round(top) + 'px';
    }

    function ensureActions() {
        var existing = document.getElementById('tw-editor-actions');
        if (existing) {
            positionActions();
            applyZoom(zoom, false);
            return;
        }
        var bar = document.querySelector('[class*="menu-bar_menu-bar"]');
        if (!bar) {
            // Menu bar not rendered yet (React still mounting). Retry on next
            // schedule tick instead of silently giving up. Only one retry timer
            // at a time; clear it when the menu bar appears or the page unloads.
            if (!window.__twSaveRetry) {
                window.__twSaveRetry = setInterval(function () {
                    var b = document.querySelector('[class*="menu-bar_menu-bar"]');
                    if (b && b.getBoundingClientRect().height > 0) {
                        clearInterval(window.__twSaveRetry);
                        window.__twSaveRetry = null;
                        ensureActions();
                    }
                }, 500);
            }
            return;
        }
        var rect = bar.getBoundingClientRect();
        if (rect.height <= 0) return;

        var actions = document.createElement('div');
        actions.id = 'tw-editor-actions';
        actions.style.cssText = [
            'position:fixed',
            'right:10px',
            'display:flex',
            'align-items:center',
            'gap:8px',
            'z-index:2147483000'
        ].join(';');

        var back = roundButton('tw-back-btn', T.back,
            icon('M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20z'));
        back.addEventListener('click', function (e) {
            e.preventDefault();
            e.stopPropagation();
            if (bridge('back')) {
                try { TWAndroid.back(); return; } catch (err) { }
            }
            try { window.history.back(); } catch (err) { }
        }, true);
        actions.appendChild(back);

        var settings = roundButton('tw-settings-btn', T.settings,
            icon('M19.14 12.94c.04-.3.06-.61.06-.94s-.02-.64-.07-.94l2.03-1.58a.5.5 0 0 0 .12-.61l-1.92-3.32a.5.5 0 0 0-.59-.22l-2.39.96a7.3 7.3 0 0 0-1.62-.94l-.36-2.54a.5.5 0 0 0-.48-.41h-3.84a.5.5 0 0 0-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96a.5.5 0 0 0-.59.22L2.74 8.87a.5.5 0 0 0 .12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.5.5 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32a.5.5 0 0 0-.12-.61l-2.01-1.58zM12 15.6a3.6 3.6 0 1 1 0-7.2 3.6 3.6 0 0 1 0 7.2z'));
        settings.addEventListener('click', function (e) {
            e.preventDefault();
            e.stopPropagation();
            toggleSettings();
        }, true);
        actions.appendChild(settings);

        var save = document.createElement('div');
        save.id = 'tw-save-btn';
        save.textContent = L.save;
        save.setAttribute('role', 'button');
        save.style.cssText = [
            'height:34px',
            'min-width:74px',
            'padding:0 18px',
            'display:flex',
            'align-items:center',
            'justify-content:center',
            'box-sizing:border-box',
            'border-radius:17px',
            'background:#ff4c4c',
            'color:#ffffff',
            'font-family:inherit',
            'font-size:14px',
            'font-weight:700',
            'letter-spacing:.5px',
            'cursor:pointer',
            'user-select:none',
            'white-space:nowrap',
            'box-shadow:0 2px 6px rgba(0,0,0,.28)'
        ].join(';');
        save.addEventListener('click', function (e) {
            e.preventDefault();
            e.stopPropagation();
            window.__twSave();
        }, true);
        actions.appendChild(save);

        document.body.appendChild(actions);
        positionActions();
        applyTheme();
        applyZoom(zoom, false);
        log('editor actions added');
    }

    // Keep the floating actions glued to the menu bar across rotation,
    // window resize and fullscreen toggles.
    try {
        window.addEventListener('resize', positionActions);
        window.addEventListener('orientationchange', function () {
            setTimeout(positionActions, 120);
        });
        window.addEventListener('pagehide', function () {
            if (window.__twSaveRetry) {
                clearInterval(window.__twSaveRetry);
                window.__twSaveRetry = null;
            }
        });
    } catch (e) { }

    // --------------------------------------------------------------- observers

    var scheduled = false;
    function schedule() {
        if (scheduled) return;
        scheduled = true;
        setTimeout(function () {
            scheduled = false;
            sweep();
            ensureActions();
            hookTitle();
        }, 400);
    }

    function boot() {
        applyFont();
        applyTheme();
        sweep();
        ensureActions();
        hookTitle();
        try {
            new MutationObserver(schedule).observe(document.documentElement, {
                childList: true,
                subtree: true
            });
        } catch (e) {
            log('observer failed: ' + e);
        }
        setInterval(function () {
            sweep();
            ensureActions();
            hookTitle();
            applyTheme();
        }, 2000);
        if (/[?&]twload=1/.test(window.location.search)) window.__twLoad();
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', boot);
    } else {
        boot();
    }

    log('tw-android layer ready');
})();
