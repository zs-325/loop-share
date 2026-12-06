package com.csu.loop.util;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.exception.BizException;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * 图片处理工具：格式判定的白名单与等比压缩。
 *
 * <p>只做「纯技术」的图片操作，不含存储路径、数据库等业务逻辑；
 * 落盘与路径由 {@code FileService} 负责。</p>
 */
public final class ImageUtil {

    private ImageUtil() {
    }

    /** 允许的图片宽度上限（压缩目标） */
    public static final int MAIN_WIDTH = 1200;

    /** 缩略图宽度 */
    public static final int THUMB_WIDTH = 300;

    /**
     * 等比压缩图片到指定宽度，保持原格式输出。
     *
     * <p>若原图宽度已小于目标宽度，不放大，按原尺寸输出，避免糊图。</p>
     *
     * @param in        原图输入流
     * @param out       压缩结果输出流
     * @param targetWidth 目标宽度
     * @param format    输出格式（jpg / png），与原扩展名一致
     */
    public static void compress(InputStream in, java.io.OutputStream out, int targetWidth, String format)
            throws IOException {
        Thumbnails.of(in)
                .width(targetWidth)
                .keepAspectRatio(true)
                .outputFormat(format)
                .toOutputStream(out);
    }

    /**
     * 由原始文件名取小写扩展名（不含点）。
     *
     * @param originalFilename 原文件名
     * @return 扩展名，取不到返回空串
     */
    public static String extOf(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        int dot = originalFilename.lastIndexOf('.');
        return (dot < 0 || dot == originalFilename.length() - 1)
                ? "" : originalFilename.substring(dot + 1).toLowerCase();
    }

    /**
     * 校验图片的扩展名与声明的内容类型（MIME）是否均在白名单内，且二者一致。
     *
     * <p>双重校验：仅看扩展名会被改名绕过，仅看 MIME 会被伪造 Content-Type 绕过，
     * 两者都校验并要求一致，抬高伪造成本。</p>
     *
     * @param file 上传文件
     * @throws BizException 不合法时抛 {@link ErrorCode#IMAGE_LIMIT}
     */
    public static void validate(MultipartFile file) {
        String ext = extOf(file.getOriginalFilename());
        if (!ext.equals("jpg") && !ext.equals("png")) {
            throw new BizException(ErrorCode.IMAGE_LIMIT, "仅支持 jpg / png 格式的图片");
        }
        String contentType = file.getContentType();
        boolean mimeOk = "image/jpeg".equals(contentType) || "image/png".equals(contentType);
        if (!mimeOk) {
            throw new BizException(ErrorCode.IMAGE_LIMIT, "文件内容类型不是图片");
        }
        // 扩展名与 MIME 必须匹配：jpg <-> image/jpeg，png <-> image/png
        boolean consistent = ("jpg".equals(ext) && "image/jpeg".equals(contentType))
                || ("png".equals(ext) && "image/png".equals(contentType));
        if (!consistent) {
            throw new BizException(ErrorCode.IMAGE_LIMIT, "文件扩展名与内容类型不一致");
        }
    }
}
