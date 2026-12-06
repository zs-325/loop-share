package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.exception.BizException;
import com.csu.loop.service.CertificateService;
import com.csu.loop.vo.DonationVO;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.Map;

/**
 * 捐赠凭证服务实现：iText 生成 PDF + ZXing 生成验真二维码。
 *
 * <p>中文字体使用 itext-asian 的 {@code STSong-Light}（UniGB-UCS2-H 编码），
 * 缺它则中文渲染成方框；二维码内容为凭证号，供线下扫码验真。</p>
 *
 * <p>存储布局：{@code upload/certificate/{certificateNo}.pdf}，数据库不存路径，
 * 按凭证号可推导，故无需新增字段。</p>
 */
@Service
public class CertificateServiceImpl implements CertificateService {

    private static final Logger log = LoggerFactory.getLogger(CertificateServiceImpl.class);

    /** 中文字体名（itext-asian 内置 CID 字体，无需外部 .ttf） */
    private static final String CJK_FONT = "STSong-Light";

    /** 中文字体编码 */
    private static final String CJK_ENCODING = "UniGB-UCS2-H";

    /** 标题字号 */
    private static final float TITLE_SIZE = 22f;
    /** 正文字号 */
    private static final float BODY_SIZE = 12f;

    /** 二维码边长（像素） */
    private static final int QR_SIZE = 220;

    /** 相对路径前缀，与 WebMvcConfig 的 /upload/** 静态映射对应 */
    private static final String URL_PREFIX = "/upload/certificate/";

    /** 凭证目录名 */
    private static final String CERT_DIR = "certificate";

    /** 时间展示格式 */
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 上传根目录，取自配置 app.upload.root（与 FileService 同一根） */
    private final Path root;

    public CertificateServiceImpl(@Value("${app.upload.root:./upload}") String rootDir) {
        this.root = Paths.get(rootDir).toAbsolutePath().normalize();
    }

    @Override
    public byte[] render(DonationVO vo) {
        if (vo == null || !StringUtils.hasText(vo.getCertificateNo())) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "凭证号缺失，无法生成凭证");
        }
        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = cjkFont(TITLE_SIZE, Font.BOLD);
            Font bodyFont = cjkFont(BODY_SIZE, Font.NORMAL);

            // 标题
            Paragraph title = new Paragraph("捐赠凭证", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(24f);
            document.add(title);

            // 明细
            document.add(line("凭证编号：", vo.getCertificateNo(), bodyFont));
            document.add(line("捐赠人：", vo.getDonorName(), bodyFont));
            document.add(line("捐赠物品：", vo.getItemTitle(), bodyFont));
            document.add(line("接收社团：", vo.getClubName(), bodyFont));
            document.add(line("申请时间：", formatTime(vo.getCreateTime()), bodyFont));
            document.add(line("发放时间：", formatTime(vo.getUpdateTime()), bodyFont));

            // 验真二维码：内容为凭证号
            Paragraph qrTitle = new Paragraph("扫码验真", bodyFont);
            qrTitle.setSpacingBefore(24f);
            document.add(qrTitle);
            Image qr = qrImage(vo.getCertificateNo());
            document.add(qr);

            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "凭证生成失败");
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    @Override
    public String generateQuietly(DonationVO vo) {
        try {
            byte[] pdf = render(vo);
            Path path = certPath(vo.getCertificateNo());
            Files.createDirectories(path.getParent());
            Files.write(path, pdf);
            log.info("捐赠凭证已生成 certificateNo={} path={}", vo.getCertificateNo(), path);
            return URL_PREFIX + vo.getCertificateNo() + ".pdf";
        } catch (Exception e) {
            // 事务提交后生成，失败只记日志，标记为「稍后重试」（下载接口读不到会现场重生）
            log.warn("捐赠凭证生成失败，稍后重试 certificateNo={}",
                    vo == null ? null : vo.getCertificateNo(), e);
            return null;
        }
    }

    @Override
    public byte[] loadOrGenerate(DonationVO vo) {
        Path path = certPath(vo.getCertificateNo());
        if (Files.exists(path)) {
            try {
                return Files.readAllBytes(path);
            } catch (IOException e) {
                log.warn("读取捐赠凭证失败，改为现场重生 certificateNo={}", vo.getCertificateNo(), e);
            }
        }
        // 缓存缺失（首次生成失败或文件被清理）：现场重生并落盘
        byte[] pdf = render(vo);
        try {
            Files.createDirectories(path.getParent());
            Files.write(path, pdf);
        } catch (IOException e) {
            log.warn("回写捐赠凭证失败 certificateNo={}", vo.getCertificateNo(), e);
        }
        return pdf;
    }

    /* ==================== 内部方法 ==================== */

    /** 凭证文件路径：{root}/certificate/{certificateNo}.pdf。 */
    private Path certPath(String certificateNo) {
        return root.resolve(CERT_DIR).resolve(certificateNo + ".pdf");
    }

    /** 生成「标签：值」一行；值为空时留空串，避免 PDF 里出现 null。 */
    private Paragraph line(String label, String value, Font font) {
        Paragraph p = new Paragraph();
        p.setSpacingAfter(8f);
        p.add(new Chunk(label, font));
        p.add(new Chunk(value == null ? "" : value, font));
        return p;
    }

    /** 中文字体：STSong-Light + UniGB-UCS2-H；每次创建（BaseFont 非线程安全，不共享）。 */
    private Font cjkFont(float size, int style) {
        try {
            BaseFont baseFont = BaseFont.createFont(CJK_FONT, CJK_ENCODING, BaseFont.NOT_EMBEDDED);
            return new Font(baseFont, size, style);
        } catch (DocumentException | IOException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "中文字体加载失败");
        }
    }

    /** 生成验真二维码图片（内容为凭证号）。 */
    private Image qrImage(String content) throws IOException, DocumentException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        BitMatrix matrix;
        try {
            matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE, hints);
        } catch (Exception e) {
            throw new IOException("二维码生成失败", e);
        }
        BufferedImage buffered = MatrixToImageWriter.toBufferedImage(matrix);
        Image image = Image.getInstance(buffered, null);
        image.setAlignment(Element.ALIGN_LEFT);
        return image;
    }

    /** 时间格式化；为空返回空串。 */
    private String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(TIME_FORMAT);
    }
}
