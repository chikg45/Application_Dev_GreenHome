'use strict';

const $ = id => document.getElementById(id);
const prefix = 'greenhome_pos_' + location.pathname;
const token = () => Array.from(crypto.getRandomValues(new Uint8Array(16)), b => b.toString(16).padStart(2, '0')).join('');
const get = k => localStorage.getItem(prefix + k);
const save = (k, v) => localStorage.setItem(prefix + k, v);
const remove = k => localStorage.removeItem(prefix + k);

let device = null;
let connected = false;
let busy = false;
let unknown = null;
let productCatalog = [];
let nativeDetector = null;
let autoPairTried = false;
let liveStream = null;
let liveTimer = null;
let liveActive = false;
const liveGate = scanGate();
const liveCanvas = document.createElement('canvas');
const liveCtx = liveCanvas.getContext('2d', { willReadFrequently: true });
const supportsLiveCamera = !!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia);

function say(text, tone = '') {
    const el = $('status');
    el.textContent = text;
    el.className = tone;
}

function setBadge(text, tone = '') {
    const el = $('badge');
    el.textContent = text;
    el.className = 'badge' + (tone ? ' ' + tone : '');
}

function addHistory(text) {
    const ul = $('history');
    const li = document.createElement('li');
    const now = new Date();
    const time = now.toTimeString().slice(0, 8);
    li.textContent = time + ' · ' + text;
    ul.prepend(li);
    while (ul.children.length > 8) {
        ul.removeChild(ul.lastChild);
    }
    $('historyWrap').hidden = ul.children.length === 0;
}

function controls() {
    $('pair').hidden = connected;
    $('scanner').hidden = !connected || busy || unknown !== null || !!get('pending');
    $('liveBtn').hidden = !supportsLiveCamera;
    $('liveWrap').hidden = !liveActive;
    $('liveBtn').textContent = liveActive ? 'Tắt Camera trực tiếp' : 'Bật Camera quét trực tiếp (Live)';
    $('photo').className = supportsLiveCamera ? 'secondary' : 'primary';
    $('mapping').hidden = !connected || busy || unknown === null || !!get('pending');
    $('retry').hidden = !connected || busy || !get('pending');
    $('finish').hidden = !connected || busy;
}

function stopLiveCamera() {
    liveActive = false;
    if (liveTimer) {
        clearTimeout(liveTimer);
        liveTimer = null;
    }
    if (liveStream) {
        liveStream.getTracks().forEach(t => t.stop());
        liveStream = null;
    }
    $('liveVideo').srcObject = null;
    controls();
}

async function scanLiveFrame() {
    if (!liveActive) return;
    try {
        const video = $('liveVideo');
        if (!busy && unknown === null && connected && video.readyState >= 2) {
            let code = null;
            if (nativeDetector) {
                try {
                    const hits = await nativeDetector.detect(video);
                    if (hits && hits.length > 0 && hits[0].rawValue) {
                        code = hits[0].rawValue.trim();
                    }
                } catch {
                    // Fallback sang decoder.js bên dưới
                }
            }
            if (!code) {
                const w = video.videoWidth;
                const h = video.videoHeight;
                if (w > 0 && h > 0) {
                    liveCanvas.width = w;
                    liveCanvas.height = 5;
                    const offsets = [0, -0.035, 0.035, -0.08, 0.08];
                    for (let j = 0; j < offsets.length; j++) {
                        liveCtx.drawImage(video, 0, Math.floor(h * (0.5 + offsets[j])), w, 1, 0, j, w, 1);
                    }
                    const px = liveCtx.getImageData(0, 0, w, 5).data;
                    const row = new Uint8Array(w);
                    for (let j = 0; j < 5 && !code; j++) {
                        let base = 4 * w * j;
                        for (let x = 0; x < w; x++, base += 4) {
                            row[x] = (px[base] + 2 * px[base + 1] + px[base + 2]) >> 2;
                        }
                        code = decodeRow(row);
                    }
                }
            }
            const hit = liveGate(code, performance.now());
            if (hit) {
                await scan(hit);
            }
        }
    } catch {
        // Tiếp tục vòng quét cho tới khi người dùng tắt camera
    }
    if (liveActive) {
        liveTimer = setTimeout(scanLiveFrame, 120);
    }
}

