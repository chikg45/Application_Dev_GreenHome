package camera;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import javax.swing.*;

/** Serve only this cashier's camera tab on loopback. Frames never leave the browser. */
public final class PhienCamera implements AutoCloseable {
    @FunctionalInterface public interface Quet { String nhan(String code,String sku) throws Exception; }
    private final HttpServer server;
    private final String path="/"+UUID.randomUUID()+"/";
    private final URI uri;
    private final Quet quet;
    private final Runnable ketThuc;
    private volatile boolean dong;
    private int cuoi;
    private String phanHoi;
    public PhienCamera(Quet quet,Runnable ketThuc) throws IOException {
        this.quet=quet; this.ketThuc=ketThuc;
        server=HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),0),8);
        uri=URI.create("http://127.0.0.1:"+server.getAddress().getPort()+path);
        server.createContext(path,this::xuLy);
        server.start();
    }
    public URI diaChi(){return uri;}
    private void xuLy(HttpExchange x) throws IOException {
        try {
            String req=x.getRequestURI().getPath().substring(path.length());
            if(dong || !uri.getAuthority().equals(x.getRequestHeaders().getFirst("Host"))) {
                gui(x,403,"Phiên không hợp lệ.");return;
            }
            if("GET".equals(x.getRequestMethod())) {
                if(req.equals("ping")) {gui(x,200,"OK");return;}
                String file=switch(req){case "" -> "index.html";case "decoder.js","scan.js" -> req;default -> null;};
                if(file==null){gui(x,404,"");return;}
                try(InputStream in=PhienCamera.class.getResourceAsStream("/camera/"+file)){
                    if(in==null){gui(x,500,"Thiếu tài nguyên camera.");return;}
                    x.getResponseHeaders().set("Content-Type",file.endsWith(".js")?"text/javascript; charset=utf-8":"text/html; charset=utf-8");
                    x.getResponseHeaders().set("Content-Security-Policy","default-src 'self'; style-src 'unsafe-inline'; media-src 'self' blob:; frame-ancestors 'none'");
                    gui(x,200,new String(in.readAllBytes(),StandardCharsets.UTF_8));
                }
                return;
            }
            if(!"POST".equals(x.getRequestMethod()) ||
                    !("http://"+uri.getAuthority()).equals(x.getRequestHeaders().getFirst("Origin"))) {
                gui(x,403,"");return;
            }
            if(req.equals("finish")) {gui(x,200,"OK");SwingUtilities.invokeLater(ketThuc);return;}
            if(!req.equals("scan") && !req.equals("bind")) {gui(x,404,"");return;}
            byte[] bytes=x.getRequestBody().readNBytes(4097);
            if(bytes.length>4096){gui(x,400,"");return;}
            Map<String,String> data=new HashMap<>();
            for(String part:new String(bytes,StandardCharsets.UTF_8).split("&")) {
                String[] pair=part.split("=",2);
                if(pair.length==2)data.put(pair[0],URLDecoder.decode(pair[1],StandardCharsets.UTF_8));
            }
            int seq=Integer.parseInt(data.getOrDefault("seq","0"));
            if(seq==cuoi && phanHoi!=null) {gui(x,200,phanHoi);return;}
            String code=data.getOrDefault("code","").strip(), sku=data.getOrDefault("sku","");
            if(seq!=cuoi+1 || code.isEmpty() || code.length()>128 || sku.length()>20 ||
                    ("bind".equals(req) && sku.isBlank())){gui(x,400,"Dữ liệu quét không hợp lệ.");return;}
            FutureTask<String> task=new FutureTask<>(()->dong?"Phiên đã đóng.":quet.nhan(code,req.equals("scan")?"":sku));
            SwingUtilities.invokeLater(task);
            try {phanHoi=task.get();}
            catch(ExecutionException ex){phanHoi="Chưa thêm vào giỏ. "+ex.getCause().getMessage();}
            catch(InterruptedException ex){Thread.currentThread().interrupt();return;}
            cuoi=seq;
            gui(x,200,phanHoi);
        } catch(IllegalArgumentException ex) {
            gui(x,400,"Dữ liệu quét không hợp lệ.");
        } finally { x.close(); }
    }
    private static void gui(HttpExchange x,int status,String text) throws IOException {
        byte[] bytes=text.getBytes(StandardCharsets.UTF_8);
        x.getResponseHeaders().set("Cache-Control","no-store");
        x.getResponseHeaders().set("Referrer-Policy","no-referrer");
        x.sendResponseHeaders(status,bytes.length);
        x.getResponseBody().write(bytes);
        x.getResponseBody().close();
    }
    @Override public void close() {dong=true; server.stop(0);}
    public static void mo(Component parent,Quet quet) {
        Window owner=SwingUtilities.getWindowAncestor(parent);
        JDialog d=new JDialog(owner,"Quét tại quầy",Dialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        try(PhienCamera phien=new PhienCamera(quet,d::dispose)) {
            JPanel body=new JPanel(new BorderLayout(8,12));
            body.setBorder(BorderFactory.createEmptyBorder(16,16,16,16));
            body.add(new JLabel("Quét trong cửa sổ trình duyệt. Nếu chưa mở, sao chép địa chỉ dưới đây."),BorderLayout.NORTH);
            JTextField link=new JTextField(phien.diaChi().toString());link.setEditable(false);body.add(link);
            JButton stop=new JButton("Tắt camera và quay lại giỏ");stop.addActionListener(e -> d.dispose());
            body.add(stop,BorderLayout.SOUTH);d.add(body);d.pack();d.setLocationRelativeTo(parent);
            try {Desktop.getDesktop().browse(phien.diaChi());} catch(Exception ignored) { link.selectAll(); }
            d.setVisible(true);
        } catch(IOException ex){JOptionPane.showMessageDialog(parent,"Không mở được phiên camera: "+ex.getMessage());}
        finally {d.dispose();if(owner!=null)owner.toFront();}
    }
}
