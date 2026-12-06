package com.csu.loop.service;

import com.csu.loop.service.impl.FileServiceImpl;
import com.csu.loop.security.LoginUser;
import com.csu.loop.security.TokenManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 图片上传验收测试。
 *
 * <p>验收点：</p>
 * <ol>
 *   <li>上传 5MB 图片被拒绝，返回 code=2001；</li>
 *   <li>上传 1.2MB 左右图片成功，落盘主图宽 1200、缩略图宽 300。</li>
 * </ol>
 *
 * <p>直接测 Service 层的压缩与落盘（不经过登录拦截），用真实文件系统读写。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class FileServiceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FileServiceImpl fileService;

    @Autowired
    private TokenManager tokenManager;

    private final Path uploadRoot = Paths.get("./upload").toAbsolutePath().normalize();

    /** 上传接口需要登录，这里直接签发一个测试令牌。 */
    private String authHeader() {
        return "Bearer " + tokenManager.issue(new LoginUser(4, "student", "中南大学"));
    }

    /** 每个用例后清掉本次生成的 upload 目录，避免污染仓库。 */
    @AfterEach
    void cleanup() throws Exception {
        if (Files.exists(uploadRoot)) {
            try (var walk = Files.walk(uploadRoot)) {
                walk.sorted(java.util.Comparator.reverseOrder())
                        .filter(p -> !p.equals(uploadRoot))
                        .forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (Exception ignored) {
                            }
                        });
            }
        }
    }

    /** 5MB 图片：应以 2001 拒绝。 */
    @Test
    void reject5mbImage() throws Exception {
        byte[] big = makeLargeJpegBytes(5 * 1024 * 1024);
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", big);

        mockMvc.perform(multipart("/api/upload/image").file(file)
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2001));
    }

    /** 1.2MB 左右图片：应成功，且主图宽 1200、缩略图宽 300。 */
    @Test
    void acceptAndResizeImage() throws Exception {
        byte[] jpeg = makeGradientJpeg(1600, 1200);   // 宽度 > 1200，确保会被压缩
        assertTrue(jpeg.length < 2L * 1024 * 1024, "测试图应小于 2MB，实际 " + jpeg.length);
        MockMultipartFile file = new MockMultipartFile("file", "ok.jpg", "image/jpeg", jpeg);

        String body = mockMvc.perform(multipart("/api/upload/image").file(file)
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").exists())
                .andReturn().getResponse().getContentAsString();

        // 取出返回的相对路径，换算成本地磁盘路径
        String rel = body.replaceAll(".*\"data\":\"([^\"]+)\".*", "$1");
        assertTrue(rel.startsWith("/upload/"), "返回的应是 /upload/ 开头的相对路径，实际 " + rel);

        Path mainFile = uploadRoot.resolve(rel.substring("/upload/".length()));
        assertTrue(Files.exists(mainFile), "主图应已落盘: " + mainFile);
        assertEquals(1200, widthOf(mainFile), "主图宽应为 1200");

        Path thumbFile = uploadRoot.resolve(fileService.thumbnailPath(rel).substring("/upload/".length()));
        assertTrue(Files.exists(thumbFile), "缩略图应已落盘: " + thumbFile);
        assertEquals(300, widthOf(thumbFile), "缩略图宽应为 300");
    }

    /* ==================== 测试数据构造 ==================== */

    /** 生成一张真实可解码的渐变 JPEG，宽度可指定。 */
    private byte[] makeGradientJpeg(int w, int h) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = x * 255 / w;
                int g = y * 255 / h;
                int b = (int) (128 + 127 * Math.sin((x + y) / 30.0));
                img.setRGB(x, y, (r << 16) | (g << 8) | Math.max(0, Math.min(255, b)));
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
    }

    /**
     * 构造一个「够大但仍是合法 jpg 头」的字节数组，用于触发 2MB 大小校验。
     * 大小校验在解码之前，故尾部填充不影响判定。
     */
    private byte[] makeLargeJpegBytes(int targetSize) throws Exception {
        byte[] base = makeGradientJpeg(64, 64);
        byte[] result = new byte[targetSize];
        System.arraycopy(base, 0, result, 0, base.length);
        return result;
    }

    /** 读图片宽度，失败抛异常。 */
    private int widthOf(Path path) throws Exception {
        BufferedImage img = ImageIO.read(path.toFile());
        assertTrue(img != null, "图片无法解码: " + path);
        return img.getWidth();
    }
}
