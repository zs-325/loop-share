package com.csu.loop.controller;

import com.csu.loop.entity.Item;
import com.csu.loop.mapper.ItemMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 物品发布到删除的端到端验收测试（真实 MySQL + 内存版 Redis）。
 *
 * <p>覆盖验收点：</p>
 * <ol>
 *   <li>发布后 status=0（待审核）且不出现在在售列表；</li>
 *   <li>「审核通过」经 transit 置 status=1 后出现在在售列表；</li>
 *   <li>逻辑删除后 my 列表消失，但数据库记录仍在且 is_deleted=1。</li>
 * </ol>
 *
 * <p>用真实 Mapper 操作数据库（本机 MySQL 已备好 campus_loop），用一个专用
 * ownerId 并在结束时清理，避免污染演示数据。</p>
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class ItemFlowTest {

    /** 专用发布人 id（张三同学），用完清理其发布记录。 */
    private static final Integer OWNER_ID = 4;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ItemMapper itemMapper;

    @MockBean
    private RedisTemplate<String, Object> redisTemplate;

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    private final Path uploadRoot = Paths.get("./upload").toAbsolutePath().normalize();

    @SuppressWarnings("unchecked")
    private void stubRedis() {
        store.clear();
        ValueOperations<String, Object> ops = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(ops);
        doAnswer(inv -> store.put(inv.getArgument(0), inv.getArgument(1)))
                .when(ops).set(anyString(), any(), anyLong(), any(TimeUnit.class));
        when(ops.get(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0)));
        when(redisTemplate.delete(anyString())).thenAnswer(inv -> store.remove(inv.getArgument(0)) != null);
        when(redisTemplate.expire(anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);
    }

    /** 每个用例后清掉本次上传的图片目录，避免污染仓库。 */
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

    /** 登录 student01，返回令牌。 */
    private String login() throws Exception {
        stubRedis();
        MvcResult result = mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student01\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.path("data").path("token").asText();
    }

    /** 发布一件交换物品，返回 itemId。 */
    private int publish(String token) throws Exception {
        MockMultipartFile img = new MockMultipartFile(
                "images", "a.jpg", "image/jpeg", makeJpeg());
        MvcResult result = mockMvc.perform(multipart("/api/item/save")
                        .file(img)
                        .param("title", "九成新高数教材转让")
                        .param("categoryId", "1")
                        .param("conditionLevel", "轻微使用")
                        .param("tradeMode", "exchange")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.path("data").asInt();
    }

    /** 发布 → status=0 → transit 0→1 审核通过 → 出现在在售列表；删除后消失但记录仍在。 */
    @Test
    void publishAuditDeleteFlow() throws Exception {
        String token = login();
        int itemId = publish(token);

        // 1. 发布后为待审核，数据库里 status=0、is_deleted=0
        Item saved = itemMapper.selectById(itemId);
        assertNotNull(saved, "发布后应有记录");
        assertEquals(0, saved.getStatus(), "发布后状态应为 0 待审核");
        assertEquals(0, saved.getIsDeleted(), "发布后 is_deleted 应为 0");

        // 2. 不出现在在售列表：以 status=1 查询不含该 id
        Item onSaleCond = new Item();
        onSaleCond.setStatus(1);
        onSaleCond.setIsDeleted(0);
        boolean visibleBefore = itemMapper.selectPage(onSaleCond).stream()
                .anyMatch(it -> it.getId() == itemId);
        assertTrue(!visibleBefore, "待审核物品不应出现在在售列表");

        // 3. 审核通过：直接改库模拟管理员 transit(0→1)（审核端点不在本任务范围）
        int rows = itemMapper.updateStatus(itemId, 0, 1);
        assertEquals(1, rows, "0→1 应成功");
        assertEquals(1, itemMapper.selectById(itemId).getStatus(), "审核后应为在售");

        boolean visibleAfter = itemMapper.selectPage(onSaleCond).stream()
                .anyMatch(it -> it.getId() == itemId);
        assertTrue(visibleAfter, "审核通过后应出现在在售列表");

        // 4. 逻辑删除：my 列表消失，记录仍在且 is_deleted=1
        mockMvc.perform(post("/api/item/delete").param("id", String.valueOf(itemId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        Item afterDelete = itemMapper.selectById(itemId);
        assertNotNull(afterDelete, "逻辑删除后记录应仍在");
        assertEquals(1, afterDelete.getIsDeleted(), "逻辑删除后 is_deleted 应为 1");

        Item myCond = new Item();
        myCond.setOwnerId(OWNER_ID);
        myCond.setIsDeleted(0);
        boolean inMyList = itemMapper.selectPage(myCond).stream()
                .anyMatch(it -> it.getId() == itemId);
        assertTrue(!inMyList, "逻辑删除后不应出现在我的发布列表");

        // 清理：物理删除本次测试记录
        itemMapper.deleteById(itemId);
    }

    /** 未登录访问 /api/item/my → 1002。 */
    @Test
    void myWithoutTokenReturns1002() throws Exception {
        stubRedis();
        mockMvc.perform(get("/api/item/my"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1002));
    }

    /** 生成一张真实可解码的小 JPEG。 */
    private byte[] makeJpeg() throws Exception {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                img.setRGB(x, y, (x * 4 << 16) | (y * 4 << 8) | 128);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", out);
        return out.toByteArray();
    }
}
