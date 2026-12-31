// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
// Reads the gyroscope over HTTPS and passes the angles to the ScanRemote page that opened this tab.
// Nothing is sent to this site: there are no requests here at all.
(function () {
    'use strict';
    const $ = id => document.getElementById(id);
    const T = {
        ru: { idle: 'Откройте ScanRemote на телевизоре и наведите камеру телефона на код.', start: 'Включить гироскоп', hold: 'Удерживайте и наклоняйте телефон', prev: 'Назад', next: 'Дальше', click: 'Нажать', close: 'Вернуться к пульту', live: 'Связь с пультом есть', lost: 'Пульт не отвечает. Вернитесь к нему и откройте гироскоп снова.', none: 'В этом телефоне нет гироскопа или доступ к нему запрещён.' },
        ky: { idle: 'Сыналгыдан ScanRemote колдонмосун ачып, телефондун камерасын кодго каратыңыз.', start: 'Гироскопту күйгүзүү', hold: 'Басып туруп, телефонду кыйшайтыңыз', prev: 'Артка', next: 'Кийинки', click: 'Басуу', close: 'Пультка кайтуу', live: 'Пульт менен байланыш бар', lost: 'Пульт жооп бербейт. Ага кайтып, гироскопту кайра ачыңыз.', none: 'Бул телефондо гироскоп жок же ага уруксат берилген эмес.' },
        en: { idle: 'Open ScanRemote on your TV and point your phone camera at the code.', start: 'Turn on tilt', hold: 'Hold and tilt your phone', prev: 'Previous', next: 'Next', click: 'Click', close: 'Back to the remote', live: 'Connected to the remote', lost: 'The remote is not answering. Go back to it and open tilt again.', none: 'This phone has no gyroscope, or access to it is blocked.' }
    };
    const args = new URLSearchParams(location.hash.slice(1));
    const lang = [args.get('lang'), ...(navigator.languages || [navigator.language]).map(l => l.slice(0, 2))].find(l => Object.hasOwn(T, l)) || 'en', t = T[lang];
    document.documentElement.lang = lang;
    $('idleText').textContent = t.idle;

    // Only a page on a home network may receive the angles.
    const from = args.get('from') || '';
    const home = /^http:\/\/(10\.\d+|192\.168|172\.(1[6-9]|2\d|3[01])|169\.254|127\.0)\.\d+\.\d+(:\d+)?$/.test(from);
    const remote = window.opener;
    if (!home || !remote) return;

    const say = m => { try { remote.postMessage(m, from); } catch (e) { /* the remote was closed */ } };
    $('idle').hidden = true; $('tilt').hidden = false;
    const mouse = args.get('mode') === 'mouse';
    $('keys').hidden = mouse; $('click').hidden = !mouse;
    ['prev', 'next', 'click', 'close'].forEach(k => { $(k).textContent = t[k]; });

    let answered = Date.now();
    window.addEventListener('message', e => { if (e.source === remote && e.origin === from && e.data && e.data.pong) { answered = e.data.live ? Date.now() : 0; if (e.data.live && ready !== false) $('state').textContent = t.live; } });
    setInterval(() => { say({ ping: true }); if (Date.now() - answered > 4000) $('state').textContent = t.lost; }, 1000);
    say({ ping: true });

    const D = window.DeviceOrientationEvent, aim = $('aim');
    let ready = null, base = null, holding = false, seen = false, sx = 0, sy = 0, frame = 0;
    const ask = !!(D && D.requestPermission);
    aim.textContent = ask ? t.start : t.hold;
    function fail() { ready = false; $('state').textContent = t.none; }
    function listen() { ready = true; aim.textContent = t.hold; window.addEventListener('deviceorientation', turn); setTimeout(() => { if (!seen) fail(); }, 2500); }
    if (!D) fail(); else if (!ask) listen();
    aim.addEventListener('click', () => { if (ask && !ready) D.requestPermission().then(r => (r === 'granted' ? listen() : fail()), fail); });

    function turn(e) {
        if (e.alpha === null) return;
        seen = true; if (ready === false) { ready = true; $('state').textContent = ''; }
        const now = { a: e.alpha, b: e.beta };
        if (holding && base) {
            let dx = base.a - now.a; if (dx > 180) dx -= 360; if (dx < -180) dx += 360;
            sx += dx; sy += base.b - now.b;
            if (!frame) frame = requestAnimationFrame(() => { frame = 0; if (Math.abs(sx) + Math.abs(sy) > 0.05) { say({ dx: sx, dy: sy }); sx = sy = 0; } });
        }
        base = now;
    }
    aim.addEventListener('pointerdown', e => { if (!ready) return; aim.setPointerCapture(e.pointerId); holding = true; base = null; sx = sy = 0; aim.classList.add('down'); say({ aim: 'start' }); });
    ['pointerup', 'pointercancel'].forEach(n => aim.addEventListener(n, () => { if (!holding) return; holding = false; aim.classList.remove('down'); say({ aim: 'end' }); }));
    aim.addEventListener('contextmenu', e => e.preventDefault());
    $('prev').addEventListener('click', () => say({ go: 'prev' }));
    $('next').addEventListener('click', () => say({ go: 'next' }));
    $('click').addEventListener('click', () => say({ click: true }));
    $('close').addEventListener('click', () => window.close());
})();
