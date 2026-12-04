package util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Doc worksheet dau tien cua file Excel .xlsx bang JDK (khong can Apache POI).
 * Cot la cac header ten field o dong 1. Ho tro sharedStrings, inlineStr va so.
 * Gioi han kich thuoc de khong doc cac workbook qua lon/khong tin cay.
 */
public final class ExcelXlsx {
    private ExcelXlsx() { }
    private static final int GIOI_HAN_DONG = 5000;
    private static final long GIOI_HAN_FILE = 10L * 1024 * 1024;
    private static final long GIOI_HAN_XML = 24L * 1024 * 1024;

    public record Dong(int soDong, Map<String, String> giaTri) {
        public String lay(String tenCot) {
            return giaTri.getOrDefault(chuanHoa(tenCot), "").trim();
        }
        public String batBuoc(String tenCot) {
            String giaTri = lay(tenCot);
            if (giaTri.isEmpty()) throw new IllegalArgumentException(
                    "Dòng " + soDong + ": thiếu " + tenCot + ".");
            return giaTri;
        }
    }

    public static List<Dong> doc(Path file, String... cotBatBuoc) {
        if (file == null || !file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xlsx"))
            throw new IllegalArgumentException("Chỉ hỗ trợ file Excel .xlsx (không phải .xls).");
        try {
            if (Files.size(file) > GIOI_HAN_FILE)
                throw new IllegalArgumentException("File Excel vượt quá 10 MB.");
            try (ZipFile zip = new ZipFile(file.toFile())) {
                List<String> strings = docSharedStrings(zip);
                ZipEntry worksheet = timWorksheetDauTien(zip);
                Document doc = taiXml(zip, worksheet);
                return docTatCaDongSheet(doc, strings, cotBatBuoc);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Không đọc được Excel: " + e.getMessage(), e);
        } catch (javax.xml.parsers.ParserConfigurationException | org.xml.sax.SAXException e) {
            throw new IllegalArgumentException("File Excel không hợp lệ: " + e.getMessage(), e);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("File Excel chứa số chỉ mục không hợp lệ.", e);
        }
    }

    private static List<String> docSharedStrings(ZipFile zip)
            throws IOException, javax.xml.parsers.ParserConfigurationException, org.xml.sax.SAXException {
        List<String> strings = new ArrayList<>();
        ZipEntry shared = zip.getEntry("xl/sharedStrings.xml");
        if (shared != null) {
            Document doc = taiXml(zip, shared);
            for (Element si : cac(doc.getDocumentElement(), "si")) {
                strings.add(ghepText(si));
            }
        }
        return strings;
    }

    private static ZipEntry timWorksheetDauTien(ZipFile zip) {
        ZipEntry worksheet = zip.getEntry("xl/worksheets/sheet1.xml");
        if (worksheet == null) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().matches("xl/worksheets/sheet[0-9]+\\.xml")) {
                    worksheet = entry;
                    break;
                }
            }
        }
        if (worksheet == null) {
            throw new IllegalArgumentException("Không tìm thấy sheet dữ liệu trong Excel.");
        }
        return worksheet;
    }

    private static List<Dong> docTatCaDongSheet(Document doc, List<String> strings, String... cotBatBuoc) {
        List<Dong> result = new ArrayList<>();
        List<String> headers = null;
        for (Element row : cac(doc.getDocumentElement(), "row")) {
            int soDong = Integer.parseInt(row.getAttribute("r"));
            Map<Integer, String> cells = docCacOTrongDong(row, soDong, strings);
            if (headers == null) {
                headers = docVaKiemTraTieuDe(soDong, cells, cotBatBuoc);
                continue;
            }
            if (!dongCoDuLieu(cells)) {
                continue;
            }
            if (result.size() >= GIOI_HAN_DONG) {
                throw new IllegalArgumentException("Chỉ nhập tối đa 5.000 dòng mỗi lần.");
            }
            Map<String, String> values = new HashMap<>();
            for (int i = 0; i < headers.size(); i++) {
                if (!headers.get(i).isBlank()) {
                    values.put(headers.get(i), cells.getOrDefault(i, ""));
                }
            }
            result.add(new Dong(soDong, Map.copyOf(values)));
        }
        if (headers == null || result.isEmpty()) {
            throw new IllegalArgumentException("Excel phải có dòng tiêu đề và ít nhất một dòng dữ liệu.");
        }
        return List.copyOf(result);
    }

    private static Map<Integer, String> docCacOTrongDong(Element row, int soDong, List<String> strings) {
        Map<Integer, String> cells = new HashMap<>();
        for (Element cell : cacTrucTiep(row, "c")) {
            String ref = cell.getAttribute("r");
            int idx = chiSoCot(ref);
            if (idx >= 70) {
                throw new IllegalArgumentException("File Excel có quá nhiều cột.");
            }
            if (!cacTrucTiep(cell, "f").isEmpty()) {
                throw new IllegalArgumentException("Dòng " + soDong + ", cột " + ref
                        + ": không dùng công thức; hãy dán giá trị trước khi import.");
            }
            String type = cell.getAttribute("t");
            String value;
            if ("inlineStr".equals(type)) {
                value = ghepText(cell);
            } else {
                String raw = giaTri(cell, "v");
                if ("s".equals(type)) {
                    int index = Integer.parseInt(raw);
                    if (index < 0 || index >= strings.size()) {
                        throw new IllegalArgumentException("Chỉ số shared string sai tại " + ref);
                    }
                    value = strings.get(index);
                } else {
                    value = raw;
                }
            }
            cells.put(idx, value == null ? "" : value.trim());
        }
        return cells;
    }

    private static List<String> docVaKiemTraTieuDe(int soDong, Map<Integer, String> cells, String... cotBatBuoc) {
        if (soDong != 1) {
            throw new IllegalArgumentException("Dòng 1 của Excel phải là tên cột.");
        }
        int max = -1;
        for (Integer key : cells.keySet()) {
            if (key > max) {
                max = key;
            }
        }
        List<String> headers = new ArrayList<>();
        for (int i = 0; i <= max; i++) {
            headers.add(chuanHoa(cells.getOrDefault(i, "")));
        }
        java.util.Set<String> tenCot = new java.util.HashSet<>();
        for (String h : headers) {
            if (!h.isBlank() && !tenCot.add(h)) {
                throw new IllegalArgumentException("Tên cột Excel bị trùng: " + h);
            }
        }
        for (String required : cotBatBuoc) {
            if (!headers.contains(chuanHoa(required))) {
                throw new IllegalArgumentException("Thiếu cột '" + required + "' ở dòng tiêu đề Excel.");
            }
        }
        return headers;
    }

    private static boolean dongCoDuLieu(Map<Integer, String> cells) {
        for (String val : cells.values()) {
            if (!val.isBlank()) {
                return true;
            }
        }
        return false;
    }

    /** Ghi danh sach cot va cac dong du lieu ra file Excel .xlsx (inlineStr, UTF-8). */
    public static void ghi(Path file, List<String> tieuDeCot, List<List<String>> cacDong) {
        if (file == null || !file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new IllegalArgumentException("File xuất ra phải có đuôi .xlsx.");
        }
        if (tieuDeCot == null || tieuDeCot.isEmpty()) {
            throw new IllegalArgumentException("Danh sách tiêu đề cột Excel không được trống.");
        }
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(file), StandardCharsets.UTF_8)) {
                ghiZipEntry(zos, "[Content_Types].xml",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                        + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                        + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                        + "</Types>");
                ghiZipEntry(zos, "_rels/.rels",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                        + "</Relationships>");
                ghiZipEntry(zos, "xl/workbook.xml",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                        + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                        + "<sheets><sheet name=\"GreenHome\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                        + "</workbook>");
                ghiZipEntry(zos, "xl/_rels/workbook.xml.rels",
                        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                        + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                        + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                        + "</Relationships>");
                ghiZipEntry(zos, "xl/worksheets/sheet1.xml", taoXmlSheet(tieuDeCot, cacDong));
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Không thể ghi file Excel: " + ex.getMessage(), ex);
        }
    }

    private static void ghiZipEntry(ZipOutputStream zos, String tenEntry, String noiDungXml) throws IOException {
        zos.putNextEntry(new ZipEntry(tenEntry));
        zos.write(noiDungXml.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String taoXmlSheet(List<String> tieuDeCot, List<List<String>> cacDong) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>");
        ghiDongXml(sb, 1, tieuDeCot);
        if (cacDong != null) {
            int soDong = 2;
            for (List<String> dong : cacDong) {
                ghiDongXml(sb, soDong, dong);
                soDong++;
            }
        }
        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    private static void ghiDongXml(StringBuilder sb, int soDong, List<String> giaTri) {
        sb.append("<row r=\"").append(soDong).append("\">");
        if (giaTri != null) {
            for (int c = 0; c < giaTri.size(); c++) {
                String ref = tenCotExcel(c) + soDong;
                String text = giaTri.get(c) == null ? "" : giaTri.get(c);
                sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>")
                        .append(escapeXml(text))
                        .append("</t></is></c>");
            }
        }
        sb.append("</row>");
    }

    private static String tenCotExcel(int chiSo) {
        StringBuilder sb = new StringBuilder();
        int n = chiSo;
        while (n >= 0) {
            sb.insert(0, (char) ('A' + (n % 26)));
            n = (n / 26) - 1;
        }
        return sb.toString();
    }

    private static String escapeXml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    public static int soNguyen(Dong d, String col, int macDinh) {
        String s = d.lay(col);
        if (s.isEmpty()) return macDinh;
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(
                "Dòng " + d.soDong() + ": '" + col + "' phải là số nguyên, không dùng dấu phẩy."); }
    }
    public static double soThucDuong(Dong d, String col) {
        try {
            double n = Double.parseDouble(d.batBuoc(col));
            if (!Double.isFinite(n) || n <= 0) throw new NumberFormatException();
            return n;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Dòng " + d.soDong() + ": '" + col
                    + "' phải là số lớn hơn 0, ví dụ 12990000 (không có dấu phân cách).");
        }
    }
    private static String chuanHoa(String s) {
        return s == null ? "" : s.replace("\ufeff", "").trim().toLowerCase(Locale.ROOT);
    }
    private static Document taiXml(ZipFile zip, ZipEntry e)
            throws IOException, javax.xml.parsers.ParserConfigurationException, org.xml.sax.SAXException {
        if (e.getSize() > GIOI_HAN_XML) throw new IllegalArgumentException("Nội dung sheet Excel quá lớn.");
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        try (InputStream stream = zip.getInputStream(e)) {
            // Chặn zip bomb (nếu entry khai báo size không chính xác).
            byte[] xml = stream.readNBytes((int) GIOI_HAN_XML + 1);
            if (xml.length > GIOI_HAN_XML) throw new IllegalArgumentException("XML Excel quá lớn.");
            return factory.newDocumentBuilder().parse(new java.io.ByteArrayInputStream(xml));
        }
    }
    private static List<Element> cac(Element root, String name) {
        List<Element> list = new ArrayList<>();
        NodeList nodes = root.getElementsByTagNameNS("*", name);
        for (int i=0; i<nodes.getLength(); i++) list.add((Element) nodes.item(i));
        return list;
    }
    private static List<Element> cacTrucTiep(Element root, String name) {
        List<Element> list = new ArrayList<>();
        for (org.w3c.dom.Node n=root.getFirstChild(); n!=null; n=n.getNextSibling()) {
            if (n instanceof Element el && name.equals(el.getLocalName())) list.add(el);
        }
        return list;
    }
    private static String giaTri(Element cell, String name) {
        List<Element> els = cacTrucTiep(cell, name);
        return els.isEmpty() ? "" : els.get(0).getTextContent();
    }
    private static String ghepText(Element e) {
        StringBuilder s = new StringBuilder();
        for (Element t : cac(e, "t")) s.append(t.getTextContent());
        return s.toString();
    }
    private static int chiSoCot(String ref) {
        int i=0, idx=0;
        while (i<ref.length() && Character.isLetter(ref.charAt(i))) {
            idx = idx*26 + (Character.toUpperCase(ref.charAt(i))-'A'+1);
            i++;
        }
        if (i==0) throw new IllegalArgumentException("Ô Excel sai địa chỉ: " + ref);
        return idx-1;
    }
}
