// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
(function () {
    'use strict';
    const $ = id => document.getElementById(id);
    const T = {
        ru: { busy: 'Приложение на экране загружается и не отвечает. Попробуйте через пару секунд.', upNew: 'Для экрана есть новая версия: ', upGo: 'Обновить', upLater: 'Позже', upLoad: 'Загружаю обновление на экран: ', upInstall: 'Обновление устанавливается. Если экран спросит, подтвердите пультом.', lostHint: 'Экран не отвечает. Если его перезагружали, подождите минуту. Не помогло: наведите камеру на код на экране снова, адрес мог измениться.', setup: 'Открыть настройки на экране', byFinger: 'Пальцем', byGyro: 'Гироскоп', gyWait: 'Гироскоп открыт в новой вкладке.', ptOpen: 'Открыть гироскоп', connected: 'На связи', connecting: 'Подключаюсь…', lost: 'Нет связи. Пробую снова…', pair: 'Нужен код с экрана', power: 'Выключить: удерживайте', powerHint: 'Чтобы выключить, удерживайте кнопку', up: 'Вверх', down: 'Вниз', left: 'Влево', right: 'Вправо', back: 'Назад', home: 'Домой', volume: 'Громкость', quieter: 'Тише', louder: 'Громче', mute: 'Звук', play: 'Пауза', mouse: 'Мышь', swipes: 'Свайпы', hintMouse: 'Ведите пальцем, чтобы двигать курсор.\nКоснитесь, чтобы нажать.\nДва пальца прокручивают.', hintSwipe: 'Проведите в нужную сторону, это шаг стрелкой.\nКоснитесь, это OK.', textTitle: 'Напечатать на экране', textLead: 'Откройте на экране строку ввода. Для голоса нажмите микрофон на клавиатуре телефона.', textPh: 'Что написать?', textSend: 'Отправить в поле', textYt: 'Найти в YouTube', slTitle: 'Показать презентацию', slLead: 'Выберите PDF, и он сразу откроется на экране. PowerPoint сначала сохраните в PDF.', slPick: 'Выбрать PDF', slClose: 'Закончить показ', slLaser: 'Водите пальцем по слайду, это лазерная указка.', slNextUp: 'Следующий', slPrev: 'Назад', slBlack: 'Чёрный экран', slNext: 'Дальше', slOf: (a, b) => a + ' из ' + b, slUp: 'Загружаю…', slFail: 'Не получилось загрузить файл.', slEnd: 'Это последний слайд', ptTitle: 'Указка', ptLead: 'Удерживайте кнопку и наклоняйте телефон.', ptHold: 'Удерживать', ptClick: 'Нажать', tabRemote: 'Пульт', tabPad: 'Тачпад', tabText: 'Текст', tabSlides: 'Слайды', tabPointer: 'Указка', pinTitle: 'Код с экрана', pinLead: 'Введите 6 цифр, которые показаны рядом с QR-кодом.', pinGo: 'Подключиться', pinBad: 'Код не подошёл. Проверьте цифры на экране.', pin6: 'Нужно 6 цифр.', a11y_off: 'Чтобы работали стрелки и мышь, включите ScanRemote в спец. возможностях на экране.', a11y_stuck: 'ScanRemote включён, но не запустился. Выключите его в спец. возможностях и включите снова или перезагрузите устройство.', no_field: 'На экране нет открытой строки ввода. Откройте её и отправьте ещё раз.', unsupported: 'Это устройство не поддерживает такую команду.', kbTitle: 'С клавиатуры', kb: [['← ↑ ↓ →', 'стрелки'], ['Enter', 'OK'], ['Esc', 'назад'], ['H', 'домой'], ['Пробел', 'пауза'], ['+ −', 'громкость'], ['M', 'звук'], ['PgUp PgDn', 'слайды']] },
        ky: { busy: 'Экрандагы колдонмо жүктөлүп жатат. Бир нече секунддан кийин кайталаңыз.', upNew: 'Экран үчүн жаңы версия бар: ', upGo: 'Жаңылоо', upLater: 'Кийин', upLoad: 'Жаңылоо экранга жүктөлүүдө: ', upInstall: 'Жаңылоо орнотулууда. Экран сураса, пульт менен ырастаңыз.', lostHint: 'Экран жооп бербей жатат. Кайра жүктөлсө, бир мүнөт күтүңүз. Болбосо, экрандагы кодду кайра сканерлеңиз: дареги өзгөргөн болушу мүмкүн.', setup: 'Экранда жөндөөлөрдү ачуу', byFinger: 'Манжа менен', byGyro: 'Гироскоп', gyWait: 'Гироскоп жаңы барактан ачылды.', ptOpen: 'Гироскопту ачуу', connected: 'Байланышта', connecting: 'Туташууда…', lost: 'Байланыш жок. Кайра аракет кылууда…', pair: 'Экрандагы код керек', power: 'Өчүрүү: басып туруңуз', powerHint: 'Өчүрүү үчүн баскычты басып туруңуз', up: 'Өйдө', down: 'Ылдый', left: 'Солго', right: 'Оңго', back: 'Артка', home: 'Башкы бет', volume: 'Үн', quieter: 'Акырын', louder: 'Катуу', mute: 'Үнсүз', play: 'Тыныгуу', mouse: 'Чычкан', swipes: 'Жылдыруу', hintMouse: 'Курсорду жылдыруу үчүн манжаңызды жүргүзүңүз.\nБасуу үчүн тийиңиз.\nЭки манжа барактайт.', hintSwipe: 'Керектүү тарапка жылдырыңыз.\nOK үчүн тийиңиз.', textTitle: 'Экранга жазуу', textLead: 'Экранда жазуу талаасын ачыңыз. Үн менен жазуу үчүн телефондун клавиатурасындагы микрофонду басыңыз.', textPh: 'Эмне жазабыз?', textSend: 'Талаага жөнөтүү', textYt: 'YouTube\'дан издөө', slTitle: 'Презентация көрсөтүү', slLead: 'PDF тандаңыз, ал дароо экранда ачылат. PowerPoint файлын адегенде PDF кылып сактаңыз.', slPick: 'PDF тандоо', slClose: 'Көрсөтүүнү бүтүрүү', slLaser: 'Слайддын үстүнөн манжаңызды жүргүзүңүз, бул лазер көрсөткүч.', slNextUp: 'Кийинки', slPrev: 'Артка', slBlack: 'Кара экран', slNext: 'Кийинки', slOf: (a, b) => a + ' / ' + b, slUp: 'Жүктөлүүдө…', slFail: 'Файл жүктөлгөн жок.', slEnd: 'Бул акыркы слайд', ptTitle: 'Көрсөткүч', ptLead: 'Баскычты басып туруп, телефонду кыйшайтыңыз.', ptHold: 'Басып туруңуз', ptClick: 'Басуу', tabRemote: 'Пульт', tabPad: 'Тачпад', tabText: 'Текст', tabSlides: 'Слайд', tabPointer: 'Көрсөткүч', pinTitle: 'Экрандагы код', pinLead: 'QR-коддун жанындагы 6 санды жазыңыз.', pinGo: 'Туташуу', pinBad: 'Код туура эмес. Экрандагы сандарды текшериңиз.', pin6: '6 сан керек.', a11y_off: 'Жебелер жана чычкан иштеши үчүн экрандан атайын мүмкүнчүлүктөрдөн ScanRemote күйгүзүңүз.', a11y_stuck: 'ScanRemote күйүк, бирок иштебей жатат. Аны атайын мүмкүнчүлүктөрдөн өчүрүп, кайра күйгүзүңүз же түзмөктү кайра жүктөңүз.', no_field: 'Экранда жазуу талаасы ачык эмес. Аны ачып, кайра жөнөтүңүз.', unsupported: 'Бул түзмөк мындай буйрукту колдобойт.', kbTitle: 'Клавиатурадан', kb: [['← ↑ ↓ →', 'жебелер'], ['Enter', 'OK'], ['Esc', 'артка'], ['H', 'башкы бет'], ['Space', 'тыныгуу'], ['+ −', 'үн'], ['M', 'үнсүз'], ['PgUp PgDn', 'слайддар']] },
        en: { busy: 'The app on the screen is loading and does not answer. Try again in a few seconds.', upNew: 'A new version is ready for the screen: ', upGo: 'Update', upLater: 'Later', upLoad: 'Downloading the update to the screen: ', upInstall: 'Installing the update. If the screen asks, confirm there.', lostHint: 'The screen is not answering. If it was restarted, give it a minute. If that does not help, scan the code on the screen again: its address may have changed.', setup: 'Open settings on the screen', byFinger: 'Finger', byGyro: 'Tilt phone', gyWait: 'The tilt page is open in a new tab.', ptOpen: 'Open tilt pointer', connected: 'Connected', connecting: 'Connecting…', lost: 'No connection. Trying again…', pair: 'Code from the screen needed', power: 'Power off: hold', powerHint: 'Hold the button to power off', up: 'Up', down: 'Down', left: 'Left', right: 'Right', back: 'Back', home: 'Home', volume: 'Volume', quieter: 'Quieter', louder: 'Louder', mute: 'Mute', play: 'Pause', mouse: 'Mouse', swipes: 'Swipes', hintMouse: 'Slide to move the cursor.\nTap to click.\nTwo fingers scroll.', hintSwipe: 'Swipe to move one step.\nTap for OK.', textTitle: 'Type on the screen', textLead: 'Open a text field on the screen first. To dictate, tap the microphone on your phone keyboard.', textPh: 'What to type?', textSend: 'Send to the field', textYt: 'Search YouTube', slTitle: 'Show a presentation', slLead: 'Pick a PDF and it opens on the screen. Save PowerPoint files as PDF first.', slPick: 'Choose PDF', slClose: 'End presentation', slLaser: 'Slide your finger over the slide for a laser pointer.', slNextUp: 'Next up', slPrev: 'Previous', slBlack: 'Black screen', slNext: 'Next', slOf: (a, b) => a + ' of ' + b, slUp: 'Uploading…', slFail: 'The file could not be uploaded.', slEnd: 'This is the last slide', ptTitle: 'Pointer', ptLead: 'Hold the button and tilt your phone.', ptHold: 'Hold', ptClick: 'Click', tabRemote: 'Remote', tabPad: 'Touchpad', tabText: 'Text', tabSlides: 'Slides', tabPointer: 'Pointer', pinTitle: 'Code from the screen', pinLead: 'Enter the 6 digits shown next to the QR code.', pinGo: 'Connect', pinBad: 'That code did not work. Check the digits on the screen.', pin6: '6 digits needed.', a11y_off: 'To use the arrows and mouse, turn on ScanRemote in Accessibility on the screen.', a11y_stuck: 'ScanRemote is on but not running. In Accessibility, switch it off and on again, or restart the device.', no_field: 'No text field is open on the screen. Open one and send again.', unsupported: 'This device does not support that command.', kbTitle: 'From your keyboard', kb: [['← ↑ ↓ →', 'arrows'], ['Enter', 'OK'], ['Esc', 'back'], ['H', 'home'], ['Space', 'pause'], ['+ −', 'volume'], ['M', 'mute'], ['PgUp PgDn', 'slides']] }
    };
    const lang = (navigator.languages || [navigator.language]).map(l => l.slice(0, 2)).find(l => T[l]) || 'en';
    const t = T[lang];
    document.documentElement.lang = lang;
    document.querySelectorAll('[data-i18n]').forEach(e => { e.textContent = t[e.dataset.i18n]; });
    document.querySelectorAll('[data-i18n-label]').forEach(e => { e.setAttribute('aria-label', t[e.dataset.i18nLabel]); e.title = t[e.dataset.i18nLabel]; });
    document.querySelectorAll('[data-i18n-ph]').forEach(e => { e.placeholder = t[e.dataset.i18nPh]; });
    t.kb.forEach(([k, v]) => { const a = document.createElement('dt'), b = document.createElement('dd'); a.textContent = k; b.textContent = v; $('kbList').append(a, b); });

    // ---- connection
    const store = { get() { try { return localStorage.getItem('scanremote_token'); } catch (e) { return null; } }, set(v) { try { v ? localStorage.setItem('scanremote_token', v) : localStorage.removeItem('scanremote_token'); } catch (e) { /* private mode */ } } };
    let ws = null, authed = false, token = store.get(), retry = 0, retryTimer = null, noticeTimer = null;
    let oneTimeKey = (location.hash.match(/p=([^&]+)/) || [])[1] || null;

    const myName = (navigator.userAgent.match(/iPhone|iPad|Android|Windows|Macintosh|Linux/) || ['Browser'])[0].replace('Macintosh', 'Mac');
    function status(kind) { $('statusText').textContent = t[kind]; $('statusBadge').classList.toggle('connected', kind === 'connected'); }
    function notice(text, sticky, buttons) {
        clearTimeout(noticeTimer);
        $('notice').textContent = text || '';
        $('notice').classList.toggle('hidden', !text);
        const needsControl = !!text && (text === t.a11y_off || text === t.a11y_stuck);
        document.body.classList.toggle('warned', needsControl);
        if (needsControl) {
            const b = document.createElement('button'); b.textContent = t.setup; b.className = 'wide main';
            b.addEventListener('click', () => send({ t: 'setup' })); $('notice').append(b);
        }
        if (buttons) {
            const row = document.createElement('div'); row.className = 'choice';
            buttons.forEach(([label, run, main]) => { const b = document.createElement('button'); b.textContent = label; b.className = 'wide' + (main ? ' main' : ''); b.addEventListener('click', run); row.append(b); });
            $('notice').append(row);
        }
        if (text && !sticky) noticeTimer = setTimeout(() => notice(''), 5000);
    }
    function send(data) { if (ws && ws.readyState === 1) ws.send(JSON.stringify(data)); }
    // A screen that loses power never says goodbye: the browser may show the line as open for minutes.
    // So the page asks "are you there?" and gives up quickly on both a silent line and a slow connection.
    let askedAt = 0, lostAt = 0, laterFor = '';
    function drop() {
        const old = ws; ws = null; authed = false; askedAt = 0;
        if (old) { old.onopen = old.onclose = old.onerror = old.onmessage = null; old.close(); }
        status('lost');
        if (!lostAt) lostAt = Date.now(); else if (Date.now() - lostAt > 12000) notice(t.lostHint, true);
        clearTimeout(retryTimer); retryTimer = setTimeout(connect, Math.min(400 * Math.pow(1.7, retry++), 4000));
    }
    setInterval(() => {
        if (!ws) return;
        if (askedAt && Date.now() - askedAt > 7000) return drop();
        if (ws.readyState === 1 && !askedAt) { askedAt = Date.now(); send({ t: 'ping' }); }
    }, 2500);
    function connect() {
        clearTimeout(retryTimer);
        if (ws && ws.readyState < 2) return;
        if (!authed && !lostAt) status('connecting');
        const s = ws = new WebSocket((location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/ws');
        askedAt = Date.now();
        s.onopen = () => { askedAt = 0; if (token || oneTimeKey) send({ t: 'auth', token: token, key: oneTimeKey, name: myName }); else { lostAt = 0; askPin(); } };
        s.onclose = () => { if (s === ws) drop(); };
        s.onmessage = e => { askedAt = 0; let m; try { m = JSON.parse(e.data); } catch (x) { return; } receive(m); };
    }
    // A phone waking up or finding Wi-Fi again should not wait for the retry timer.
    const wake = () => { if (!document.hidden && (!ws || ws.readyState > 1)) { retry = 0; connect(); } };
    document.addEventListener('visibilitychange', () => {
        wake();
        if (tab === 'touchpad' && mouseMode) send({ t: 'mouse', on: !document.hidden });
    });
    window.addEventListener('pagehide', () => { if (tab === 'touchpad') send({ t: 'mouse', on: false }); });
    window.addEventListener('online', wake);

    function receive(m) {
        if (m.t === 'auth') {
            if (m.ok) {
                retry = lostAt = 0;
                authed = true; token = m.token || token; store.set(token); oneTimeKey = null;
                if (location.hash) history.replaceState(null, '', location.pathname);
                status('connected'); $('pinOverlay').classList.add('hidden');
                if (m.device) $('deviceName').textContent = m.device;
                notice('');
                if (tab === 'touchpad') send({ t: 'mouse', on: mouseMode });
                if (total) showSlide(page, total);
            } else { const typed = !!$('pinInput').value; authed = false; token = null; oneTimeKey = null; store.set(null); askPin(typed && t.pinBad); }
        } else if (m.t === 'state') {
            if (m.pdfLoaded) { page = m.currentPage; total = m.pageCount; if (authed) showSlide(page, total); }
        } else if (m.t === 'slide') {
            if (wantNext && m.count && m.page === m.count - 1 && page === m.page) notice(t.slEnd);
            wantNext = false; if (m.count) showSlide(m.page, m.count); else endSlides();
        } else if (m.t === 'control') {
            if (m.state !== 'on') notice(t['a11y_' + m.state], true);
            else { if (document.body.classList.contains('warned')) notice(''); if (tab === 'touchpad') send({ t: 'mouse', on: mouseMode }); }
        } else if (m.t === 'update') {
            if (m.step === 'available') {
                if (document.body.classList.contains('warned') || laterFor === m.to) return;
                notice(t.upNew + m.from + ' → ' + m.to, true, [[t.upGo, () => send({ t: 'update' }), true], [t.upLater, () => { laterFor = m.to; notice(''); }]]);
            } else if (m.step === 'downloading') notice(t.upLoad + m.percent + '%', true);
            else if (m.step === 'installing') notice(t.upInstall, true);
            else if (m.step !== 'none') notice(t.unsupported);
        } else if (m.t === 'fail') {
            notice(t[m.reason] || t.unsupported, m.reason.startsWith('a11y_'));
        } else if (m.t === 'ack' && !m.ok && m.err === 'unauthorized') { askPin(); }
    }
    function askPin(error) {
        status('pair'); $('pinOverlay').classList.remove('hidden');
        $('pinError').textContent = error || ''; $('pinError').classList.toggle('hidden', !error);
    }
    $('pinForm').addEventListener('submit', e => {
        e.preventDefault(); const pin = $('pinInput').value.replace(/\D/g, '');
        if (pin.length === 6) send({ t: 'auth', pin: pin, name: myName }); else askPin(t.pin6);
    });

    // ---- tabs
    let tab = 'remote', mouseMode = true;
    const tabs = [...document.querySelectorAll('nav button')];
    if (window.isSecureContext && 'DeviceOrientationEvent' in window) tabs[4].classList.remove('hidden');
    function openTab(name) {
        if (tab === 'touchpad' && name !== 'touchpad') send({ t: 'mouse', on: false });
        tab = name;
        tabs.forEach(b => b.classList.toggle('active', b.dataset.tab === name));
        document.querySelectorAll('.view').forEach(v => v.classList.toggle('active', v.id.toLowerCase() === 'view' + name));
        if (name === 'touchpad') send({ t: 'mouse', on: mouseMode });
    }
    tabs.forEach(b => b.addEventListener('click', () => openTab(b.dataset.tab)));

    // ---- buttons: react on touch, repeat while held
    const key = k => send({ t: 'key', k: k, a: 'click' });
    document.querySelectorAll('[data-key]').forEach(b => {
        let delay, timer; const dir = b.dataset.dir, repeat = dir || 'repeat' in b.dataset;
        const up = () => { clearTimeout(delay); clearInterval(timer); b.classList.remove('down'); if (dir) delete $('dpad').dataset.press; };
        b.addEventListener('pointerdown', e => {
            if (e.button) return;
            b.setPointerCapture(e.pointerId); b.classList.add('down'); if (dir) $('dpad').dataset.press = dir;
            key(b.dataset.key); if (navigator.vibrate) navigator.vibrate(8);
            if (repeat) delay = setTimeout(() => { timer = setInterval(() => key(b.dataset.key), 130); }, 420);
        });
        ['pointerup', 'pointercancel', 'lostpointercapture'].forEach(n => b.addEventListener(n, up));
        b.addEventListener('click', e => { if (e.detail === 0) key(b.dataset.key); });
        b.addEventListener('contextmenu', e => e.preventDefault());
    });
    const power = $('btnPower'); let powerTimer;
    power.addEventListener('pointerdown', () => { power.classList.add('arming'); powerTimer = setTimeout(() => { powerTimer = null; power.classList.remove('arming'); key('POWER'); }, 750); });
    ['pointerup', 'pointerleave', 'pointercancel'].forEach(n => power.addEventListener(n, () => { if (powerTimer) { clearTimeout(powerTimer); powerTimer = null; power.classList.remove('arming'); if (n === 'pointerup') notice(t.powerHint); } }));
    power.addEventListener('contextmenu', e => e.preventDefault());
    $('btnLaunchYoutube').addEventListener('click', () => send({ t: 'app', name: 'youtube', query: '' }));

    // ---- touchpad
    const pad = $('touchpadSurface'), glow = $('padGlow'), fingers = new Map();
    let ax = 0, ay = 0, frame = 0, start = null, dragTimer, drag = false, moved = false, scrolled = 0, two = false, stepX = 0, stepY = 0;
    function setPad(mouse) {
        mouseMode = mouse; $('padMouse').classList.toggle('on', mouse); $('padSwipe').classList.toggle('on', !mouse);
        $('padHint').textContent = mouse ? t.hintMouse : t.hintSwipe; send({ t: 'mouse', on: mouse });
    }
    $('padMouse').addEventListener('click', () => setPad(true));
    $('padSwipe').addEventListener('click', () => setPad(false));
    $('padHint').textContent = t.hintMouse;
    function flush() { frame = 0; if (Math.abs(ax) + Math.abs(ay) > 0.2) send({ t: 'move', dx: +ax.toFixed(1), dy: +ay.toFixed(1) }); ax = ay = 0; }
    pad.addEventListener('pointerdown', e => {
        pad.setPointerCapture(e.pointerId); fingers.set(e.pointerId, { x: e.clientX, y: e.clientY });
        if (fingers.size === 1) {
            start = { x: e.clientX, y: e.clientY, at: e.timeStamp }; moved = drag = two = false; stepX = stepY = 0; pad.classList.add('touch'); light(e);
            if (mouseMode) dragTimer = setTimeout(() => { if (!moved && !two) { drag = true; pad.classList.add('drag'); if (navigator.vibrate) navigator.vibrate(15); } }, 380);
        } else { two = true; scrolled = 0; clearTimeout(dragTimer); }
    });
    function light(e) { const r = pad.getBoundingClientRect(); glow.style.transform = 'translate(' + (e.clientX - r.left) + 'px,' + (e.clientY - r.top) + 'px)'; }
    pad.addEventListener('pointermove', e => {
        const f = fingers.get(e.pointerId); if (!f) return;
        const dx = e.clientX - f.x, dy = e.clientY - f.y; f.x = e.clientX; f.y = e.clientY; light(e);
        if (Math.hypot(f.x - start.x, f.y - start.y) > 8) moved = true;
        if (two) { scrolled += dy / 2; if (Math.abs(scrolled) > 34) { send({ t: 'scroll', dir: scrolled > 0 ? -1 : 1 }); scrolled = 0; } return; }
        if (!mouseMode) {
            stepX += dx; stepY += dy;
            if (Math.abs(stepX) > 46 || Math.abs(stepY) > 46) { key(Math.abs(stepX) > Math.abs(stepY) ? (stepX > 0 ? 'DPAD_RIGHT' : 'DPAD_LEFT') : (stepY > 0 ? 'DPAD_DOWN' : 'DPAD_UP')); stepX = stepY = 0; }
            return;
        }
        if (drag || !moved) return;
        clearTimeout(dragTimer);
        const speed = Math.hypot(dx, dy), gain = 1.2 + Math.min(speed / 9, 2.4); // slow = precise, fast = far
        ax += dx * gain; ay += dy * gain; if (!frame) frame = requestAnimationFrame(flush);
    });
    function lift(e) {
        if (!fingers.delete(e.pointerId) || fingers.size) return;
        clearTimeout(dragTimer); pad.classList.remove('touch', 'drag');
        if (two || e.type === 'pointercancel') return;
        if (drag) { if (moved) send({ t: 'swipe', dx: (e.clientX - start.x) * 2.5, dy: (e.clientY - start.y) * 2.5, ms: 400 }); else send({ t: 'tap' }); }
        else if (!moved && e.timeStamp - start.at < 380) mouseMode ? send({ t: 'tap' }) : key('DPAD_CENTER');
    }
    pad.addEventListener('pointerup', lift); pad.addEventListener('pointercancel', lift);
    pad.addEventListener('wheel', e => { e.preventDefault(); scrolled += e.deltaY; if (Math.abs(scrolled) > 60) { send({ t: 'scroll', dir: scrolled > 0 ? 1 : -1 }); scrolled = 0; } }, { passive: false });
    pad.addEventListener('contextmenu', e => e.preventDefault());

    // ---- text
    const text = $('textInput');
    $('btnSendText').addEventListener('click', () => { if (text.value.trim()) send({ t: 'text', v: text.value.trim() }); });
    $('btnSearchYoutube').addEventListener('click', () => send({ t: 'app', name: 'youtube', query: text.value.trim() }));

    // ---- slides
    let page = 0, total = 0, black = false, began = 0, imageRun = 0, wantNext = false;
    const shots = new Map();
    async function shot(n) {
        if (n >= total) return '';
        if (shots.has(n)) return shots.get(n);
        const r = await fetch('/slide/' + n, { headers: { Authorization: 'Bearer ' + token } });
        if (!r.ok) return '';
        const u = URL.createObjectURL(await r.blob()); shots.set(n, u); return u;
    }
    function clearShots() { shots.forEach(u => URL.revokeObjectURL(u)); shots.clear(); }
    async function picture(img, n, run) {
        if (!shots.has(n)) img.removeAttribute('src');
        try { const u = await shot(n); if (u && run === imageRun) img.src = u; } catch (e) { /* the slide still changes on the screen */ }
    }
    async function showSlide(p, n) {
        page = p; total = n; if (!began) began = Date.now();
        $('noSlides').classList.add('hidden'); $('deck').classList.remove('hidden');
        $('slideCounterText').textContent = t.slOf(p + 1, n);
        const run = ++imageRun; await picture($('slideNow'), p, run); if (run === imageRun) picture($('slideNext'), p + 1, run);
    }
    function endSlides() { total = 0; began = 0; black = false; imageRun++; clearShots(); $('deck').classList.add('hidden'); $('noSlides').classList.remove('hidden'); $('uploadState').textContent = ''; }
    setInterval(() => { if (began) { const s = Math.floor((Date.now() - began) / 1000); $('slideTimer').textContent = String(Math.floor(s / 60)).padStart(2, '0') + ':' + String(s % 60).padStart(2, '0'); } }, 500);
    const go = d => { wantNext = d === 'next'; send({ t: 'slide', go: d }); };
    $('btnSlideNext').addEventListener('click', () => go('next'));
    $('btnSlidePrev').addEventListener('click', () => go('prev'));
    $('btnSlideClose').addEventListener('click', () => { send({ t: 'slide', go: 'close' }); endSlides(); });
    const toggleBlack = () => { black = !black; $('btnSlideBlack').classList.toggle('down', black); send({ t: 'black', enabled: black }); };
    $('btnSlideBlack').addEventListener('click', toggleBlack);
    $('pdfFileInput').addEventListener('change', e => {
        const file = e.target.files[0]; e.target.value = ''; if (!file) return;
        endSlides(); $('uploadState').textContent = t.slUp;
        // XHR, because fetch cannot report how much is already sent.
        const x = new XMLHttpRequest(), fail = () => { endSlides(); $('uploadState').textContent = t.slFail; };
        x.open('POST', '/upload_pdf'); x.setRequestHeader('Authorization', 'Bearer ' + token);
        x.setRequestHeader('Content-Type', 'application/pdf'); x.setRequestHeader('X-File-Name', encodeURIComponent(file.name));
        x.upload.onprogress = p => { if (p.lengthComputable) $('uploadState').textContent = t.slUp + ' ' + Math.round(p.loaded / p.total * 100) + '%'; };
        x.onload = () => { try { const d = JSON.parse(x.responseText); if (x.status === 200 && d.ok) showSlide(0, d.pages); else fail(); } catch (y) { fail(); } };
        x.onerror = fail; x.send(file);
    });
    const stage = $('laserSurface'), dot = $('laserDot'); let laser = false, laserAt = 0;
    function aim(e) {
        const r = stage.getBoundingClientRect(), x = Math.min(1, Math.max(0, (e.clientX - r.left) / r.width)), y = Math.min(1, Math.max(0, (e.clientY - r.top) / r.height));
        dot.style.cssText = 'display:block;left:' + x * 100 + '%;top:' + y * 100 + '%';
        if (e.timeStamp - laserAt > 15) { laserAt = e.timeStamp; send({ t: 'laser', x: x, y: y, active: true }); }
    }
    stage.addEventListener('pointerdown', e => { laser = true; stage.setPointerCapture(e.pointerId); aim(e); });
    stage.addEventListener('pointermove', e => { if (laser) aim(e); });
    ['pointerup', 'pointercancel'].forEach(n => stage.addEventListener(n, () => { laser = false; dot.style.display = 'none'; send({ t: 'laser', x: 0.5, y: 0.5, active: false }); }));

    // ---- pointer (secure page only)
    const hold = $('btnGyroHold'); let base = null, holding = false;
    function tilt(e) {
        if (!holding || e.alpha === null) return; const n = { a: e.alpha, b: e.beta };
        if (base) { let da = base.a - n.a; if (da > 180) da -= 360; if (da < -180) da += 360; const db = base.b - n.b; if (Math.abs(da) + Math.abs(db) > 0.06) send({ t: 'move', dx: da * 28, dy: db * 28 }); }
        base = n;
    }
    hold.addEventListener('pointerdown', async e => {
        if (!window.isSecureContext) return;
        hold.setPointerCapture(e.pointerId); holding = true; base = null; hold.classList.add('down');
        const D = window.DeviceOrientationEvent; if (D && D.requestPermission && await D.requestPermission().catch(() => 'denied') !== 'granted') { notice(t.unsupported); return; }
        window.addEventListener('deviceorientation', tilt);
    });
    ['pointerup', 'pointercancel'].forEach(n => hold.addEventListener(n, () => { holding = false; hold.classList.remove('down'); window.removeEventListener('deviceorientation', tilt); }));
    $('btnPointerClick').addEventListener('click', () => send({ t: 'tap' }));

    // ---- tilt on an ordinary http page: browsers allow the gyroscope only over HTTPS, so a small
    // HTTPS page reads it in its own tab and passes the angles to this one. Commands still go straight to the screen.
    const SITE = 'https://scanremote-app.pages.dev';
    let tiltWin = null, tiltMode = 'laser', lx = 0.5, ly = 0.5;
    function openTilt(mode) {
        tiltMode = mode;
        tiltWin = window.open(SITE + '/#from=' + location.origin + '&mode=' + mode + '&lang=' + lang, 'scanremote-tilt');
        if (mode === 'mouse') send({ t: 'mouse', on: true });
        notice(t.gyWait);
    }
    window.addEventListener('message', e => {
        if (e.origin !== SITE || e.source !== tiltWin || !e.data) return;
        const d = e.data;
        if (d.ping) e.source.postMessage({ pong: true, live: authed }, SITE);
        if (d.go === 'next' || d.go === 'prev') go(d.go);
        if (d.click) send({ t: 'tap' });
        if (d.aim === 'start') { lx = ly = 0.5; if (tiltMode === 'laser') send({ t: 'laser', x: lx, y: ly, active: true }); }
        if (d.aim === 'end' && tiltMode === 'laser') send({ t: 'laser', x: lx, y: ly, active: false });
        if (Number.isFinite(d.dx) && Number.isFinite(d.dy)) {
            if (tiltMode === 'mouse') send({ t: 'move', dx: d.dx * 28, dy: d.dy * 28 });
            else { lx = Math.min(1, Math.max(0, lx + d.dx / 34)); ly = Math.min(1, Math.max(0, ly + d.dy / 22)); send({ t: 'laser', x: lx, y: ly, active: true }); }
        }
    });
    $('aimGyro').addEventListener('click', () => openTilt('laser'));
    if (!window.isSecureContext && 'ontouchstart' in window) {
        // Offer tilt only when the HTTPS page really answers.
        const probe = new Image();
        probe.onload = () => { $('aimSwitch').classList.remove('hidden'); $('aimLead').classList.add('hidden'); tabs[4].classList.remove('hidden'); hold.textContent = t.ptOpen; hold.addEventListener('click', () => openTilt('mouse')); };
        probe.src = SITE + '/icon.svg?' + Date.now();
    }

    // ---- laptop keyboard
    const map = { ArrowUp: 'DPAD_UP', ArrowDown: 'DPAD_DOWN', ArrowLeft: 'DPAD_LEFT', ArrowRight: 'DPAD_RIGHT', Enter: 'DPAD_CENTER', Escape: 'BACK', Backspace: 'BACK', ' ': 'PLAY_PAUSE', KeyH: 'HOME', KeyM: 'VOLUME_MUTE', '+': 'VOLUME_UP', '=': 'VOLUME_UP', '-': 'VOLUME_DOWN' };
    document.addEventListener('keydown', e => {
        if (/INPUT|TEXTAREA/.test(e.target.tagName) || e.ctrlKey || e.metaKey || e.altKey || !authed) return;
        if (e.key === 'PageDown') { e.preventDefault(); go('next'); return; }
        if (e.key === 'PageUp') { e.preventDefault(); go('prev'); return; }
        const k = map[e.key] || map[e.code]; if (!k) return;
        e.preventDefault(); if (document.activeElement) document.activeElement.blur(); key(k);
    });

    connect();
})();