async function toggleLiveCamera() {
    if (liveActive) {
        stopLiveCamera();
        say('Đã tắt Camera trực tiếp.');
        return;
    }
    try {
        liveStream = await navigator.mediaDevices.getUserMedia({
            video: { facingMode: { ideal: 'environment' }, width: { ideal: 1280 }, height: { ideal: 720 } },
            audio: false
        });
        $('liveVideo').srcObject = liveStream;
        await $('liveVideo').play();
        liveActive = true;
        controls();
        say('Camera trực tiếp đang mở. Đưa mã vạch ngang vạch xanh (nhấc ra 1 giây để quét tiếp cùng mã).', 'ok');
        scanLiveFrame();
    } catch (err) {
        stopLiveCamera();
        say('Không mở được camera trực tiếp (' + err.message + '). Bạn vẫn có thể dùng nút Chụp mã vạch hoặc nhập mã bên dưới.', 'warn');
    }
}

function renderProductOptions(keyword = '') {
    const q = keyword.trim().toLowerCase();
    const select = $('products');
    select.replaceChildren(new Option('Chọn sản phẩm…', ''));
    for (const item of productCatalog) {
        const label = item.model
            ? (item.ma + ' · ' + item.ten + ' (' + item.model + ')')
            : (item.ma + ' · ' + item.ten);
        if (!q || label.toLowerCase().includes(q)) {
            select.add(new Option(label, item.ma));
        }
    }
    if (select.options.length === 2) {
        select.selectedIndex = 1;
    }
}

async function initNativeDetector() {
    if (!('BarcodeDetector' in window)) {
        return;
    }
    try {
        const supported = await window.BarcodeDetector.getSupportedFormats();
        const wanted = ['qr_code', 'code_128', 'code_39', 'ean_13', 'ean_8', 'upc_a', 'upc_e', 'itf', 'codabar'];
        const formats = wanted.filter(f => supported.includes(f));
        if (formats.length > 0) {
            nativeDetector = new window.BarcodeDetector({ formats });
            if (formats.includes('qr_code')) {
                $('modeHint').textContent = 'Trình duyệt hỗ trợ nhận diện cả mã QR lẫn mã vạch (Code 128, EAN-13, EAN-8, Code 39). Chụp rõ tem để thêm ngay vào giỏ hàng.';
            }
        }
    } catch {
        nativeDetector = null;
    }
}

async function post(path, params = {}) {
    const abort = new AbortController();
    const timer = setTimeout(() => abort.abort(), 16000);
    try {
        const r = await fetch(path, {
            method: 'POST',
            body: new URLSearchParams({ device, ...params }),
            signal: abort.signal
        });
        const text = await r.text();
        if (!r.ok) {
            const e = new Error(text || 'Phiên quét đã đóng.');
            e.status = r.status;
            throw e;
        }
        return text;
    } finally {
        clearTimeout(timer);
    }
}

async function send(op) {
    busy = true;
    save('pending', JSON.stringify(op));
    controls();
    try {
        const text = await post(op.action, op);
        if (text.startsWith('UNKNOWN\n')) {
            unknown = op.code;
            const lines = text.slice(8).split('\n').filter(Boolean);
            productCatalog = lines.map(line => {
                const parts = line.split('\t').map(decodeURIComponent);
                return { ma: parts[0] || '', ten: parts[1] || '', model: parts[2] || '' };
            });
            $('filterProduct').value = '';
            renderProductOptions('');
            say('Tem "' + op.code + '" chưa khớp mã SP / Model. Chọn sản phẩm bên dưới để gắn tạm trong phiên này.', 'warn');
            save('mapping', JSON.stringify(op));
        } else {
            unknown = null;
            remove('mapping');
            const isWarn = text.startsWith('Chưa thêm vào giỏ');
            say(text, isWarn ? 'warn' : 'ok');
            if (!isWarn) {
                addHistory(text);
                if (navigator.vibrate) navigator.vibrate(45);
            }
        }
        remove('pending');
    } catch (e) {
        if (e.status) {
            remove('pending');
            remove('mapping');
            unknown = null;
            if (e.status === 403 || e.status === 409) {
                connected = false;
                setBadge('Ngắt kết nối', 'err');
            }
            say(e.message, 'err');
        } else {
            say('Chưa nhận phản hồi từ máy tính. Kiểm tra Wi-Fi rồi bấm "Gửi lại lượt vừa quét".', 'warn');
        }
    } finally {
        busy = false;
        controls();
    }
}

