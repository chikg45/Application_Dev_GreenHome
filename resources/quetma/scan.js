'use strict';

const $ = id => document.getElementById(id);
const query = new URLSearchParams(location.search);
const token = () => Array.from(crypto.getRandomValues(new Uint8Array(16)), b => b.toString(16).padStart(2, '0')).join('');
const device = token();

let connected = false;
let finished = false;
let busy = false;
let unknown = null;
let pendingOp = null;
let scanMode = ['auto', 'product', 'serial'].includes(query.get('mode')) ? query.get('mode') : 'auto';
let productCatalog = [];
let cartCatalog = [];
let nativeDetector = null;
let liveStream = null;
let liveTimer = null;
let liveActive = false;
let pingTimer = null;

const liveGate = scanGate();
const liveCanvas = document.createElement('canvas');
const liveCtx = liveCanvas.getContext('2d', { willReadFrequently: true });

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
    li.textContent = new Date().toTimeString().slice(0, 8) + ' · ' + text;
    ul.prepend(li);
    while (ul.children.length > 10) ul.removeChild(ul.lastChild);
    $('historyWrap').hidden = ul.children.length === 0;
}

function updateModeUI() {
    $('modeAuto').className = 'mode-btn' + (scanMode === 'auto' ? ' active' : '');
    $('modeProduct').className = 'mode-btn' + (scanMode === 'product' ? ' active' : '');
    $('modeSerial').className = 'mode-btn' + (scanMode === 'serial' ? ' active' : '');
    if (scanMode === 'serial') {
        $('manualCode').placeholder = 'Nhập / dán Serial hoặc IMEI 15 số…';
        $('modeHint').textContent = 'Chế độ Serial / IMEI: mọi mã quét được sẽ gắn trực tiếp làm Serial/IMEI cho sản phẩm trong giỏ.';
    } else if (scanMode === 'product') {
        $('manualCode').placeholder = 'Nhập / dán Mã SP, Model hoặc mã vạch…';
        $('modeHint').textContent = 'Chế độ Mã SP: chỉ đối chiếu Mã sản phẩm / Model / tem bán lẻ để cộng vào giỏ hàng.';
    } else {
        $('manualCode').placeholder = 'Hoặc nhập / dán Mã SP, Model, Serial / IMEI…';
        $('modeHint').textContent = 'Tự động: đưa mã vạch/QR ngang vạch xanh — Mã SP tự cộng giỏ, Serial/IMEI tự gắn vào SP trong giỏ.';
    }
}

function controls() {
    $('scanner').hidden = !connected || busy || unknown !== null || pendingOp !== null;
    $('liveWrap').hidden = !liveActive;
    $('liveBtn').textContent = liveActive ? 'Tạm tắt Webcam' : 'Bật Webcam laptop';
    $('mapping').hidden = !connected || busy || unknown === null || pendingOp !== null;
    $('serialMapWrap').hidden = cartCatalog.length === 0;
    $('productMapWrap').hidden = productCatalog.length === 0;
    $('retry').hidden = !connected || busy || pendingOp === null;
    $('finish').hidden = !connected || busy;
}

function stopHeartbeat() {
    if (pingTimer) {
        clearInterval(pingTimer);
        pingTimer = null;
    }
}

function startHeartbeat() {
    stopHeartbeat();
    pingTimer = setInterval(async () => {
        if (!connected || finished || busy) return;
        try {
            await post('ping');
        } catch {
            connected = false;
            finished = true;
            stopHeartbeat();
            stopCamera();
            setBadge('Phiên đã đóng', 'err');
            say('Phiên quét đã đóng trên Green Home. Webcam đã tự tắt.', 'warn');
            controls();
        }
    }, 1500);
}

