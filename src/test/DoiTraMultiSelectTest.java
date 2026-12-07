package test;

import bus.DoiTraBUS;
import dto.DoiTraDTO;
import enums.*;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
public class DoiTraMultiSelectTest {
 static int n; static void check(boolean b,String s){if(!b)throw new AssertionError(s);System.out.println("PASS "+(++n)+" "+s);}
 static Object field(Object o,String s)throws Exception{Field f=o.getClass().getDeclaredField(s);f.setAccessible(true);return f.get(o);}
 static Object call(Object o,String s,Class<?>[] t,Object... a)throws Exception{Method m=o.getClass().getDeclaredMethod(s,t);m.setAccessible(true);return m.invoke(o,a);}
 static DoiTraDTO.DongHoaDon d(int id,String ma,String ten,int sl,String sn,int da,List<String> ls){return new DoiTraDTO.DongHoaDon(id,ma,ten,sl,new BigDecimal("1000000"),BigDecimal.ZERO,new BigDecimal("900000"),sn,da,ls,false);}
 static void fill(Object c,HinhThucXuLy h,TinhTrangKhiDoiTra t,String l)throws Exception{((JComboBox)field(c,"huong")).setSelectedItem(h);((JComboBox)field(c,"tinhTrang")).setSelectedItem(t);((JTextArea)field(c,"lyDo")).setText(l);}
 static String error(Object f)throws Exception{return (String)call(f,"layLoiSerial",new Class<?>[0]);}
 @SuppressWarnings("unchecked")
 static List<DoiTraDTO.DongYeuCau> selected(Object f)throws Exception{return (List<DoiTraDTO.DongYeuCau>)call(f,"layDanhSachYeuCau",new Class<?>[0]);}
 static void run()throws Exception{
  var hd=new DoiTraDTO.HoaDonGoc("HD00000154","Nguyễn Văn An","0901234567",LocalDate.now(),100,List.of(d(11,"SP0001","iPhone 15 128GB",3,"SN-A, SN-B, SN-C",1,List.of("SN-C")),d(22,"SP0018","ASUS Vivobook 15",1,"SN-D",0,List.of()),d(33,"SP0007","Samsung Smart TV",1,"",0,List.of())));
  Class<?> cl=Class.forName("ui.DoiTraDialog$FormLapPhieu");Constructor<?> ct=cl.getDeclaredConstructor(DoiTraBUS.class,DoiTraDTO.HoaDonGoc.class,JButton.class);ct.setAccessible(true);JButton send=ui.theme.UiTheme.taoNutXanhLa("Gửi Quản lý duyệt");Object f=ct.newInstance(new DoiTraBUS(),hd,send);List<?> cards=(List<?>)field(f,"cards");Object a=cards.get(0),b=cards.get(1),c=cards.get(2),dd=cards.get(3),e=cards.get(4);
  check(cards.size()==5,"all devices displayed");check(!((JCheckBox)field(c,"chk")).isEnabled()&&!((JCheckBox)field(e,"chk")).isEnabled(),"locked old/invalid serials");check(!send.isEnabled(),"initial submit disabled");check(!((JPanel)field(b,"chiTiet")).isVisible(),"details collapsed");
  ((JCheckBox)field(b,"chk")).doClick();((JCheckBox)field(dd,"chk")).doClick();check(((JPanel)field(b,"chiTiet")).isVisible(),"expand on selection");check(error(f)!=null&&!send.isEnabled(),"missing processing blocked");
  fill(b,HinhThucXuLy.DOI_SAN_PHAM,TinhTrangKhiDoiTra.LOI_KY_THUAT,"Máy lỗi kỹ thuật, cần đổi mới");fill(dd,HinhThucXuLy.HOAN_TIEN,TinhTrangKhiDoiTra.CON_NGUYEN_VEN,"Khách muốn trả lại sản phẩm");
  check(error(f)==null,"mixed processing different lines");var yc=selected(f);check(yc.size()==2&&yc.get(0).getDanhSachSerial().equals(List.of("SN-B"))&&yc.get(1).getDanhSachSerial().equals(List.of("SN-D")),"exact selected serials");check(yc.get(0).getHuongXuLy()==HinhThucXuLy.DOI_SAN_PHAM&&yc.get(1).getHuongXuLy()==HinhThucXuLy.HOAN_TIEN,"mixed DTO");check(((JLabel)field(f,"lblTienHoanDuKien")).getText().equals(ui.theme.UiTheme.dinhDangTien(new BigDecimal("900000"))),"refund only refund device");check(((JLabel)field(f,"lblDiemHoanLaiDuKien")).getText().endsWith("20 điểm"),"points calculation");check(!send.isEnabled(),"common condition required");((JTextField)field(f,"txtHienTrang")).setText("Đã kiểm tra từng máy");check(send.isEnabled(),"valid form enables send");((JTextField)field(f,"txtSdt")).setText("123");check(!send.isEnabled()&&!((JLabel)field(f,"lblLoiSdt")).getText().isBlank(),"inline phone error");((JTextField)field(f,"txtSdt")).setText("0901234567");
  ((JCheckBox)field(a,"chk")).doClick();fill(a,HinhThucXuLy.HOAN_TIEN,TinhTrangKhiDoiTra.CON_NGUYEN_VEN,"Khách muốn trả lại sản phẩm");check(error(f).contains("phiếu riêng")&&!send.isEnabled(),"same invoice line mixed blocked");fill(a,HinhThucXuLy.DOI_SAN_PHAM,TinhTrangKhiDoiTra.LOI_KY_THUAT,"Máy lỗi kỹ thuật, cần đổi mới");check(error(f)==null&&selected(f).get(0).getSoLuong()==2,"same treatment grouped");((JCheckBox)field(a,"chk")).doClick();check(!((JPanel)field(a,"chiTiet")).isVisible(),"deselect collapses");
  call(f,"chonTatCa",new Class<?>[]{boolean.class},true);check(selected(f).stream().mapToInt(DoiTraDTO.DongYeuCau::getSoLuong).sum()==3,"select eligible only");call(f,"chonTatCa",new Class<?>[]{boolean.class},false);check(selected(f).isEmpty()&&!send.isEnabled(),"clear all");((JCheckBox)field(b,"chk")).doClick();((JCheckBox)field(dd,"chk")).doClick();

 }
 public static void main(String[] args)throws Exception{SwingUtilities.invokeAndWait(()->{try{run();}catch(Exception e){throw new RuntimeException(e);}});System.out.println("PASS "+n+" checks");}
}