function scan(code, id = token()) {
    return send({ action: 'scan', id, code: code.trim(), sku: '' });
}

async function pair() {
    if (busy) return;
    try {
        $('pair').disabled = true;
        say('Đang kết nối tới quầy bán hàng…');
        await post('pair');
        connected = true;
        save('paired', '1');
        setBadge('Đã kết nối', 'ok');
        say('Đã kết nối thành công! Bấm "Chụp mã vạch / mã QR" để thêm sản phẩm vào giỏ.', 'ok');
        controls();

        const fragment = new URLSearchParams(location.hash.slice(1));
        if (fragment.has('code')) {
            const id = fragment.get('id');
            const code = fragment.get('code');
            if (id && id === get('nativeId') && code) {
                save('pending', JSON.stringify({ action: 'scan', id, code, sku: '' }));
            }
            remove('nativeId');
            history.replaceState(null, '', location.pathname);
        }

        // Gửi lại đúng lượt quét còn dang dở cùng ID để chống cộng trùng
        const pending = get('pending') || get('mapping');
        if (pending) {
            await send(JSON.parse(pending));
        }
    } catch (e) {
        setBadge('Chưa kết nối', 'err');
        say(e.status ? e.message : 'Chưa kết nối được. Kiểm tra điện thoại và máy tính đang dùng cùng mạng Wi-Fi / LAN.', 'err');
    } finally {
        $('pair').disabled = false;
        controls();
    }
}

// Ưu tiên BarcodeDetector gốc (hỗ trợ cả QR + 1D barcode), sau đó fallback sang decoder.js thuần JS.
async function fromPhoto(file) {
    if (nativeDetector && 'createImageBitmap' in window) {
        let bitmap = null;
        try {
            bitmap = await createImageBitmap(file);
            const hits = await nativeDetector.detect(bitmap);
            for (const hit of hits) {
                if (hit && hit.rawValue && hit.rawValue.trim()) {
                    return hit.rawValue.trim();
                }
            }
        } catch {
            // Tiếp tục giải mã bằng bộ đọc 1D thuần JS bên dưới
        } finally {
            if (bitmap && typeof bitmap.close === 'function') {
                bitmap.close();
            }
        }
    }

    const url = URL.createObjectURL(file);
    try {
        const im = new Image();
        im.src = url;
        await im.decode();
        const scale = Math.min(1, 2200 / Math.max(im.naturalWidth, im.naturalHeight));
        const w = Math.max(1, Math.round(im.naturalWidth * scale));
        const h = Math.max(1, Math.round(im.naturalHeight * scale));
        const c = document.createElement('canvas');
        c.width = w;
        c.height = h;
        const ctx = c.getContext('2d', { willReadFrequently: true });
        ctx.drawImage(im, 0, 0, w, h);
        const pixels = ctx.getImageData(0, 0, w, h).data;

        for (const vertical of [false, true]) {
            const len = vertical ? h : w;
            const across = vertical ? w : h;
            const step = vertical ? w : 1;
            const row = new Uint8Array(len);
            for (let j = 0; j < 39; j++) {
                const f = 0.5 + (j % 2 === 0 ? 1 : -1) * Math.ceil(j / 2) * 0.024;
                const k = Math.max(0, Math.min(across - 1, Math.floor(across * f)));
                let offset = 4 * (vertical ? k : k * w);
                for (let i = 0; i < len; i++, offset += 4 * step) {
                    row[i] = (pixels[offset] + 2 * pixels[offset + 1] + pixels[offset + 2]) >> 2;
                }
                const code = decodeRow(row);
                if (code) return code;
            }
        }
        return null;
    } finally {
        URL.revokeObjectURL(url);
    }
}

