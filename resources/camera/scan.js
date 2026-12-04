const video=document.querySelector('video'), statusText=document.querySelector('#status');
const mapping=document.querySelector('#mapping'), products=document.querySelector('#products');
const retry=document.querySelector('#retry'), gate=scanGate(), canvas=document.createElement('canvas');
const ctx=canvas.getContext('2d',{willReadFrequently:true});
let camera, running=true, unknown=null, frameTimer, sequence=0;
const stopTracks=()=>{camera?.getTracks().forEach(t=>t.stop());};
function closed(message){
    running=false;clearTimeout(frameTimer);stopTracks();mapping.hidden=true;retry.hidden=true;
    statusText.textContent=message; document.querySelector('#finish').disabled=true;
}
async function request(action,data) {
    const opts=data?{method:'POST',body:new URLSearchParams(data)}:{};
    const res=await fetch(action,opts);
    if(!res.ok)throw Error('Phiên quét đã đóng. Mở lại từ Eclipse.');
    return await res.text();
}
async function submit(action,code,sku='') {
    // A request ID is reused if a reply is lost, so the cart is incremented once.
    const data={seq:String(++sequence),code,sku};let response;
    try{response=await request(action,data);}catch(e){response=await request(action,data);}
    if(response.startsWith('UNKNOWN\n')){
        const list=response.split('\n').slice(1).filter(Boolean);
        products.replaceChildren(new Option('Chọn đúng sản phẩm…',''));
        for(const line of list){const [ma,ten]=line.split('\t').map(decodeURIComponent);products.add(new Option(ma+' · '+ten,ma));}
        unknown=code;mapping.hidden=false;statusText.textContent='Chưa có liên kết cho mã '+code+'.';
    }else {unknown=null;mapping.hidden=true;statusText.textContent=response;}
}
async function frame(){
    if(!running)return;
    try {
        if(!unknown && video.readyState>=2){
            const w=video.videoWidth,h=video.videoHeight;
            canvas.width=w;canvas.height=5;
            let code=null;
            for(let j=0;j<5;j++)ctx.drawImage(video,0,Math.floor(h*(.50+[0,-.035,.035,-.08,.08][j])),w,1,0,j,w,1);
            const data=ctx.getImageData(0,0,w,5).data;
            for(let j=0;j<5 && !code;j++){
                let row=new Uint8Array(w);
                for(let x=0;x<w;x++){const i=4*(w*j+x);row[x]=(data[i]+2*data[i+1]+data[i+2])/4;}
                code=decodeRow(row);
            }
            const hit=gate(code,performance.now());
            if(hit)await submit('scan',hit);
        }
    }catch(e){closed(e.message);return;}
    if(running)frameTimer=setTimeout(frame,110);
}
async function openCamera(){
    retry.hidden=true;stopTracks();
    try {
        camera=await navigator.mediaDevices.getUserMedia({video:{width:{ideal:1280},height:{ideal:720}},audio:false});
        if(!running){stopTracks();return;}
        video.srcObject=camera;await video.play();statusText.textContent='Sẵn sàng quét.';frame();
    }catch(e){
        stopTracks();statusText.textContent='Không mở được webcam. Kiểm tra quyền camera hoặc đóng ứng dụng đang dùng camera. '+e.message;
        retry.hidden=false;
    }
}
document.querySelector('#bind').onclick=async(e)=>{
    if(!unknown||!products.value)return;
    e.target.disabled=true;
    try{await submit('bind',unknown,products.value);}catch(err){closed(err.message);}
    finally{e.target.disabled=false;}
};
document.querySelector('#skip').onclick=()=>{unknown=null;mapping.hidden=true;statusText.textContent='Đưa sản phẩm tiếp theo vào khung.';};
document.querySelector('#finish').onclick=async()=>{
    closed('Đã tắt camera. Trở lại GreenHome để thanh toán.');
    try{await request('finish',{end:'1'});}catch{}
};
window.addEventListener('pagehide',()=>{stopTracks();navigator.sendBeacon('finish',new URLSearchParams({end:'1'}));});
setInterval(async()=>{if(running)try{await request('ping');}catch{closed('Phiên đã đóng trong GreenHome. Camera đã tắt.');}},1500);
retry.onclick=openCamera;openCamera();
