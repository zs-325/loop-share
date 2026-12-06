package com.csu.loop.controller;

import com.csu.loop.entity.Donation;
import com.csu.loop.entity.Item;
import com.csu.loop.mapper.DonationMapper;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 闲置快捐通道的端到端验收测试（真实 MySQL + 内存版 Redis）。
 *
 * <p>覆盖验收点：</p>
 * <ol>
 *   <li>申请 → 物品锁定 + 待审核入库；</li>
 *   <li>审核通过 → 生成凭证号且凭证号与库一致，PDF 可下载；</li>
 *   <li>驳回 → 意见必填（1001）且物品解锁回在售；</li>
 *   <li>两人先后领取只有 1 人成功，第二次返回 2019，物品置已完成。</li>
 * </ol>
 *
 * <p>演示数据：student01(id=4) 名下物品捐赠给 club01(id=2)，用例结束物理删除。</p>
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class DonationFlowTest {

    /** 演示账号 id：club01=2、student01=4 */
    private static final int CLUB_ID = 2;
    private static final int STUDENT_ID = 4;

    /** 物品状态：在售 / 锁定 / 已完成 */
    private static final int ON_SALE = 1;
    private static final int LOCKED = 2;
    private static final int FINISHED = 3;

    /** 审核状态 */
    private static final int AUDIT_PENDING = 0;
    private static final int AUDIT_PASSED = 1;
    private static final int AUDIT_REJECTED = 2;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ItemMapper itemMapper;

    @Autowired
    private DonationMapper donationMapper;

    @MockBean
    private RedisTemplate<String, Object> redisTemplate;

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    private final Set<Integer> createdItemIds = new HashSet<>();
    private final Set<Integer> createdDonationIds = new HashSet<>();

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

    @AfterEach
    void cleanup() {
        createdDonationIds.forEach(donationMapper::deleteById);
        createdItemIds.forEach(itemMapper::deleteById);
        createdDonationIds.clear();
        createdItemIds.clear();
    }

    /** 申请 → 审核通过 → 下载凭证：凭证号与库一致。 */
    @Test
    void applyAuditThenDownloadCertificate() throws Exception {
        String studentToken = login("student01");
        String clubToken = login("club01");
        int itemId = insertItem(STUDENT_ID, ON_SALE);

        int donationId = apply(studentToken, itemId, CLUB_ID);
        assertTrue(donationId > 0, "申请应返回记录 id");
        assertEquals(LOCKED, itemMapper.selectById(itemId).getStatus(), "申请后物品应锁定");
        assertEquals(AUDIT_PENDING, donationMapper.selectById(donationId).getAuditStatus(), "应为待审核");

        int auditCode = audit(clubToken, donationId, AUDIT_PASSED, null);
        assertEquals(0, auditCode, "社团审核通过应成功");

        Donation donation = donationMapper.selectById(donationId);
        assertEquals(AUDIT_PASSED, donation.getAuditStatus(), "审核通过后 audit_status=1");
        assertEquals(0, donation.getClaimStatus(), "通过后应为待领取");
        assertNotNull(donation.getCertificateNo(), "通过后应生成凭证号");

        // 下载 PDF：状态 200、内容为 PDF、文件名含凭证号
        MvcResult pdf = mockMvc.perform(get("/api/donation/certificate/" + donationId)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andReturn();
        byte[] body = pdf.getResponse().getContentAsByteArray();
        assertTrue(body.length > 0, "PDF 不应为空");
        assertEquals('%', body[0], "应为 PDF 内容");
        assertEquals('P', body[1]);
        assertEquals('D', body[2]);
        assertEquals('F', body[3]);
        assertTrue(pdf.getResponse().getHeader("Content-Disposition").contains(donation.getCertificateNo()),
                "下载文件名应含凭证号");
    }

    /** 驳回：意见必填（1001），驳回后物品解锁回在售。 */
    @Test
    void rejectWithoutRemarkReturns1001AndUnlocks() throws Exception {
        String studentToken = login("student01");
        String clubToken = login("club01");
        int itemId = insertItem(STUDENT_ID, ON_SALE);
        int donationId = apply(studentToken, itemId, CLUB_ID);

        // 驳回但未填意见 → 1001
        assertEquals(1001, audit(clubToken, donationId, AUDIT_REJECTED, null),
                "驳回未填意见应返回 1001");
        assertEquals(LOCKED, itemMapper.selectById(itemId).getStatus(), "审核失败物品应保持锁定");

        // 驳回且填意见 → 成功，物品解锁回在售
        assertEquals(0, audit(clubToken, donationId, AUDIT_REJECTED, "物品不符合受捐标准"),
                "驳回填意见应成功");
        assertEquals(AUDIT_REJECTED, donationMapper.selectById(donationId).getAuditStatus(), "应为已驳回");
        assertEquals(ON_SALE, itemMapper.selectById(itemId).getStatus(), "驳回后物品应解锁回在售");
    }

    /** 领取：捐赠人本人不可领（1001），重复领取第二次 2019，物品置已完成。 */
    @Test
    void onlyOneClaimerSucceeds() throws Exception {
        String studentToken = login("student01");
        String clubToken = login("club01");
        int itemId = insertItem(STUDENT_ID, ON_SALE);
        int donationId = apply(studentToken, itemId, CLUB_ID);
        audit(clubToken, donationId, AUDIT_PASSED, null);

        // 捐赠人本人（student01）不能领取自己的捐赠
        assertEquals(1001, claim(studentToken, donationId), "捐赠人本人领取应被拒");
        assertEquals(LOCKED, itemMapper.selectById(itemId).getStatus(), "领取失败物品应保持锁定");

        // 他人（club01）领取成功；随后任何人再领都会因 claim_status 已置 1 而返回 2019
        assertEquals(0, claim(clubToken, donationId), "首个领取应成功");
        assertEquals(2019, claim(studentToken, donationId), "已被领取后再领应返回 2019");
        assertEquals(2019, claim(clubToken, donationId), "同一人重复领取也应返回 2019");
        assertEquals(FINISHED, itemMapper.selectById(itemId).getStatus(), "领取后物品应置已完成");
    }

    /* ==================== 辅助 ==================== */

    private String login(String username) throws Exception {
        stubRedis();
        MvcResult result = mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.path("data").path("token").asText();
    }

    private int insertItem(int ownerId, int status) {
        Item item = new Item();
        item.setOwnerId(ownerId);
        item.setTitle("捐赠验收物品" + System.nanoTime());
        item.setCategoryId(1);
        item.setConditionLevel("轻微使用");
        item.setTradeMode("consign");
        item.setPrice(new BigDecimal("9.90"));
        item.setStatus(status);
        item.setIsDeleted(0);
        item.setViewCount(0);
        itemMapper.insert(item);
        createdItemIds.add(item.getId());
        return item.getId();
    }

    private int apply(String token, int itemId, int clubId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/donation/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":" + itemId + ",\"clubId\":" + clubId + "}")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, node.path("code").asInt(), "申请应成功");
        int id = node.path("data").asInt();
        createdDonationIds.add(id);
        return id;
    }

    private int audit(String token, int donationId, int auditStatus, String remark) throws Exception {
        StringBuilder body = new StringBuilder("{\"id\":").append(donationId)
                .append(",\"auditStatus\":").append(auditStatus);
        if (remark != null) {
            body.append(",\"auditRemark\":\"").append(remark).append("\"");
        }
        body.append("}");
        MvcResult result = mockMvc.perform(post("/api/donation/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("code").asInt();
    }

    private int claim(String token, int donationId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/donation/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + donationId + "}")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("code").asInt();
    }
}