$('pair').onclick = pair;
$('liveBtn').onclick = toggleLiveCamera;
$('photo').onclick = () => $('image').click();

$('image').onchange = async () => {
    const file = $('image').files[0];
    $('image').value = '';
    if (!file || busy) return;
    busy = true;
    controls();
    say('Đang đọc mã từ ảnh chụp…');
    try {
        const code = await fromPhoto(file);
        if (code) {
            await scan(code);
        } else {
            say('Chưa đọc được mã trong ảnh. Hãy chụp gần hơn, đủ sáng, giữ rõ hai đầu tem hoặc nhập/dán mã vào ô bên dưới.', 'warn');
        }
    } catch {
        say('Không xử lý được ảnh vừa chụp. Hãy thử chụp lại.', 'err');
    } finally {
        busy = false;
        controls();
    }
};

$('manualForm').onsubmit = async e => {
    e.preventDefault();
    const val = $('manualCode').value.trim();
    if (!val || busy) return;
    $('manualCode').value = '';
    await scan(val);
};

$('filterProduct').oninput = () => renderProductOptions($('filterProduct').value);

$('native').hidden = !/android/i.test(navigator.userAgent);
$('native').href = 'binaryeye://scan';
$('native').onclick = e => {
    e.preventDefault();
    const id = token();
    save('nativeId', id);
    const ret = location.origin + location.pathname + '#id=' + id + '&code={RESULT}';
    say('Đang mở ứng dụng Binary Eye… Nếu máy chưa cài, hãy dùng nút "Chụp mã vạch / mã QR".');
    location.href = 'binaryeye://scan?ret=' + encodeURIComponent(ret);
};

$('bind').onclick = () => {
    if (unknown && $('products').value) {
        send({ action: 'bind', id: token(), code: unknown, sku: $('products').value });
    }
};

$('skip').onclick = () => {
    unknown = null;
    remove('mapping');
    say('Đã bỏ qua tem vừa quét.');
    controls();
};

$('retry').onclick = () => {
    const op = get('pending');
    if (op) send(JSON.parse(op));
};

$('finish').onclick = async () => {
    stopLiveCamera();
    busy = true;
    controls();
    try {
        await post('finish');
        connected = false;
        ['pending', 'mapping', 'paired', 'nativeId', 'device'].forEach(remove);
        setBadge('Đã kết thúc');
        say('Đã kết thúc phiên quét. Bạn có thể tiến hành thanh toán trên máy tính.', 'ok');
        $('pair').disabled = true;
    } catch {
        say('Chưa xác nhận kết thúc. Bạn có thể đóng hộp thoại quét trực tiếp trên máy tính.', 'warn');
    } finally {
        busy = false;
        controls();
    }
};

function tryAutoPair() {
    if (autoPairTried || connected) return;
    if (document.visibilityState === 'visible' || get('paired') === '1' || location.hash) {
        autoPairTried = true;
        pair();
    }
}

initNativeDetector();

try {
    device = get('device') || token();
    save('device', device);
    tryAutoPair();
} catch {
    $('pair').disabled = true;
    setBadge('Lỗi trình duyệt', 'err');
    say('Hãy mở liên kết bằng Chrome hoặc Safari (không dùng chế độ chặn lưu trữ cục bộ).', 'err');
}

document.addEventListener('visibilitychange', tryAutoPair);
window.addEventListener('pagehide', stopLiveCamera);
window.addEventListener('hashchange', () => {
    if (location.hash && !busy) pair();
});
