package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.exception.BizException;
import com.csu.loop.service.FileService;
import com.csu.loop.util.ImageUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * 文件服务实现：图片校验、压缩、落盘与目录清理。
 *
 * <p>存储布局：</p>
 * <pre>
 *   upload/{yyyyMM}/{uuid}.{ext}                  通用图片（itemId 为空）
 *   upload/{yyyyMM}/{itemId}/{uuid}.{ext}         物品图片
 *   upload/{yyyyMM}/{itemId}/{uuid}_thumb.{ext}   对应的缩略图
 * </pre>
 *
 * <p>数据库只存相对路径（如 {@code /upload/202612/abc.png}），不放本地绝对路径，
 * 域名由前端按部署环境拼接。</p>
 */
@Service
public class FileServiceImpl implements FileService {

    private static final Logger log = LoggerFactory.getLogger(FileServiceImpl.class);

    /** 单张图片大小上限：2MB（业务级硬限，容器级 10MB 只是兜底） */
    private static final long MAX_SIZE = 2L * 1024 * 1024;

    /** 相对路径前缀，与 WebMvcConfig 的 /upload/** 静态映射对应 */
    private static final String URL_PREFIX = "/upload/";

    /** 分月目录格式，避免单目录文件过多 */
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyyMM");

    /** 缩略图文件名后缀 */
    private static final String THUMB_SUFFIX = "_thumb";

    /** 上传根目录，取自配置 app.upload.root */
    private final Path root;

    public FileServiceImpl(@Value("${app.upload.root:./upload}") String rootDir) {
        this.root = Paths.get(rootDir).toAbsolutePath().normalize();
    }

    @Override
    public String saveImage(MultipartFile file, Long itemId) {
        // 1. 基础校验：非空、大小、扩展名 + MIME 双校验
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.IMAGE_LIMIT, "上传文件为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException(ErrorCode.IMAGE_LIMIT, "单张图片不能超过 2MB");
        }
        ImageUtil.validate(file);

        String ext = ImageUtil.extOf(file.getOriginalFilename());
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String fileName = uuid + "." + ext;
        String thumbName = uuid + THUMB_SUFFIX + "." + ext;

        // 2. 定位本月目录，物品图再套一层 itemId 子目录
        Path dir = root.resolve(LocalDate.now().format(MONTH_FORMAT));
        if (itemId != null) {
            dir = dir.resolve(String.valueOf(itemId));
        }

        Path mainPath = dir.resolve(fileName);
        Path thumbPath = dir.resolve(thumbName);

        // 3. 落盘：任一环节失败都要回滚已写入的文件，不留半个文件
        try {
            Files.createDirectories(dir);
            try (InputStream in = file.getInputStream();
                 OutputStream out = Files.newOutputStream(mainPath)) {
                ImageUtil.compress(in, out, ImageUtil.MAIN_WIDTH, ext);
            }
            try (InputStream in = file.getInputStream();
                 OutputStream out = Files.newOutputStream(thumbPath)) {
                ImageUtil.compress(in, out, ImageUtil.THUMB_WIDTH, ext);
            }
            // 4. 只返回相对路径，不带域名、不带绝对路径
            return toUrl(dir, fileName);
        } catch (Exception e) {
            // 回滚：删除本方法已写入的主图与缩略图
            deleteQuietly(mainPath);
            deleteQuietly(thumbPath);
            log.error("图片保存失败，已回滚 dir={}", dir, e);
            throw new BizException(ErrorCode.IMAGE_LIMIT, "图片保存失败，请重试");
        }
    }

    @Override
    public String thumbnailPath(String imagePath) {
        if (imagePath == null) {
            return null;
        }
        int slash = imagePath.lastIndexOf('/');
        int dot = imagePath.lastIndexOf('.');
        if (dot < slash) {
            return imagePath + THUMB_SUFFIX;
        }
        return imagePath.substring(0, dot) + THUMB_SUFFIX + imagePath.substring(dot);
    }

    @Override
    public void deleteDir(Long itemId) {
        if (itemId == null || !Files.exists(root)) {
            return;
        }
        // 物品图按 yyyyMM 分片，故扫描所有月份目录，删除其中名为 itemId 的子目录
        try (Stream<Path> months = Files.list(root)) {
            months.filter(Files::isDirectory)
                    .map(month -> month.resolve(String.valueOf(itemId)))
                    .filter(Files::exists)
                    .forEach(this::deleteRecursively);
        } catch (IOException e) {
            log.warn("清理物品图片目录失败 itemId={}", itemId, e);
        }
    }

    /* ==================== 内部方法 ==================== */

    /** 把磁盘路径换算成以 /upload/ 开头的相对路径。 */
    private String toUrl(Path dir, String fileName) {
        Path relative = root.relativize(dir);            // 例如 202612 或 202612/12
        String unified = relative.toString().replace('\\', '/');
        return URL_PREFIX + (unified.isEmpty() ? "" : unified + "/") + fileName;
    }

    /** 删除单个文件，失败只记日志。 */
    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("回滚删除文件失败 path={}", path, e);
        }
    }

    /** 递归删除目录（文件 + 子目录），失败只记日志。 */
    private void deleteRecursively(Path dir) {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(this::deleteQuietly);
        } catch (IOException e) {
            log.warn("递归删除目录失败 dir={}", dir, e);
        }
    }
}