function stopCamera() {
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

async function scanFrame() {
    if (!liveActive) return;
    try {
        const video = $('liveVideo');
        if (!busy && unknown === null && connected && video.readyState >= 2) {
            let code = null;
            if (nativeDetector) {
                try {
                    const hits = await nativeDetector.detect(video);
                    if (hits && hits.length > 0 && hits[0].rawValue) code = hits[0].rawValue.trim();
                } catch { /* fallback sang decoder.js */ }
            }
            if (!code && video.videoWidth > 0 && video.videoHeight > 0) {
                const w = video.videoWidth;
                const h = video.videoHeight;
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
            const hit = liveGate(code, performance.now());
            if (hit) await send({ action: 'scan', id: token(), code: hit.trim(), sku: '', mode: scanMode });
        }
    } catch { /* tiếp tục đọc khung hình tiếp theo */ }
    if (liveActive) liveTimer = setTimeout(scanFrame, 120);
}

async function startCamera() {
    if (!(navigator.mediaDevices && navigator.mediaDevices.getUserMedia)) {
        say('Trình duyệt không hỗ trợ Webcam. Bạn vẫn có thể nhập mã trực tiếp bên dưới.', 'warn');
        return;
    }
    try {
        liveStream = await navigator.mediaDevices.getUserMedia({
            video: { width: { ideal: 1280 }, height: { ideal: 720 } },
            audio: false
        });
        $('liveVideo').srcObject = liveStream;
        await $('liveVideo').play();
        liveActive = true;
        controls();
        say('Webcam đang mở. Đưa tem Mã SP hoặc Serial/IMEI ngang vạch xanh (nhấc ra 1 giây để quét tiếp cùng mã).', 'ok');
        scanFrame();
    } catch (err) {
        stopCamera();
        say('Không mở được Webcam laptop (' + err.message + '). Kiểm tra quyền camera trên trình duyệt hoặc nhập mã bên dưới.', 'warn');
    }
}

function renderCartOptions() {
    const select = $('cartProducts');
    select.replaceChildren();
    let activeIdx = 0;
    cartCatalog.forEach((item, idx) => {
        select.add(new Option(item.ma + ' · ' + item.ten, item.ma));
        if (item.active) activeIdx = idx;
    });
    if (select.options.length > 0) select.selectedIndex = activeIdx;
}

function renderProductOptions(keyword = '') {
    const q = keyword.trim().toLowerCase();
    const select = $('products');
    select.replaceChildren(new Option('Chọn sản phẩm…', ''));
    for (const item of productCatalog) {
        const label = item.model ? (item.ma + ' · ' + item.ten + ' (' + item.model + ')') : (item.ma + ' · ' + item.ten);
        if (!q || label.toLowerCase().includes(q)) select.add(new Option(label, item.ma));
    }
    if (select.options.length === 2) select.selectedIndex = 1;
}

async function initNativeDetector() {
    if (!('BarcodeDetector' in window)) return;
    try {
        const supported = await window.BarcodeDetector.getSupportedFormats();
        const formats = ['qr_code', 'code_128', 'code_39', 'ean_13', 'ean_8', 'upc_a', 'upc_e', 'itf', 'codabar']
            .filter(f => supported.includes(f));
        if (formats.length > 0) nativeDetector = new window.BarcodeDetector({ formats });
    } catch { nativeDetector = null; }
}

async function post(path, params = {}) {
    const abort = new AbortController();
    const timer = setTimeout(() => abort.abort(), 12000);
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
    pendingOp = op;
    controls();
    try {
        let text;
        try {
            text = await post(op.action, op);
        } catch (e) {
            if (e.status || !connected) throw e;
            await new Promise(r => setTimeout(r, 300));
            text = await post(op.action, op);
        }
        if (text.startsWith('UNKNOWN\n')) {
            unknown = op.code;
            productCatalog = [];
            cartCatalog = [];
            for (const line of text.slice(8).split('\n').filter(Boolean)) {
                const p = line.split('\t').map(decodeURIComponent);
                if (p[0] === 'CART') cartCatalog.push({ ma: p[1] || '', ten: p[2] || '', active: p[3] === '1' });
                else productCatalog.push({ ma: p[0] || '', ten: p[1] || '', model: p[2] || '' });
            }
            $('filterProduct').value = '';
            renderCartOptions();
            renderProductOptions('');
            say('Mã "' + op.code + '" chưa khớp SP/Model. Chọn gán làm Serial/IMEI hoặc gắn tem sản phẩm bên dưới.', 'warn');
        } else {
            unknown = null;
            productCatalog = [];
            cartCatalog = [];
            const isWarn = text.startsWith('Chưa thêm vào giỏ');
            say(text, isWarn ? 'warn' : 'ok');
            if (!isWarn) addHistory(text);
        }
        pendingOp = null;
    } catch (e) {
        if (e.status) {
            pendingOp = null;
            unknown = null;
            if (e.status === 403 || e.status === 409) {
                connected = false;
                stopHeartbeat();
                stopCamera();
                setBadge('Ngắt kết nối', 'err');
            }
            say(e.message, 'err');
        } else {
            say('Chưa nhận phản hồi từ Green Home. Bấm "Gửi lại lượt vừa quét".', 'warn');
        }
    } finally {
        busy = false;
        controls();
    }
}

$('modeAuto').onclick = () => { scanMode = 'auto'; updateModeUI(); };
$('modeProduct').onclick = () => { scanMode = 'product'; updateModeUI(); };
$('modeSerial').onclick = () => { scanMode = 'serial'; updateModeUI(); };
$('liveBtn').onclick = () => liveActive ? (stopCamera(), say('Đã tạm tắt Webcam laptop.')) : startCamera();
$('filterProduct').oninput = () => renderProductOptions($('filterProduct').value);

$('manualForm').onsubmit = async e => {
    e.preventDefault();
    const val = $('manualCode').value.trim();
    if (!val || busy) return;
    $('manualCode').value = '';
    await send({ action: 'scan', id: token(), code: val, sku: '', mode: scanMode });
};

$('assignSerial').onclick = () => {
    if (unknown && $('cartProducts').value) {
        send({ action: 'serial', id: token(), code: unknown, sku: $('cartProducts').value });
    }
};

$('bind').onclick = () => {
    if (unknown && $('products').value) {
        send({ action: 'bind', id: token(), code: unknown, sku: $('products').value });
    }
};

$('skip').onclick = () => {
    unknown = null;
    productCatalog = [];
    cartCatalog = [];
    say('Đã bỏ qua mã vừa quét.');
    controls();
};

$('retry').onclick = () => { if (pendingOp) send(pendingOp); };

$('finish').onclick = async () => {
    finished = true;
    stopHeartbeat();
    stopCamera();
    busy = true;
    controls();
    try {
        await post('finish');
        connected = false;
        setBadge('Đã tắt Webcam');
        say('Đã kết thúc phiên quét. Bạn có thể đóng tab này và thanh toán trên Green Home.', 'ok');
    } catch {
        say('Bạn có thể đóng tab trình duyệt và quay lại cửa sổ Green Home.', 'warn');
    } finally {
        busy = false;
        controls();
    }
};

window.addEventListener('pagehide', () => {
    stopCamera();
    stopHeartbeat();
    if (connected && !finished && navigator.sendBeacon) {
        finished = true;
        navigator.sendBeacon('finish', new URLSearchParams({ device }));
    }
});

(async function boot() {
    updateModeUI();
    await initNativeDetector();
    try {
        await post('pair');
        connected = true;
        setBadge('Đã kết nối', 'ok');
        startHeartbeat();
        controls();
        await startCamera();
    } catch (e) {
        setBadge('Lỗi kết nối', 'err');
        say(e.message || 'Không kết nối được tới ứng dụng Green Home.', 'err');
    }
})();
