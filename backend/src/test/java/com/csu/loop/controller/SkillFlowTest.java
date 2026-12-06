package com.csu.loop.controller;

import com.csu.loop.config.CreditRule;
import com.csu.loop.entity.CreditLog;
import com.csu.loop.entity.ExchangeOrder;
import com.csu.loop.entity.Notify;
import com.csu.loop.entity.Skill;
import com.csu.loop.entity.User;
import com.csu.loop.mapper.CreditLogMapper;
import com.csu.loop.mapper.ExchangeOrderMapper;
import com.csu.loop.mapper.NotifyMapper;
import com.csu.loop.mapper.SkillMapper;
import com.csu.loop.mapper.UserMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * 技能交换板块的端到端验收测试（真实 MySQL + 内存版 Redis）。
 *
 * <p>覆盖验收点：</p>
 * <ol>
 *   <li>同一用户同类技能第 4 条返回 2006，关闭后可再发；</li>
 *   <li>A「提供 Java / 需要吉他」与 B「提供吉他 / 需要 Java」互看高度互补并置顶；</li>
 *   <li>邀约自己发布 / 接受自己的邀约返回 2007；</li>
 *   <li>接受邀约生成 trade_mode=skill、item_id 为空的可核销流转单；</li>
 *   <li>核销完成后双方各 +5 诚信积分（走 CreditService，写 credit_log）；</li>
 *   <li>未登录发布返回 1002，匿名可浏览列表。</li>
 * </ol>
 *
 * <p>账号取演示数据：A=student01(id=4，学生)、B=club01(id=2，社团)，两者 auth_status 均为 1，
 * 可发布技能。用例结束物理删除本次产生的 skill / exchange_order / credit_log / notify，
 * 并把 user.credit_score 还原，避免污染演示数据。</p>
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class SkillFlowTest {

    /** 演示账号：A 学生 student01(id=4)，B 社团 club01(id=2)。 */
    private static final int USER_A = 4;
    private static final int USER_B = 2;

    /** 技能类型：1我能提供 2我需要 */
    private static final int TYPE_OFFER = 1;
    private static final int TYPE_NEED = 2;

    /** 状态：有效 / 已关闭 */
    private static final int STATUS_ACTIVE = 1;
    private static final int STATUS_CLOSED = 0;

    /** 订单状态：已完成 */
    private static final int ORDER_FINISHED = 3;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SkillMapper skillMapper;

    @Autowired
    private ExchangeOrderMapper orderMapper;

    @Autowired
    private CreditLogMapper creditLogMapper;

    @Autowired
    private NotifyMapper notifyMapper;

    @Autowired
    private UserMapper userMapper;

    @MockBean
    private RedisTemplate<String, Object> redisTemplate;

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    /** 本次用例产生的 id 与需要还原的用户积分，用例结束清理。 */
    private final Set<Integer> createdSkillIds = new HashSet<>();
    private final Set<Integer> createdOrderIds = new HashSet<>();
    private Integer creditBeforeA;
    private Integer creditBeforeB;

    /** 内存版 Redis 是否已装配；同一用例内多次登录共享同一 store，避免互相清令牌。 */
    private boolean redisStubbed;

    @SuppressWarnings("unchecked")
    private void stubRedis() {
        if (redisStubbed) {
            return;
        }
        redisStubbed = true;
        store.clear();
        ValueOperations<String, Object> ops = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(ops);
        doAnswer(inv -> store.put(inv.getArgument(0), inv.getArgument(1)))
                .when(ops).set(anyString(), any(), anyLong(), any(TimeUnit.class));
        when(ops.get(anyString())).thenAnswer(inv -> store.get(inv.getArgument(0)));
        when(redisTemplate.delete(anyString())).thenAnswer(inv -> store.remove(inv.getArgument(0)) != null);
        when(redisTemplate.expire(anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);
    }

    @BeforeEach
    void captureCredit() {
        redisStubbed = false;
        creditBeforeA = userMapper.selectById(USER_A).getCreditScore();
        creditBeforeB = userMapper.selectById(USER_B).getCreditScore();
    }

    @AfterEach
    void cleanup() {
        // 订单、技能物理删除
        createdOrderIds.forEach(orderMapper::deleteById);
        createdSkillIds.forEach(skillMapper::deleteById);
        // 本单产生的积分流水：按 refId 反查后删除
        for (Integer orderId : createdOrderIds) {
            CreditLog cond = new CreditLog();
            cond.setRefId(orderId);
            List<CreditLog> logs = creditLogMapper.selectPage(cond);
            for (CreditLog logEntry : logs) {
                if (CreditRule.FINISH.getType().equals(logEntry.getReasonType())) {
                    creditLogMapper.deleteById(logEntry.getId());
                }
            }
        }
        // 还原用户诚信积分
        restoreCredit(USER_A, creditBeforeA);
        restoreCredit(USER_B, creditBeforeB);
        // 清掉本次给 B 发的通知
        List<Notify> notifies = notifyMapper.selectPage(notifyCondition(USER_B));
        for (Notify n : notifies) {
            if ("技能互换邀约".equals(n.getTitle())) {
                notifyMapper.deleteById(n.getId());
            }
        }
        createdOrderIds.clear();
        createdSkillIds.clear();
    }

    /* ==================== 用例 ==================== */

    /** 验收点 1：同类技能第 4 条返回 2006；关闭一条后可再发。 */
    @Test
    void sameTypeFourthSkillReturns2006() throws Exception {
        String token = login("student01");
        for (int i = 0; i < 3; i++) {
            assertEquals(0, saveSkill(token, null, "提供技能" + i, TYPE_OFFER, null, STATUS_ACTIVE),
                    "前 3 条应成功");
        }
        assertEquals(2006, saveSkill(token, null, "提供技能4", TYPE_OFFER, null, STATUS_ACTIVE),
                "第 4 条同类应返回 2006");

        // 关闭一条后腾出名额，可再发
        Integer firstOffer = skillMapper.selectPage(skillConditionOf(USER_A, TYPE_OFFER)).get(0).getId();
        assertEquals(0, saveSkill(token, firstOffer, "提供技能0", TYPE_OFFER, null, STATUS_CLOSED),
                "关闭技能应成功");
        assertTrue(saveSkill(token, null, "提供技能5", TYPE_OFFER, null, STATUS_ACTIVE) == 0,
                "关闭后应可再发一条");
    }

    /** 验收点 2：A 提供 Java/需要吉他，B 提供吉他/需要 Java，互看高度互补并置顶。 */
    @Test
    void complementarySkillsAreHighlightedAndTop() throws Exception {
        String tokenA = login("student01");
        String tokenB = login("club01");

        saveSkill(tokenA, null, "Java", TYPE_OFFER, null, STATUS_ACTIVE);
        saveSkill(tokenA, null, "吉他", TYPE_NEED, null, STATUS_ACTIVE);
        saveSkill(tokenB, null, "吉他", TYPE_OFFER, null, STATUS_ACTIVE);
        saveSkill(tokenB, null, "Java", TYPE_NEED, null, STATUS_ACTIVE);

        // A 看 B 的「提供吉他」技能详情：B 提供吉他 ↔ A 需要吉他 → 高度互补且置顶
        Integer bGuitarOffer = skillMapper.selectPage(skillConditionOf(USER_B, TYPE_OFFER)).get(0).getId();
        SkillDetailVO detail = detail(tokenA, bGuitarOffer);
        assertFalse(detail.recommends.isEmpty(), "推荐列表不应为空");
        SkillVO top = detail.recommends.get(0);
        assertTrue(Boolean.TRUE.equals(top.getHighComplement()), "首条应为高度互补");
        assertEquals("吉他", top.getSkillName(), "首条应为 B 的吉他");
        assertEquals(USER_B, top.getUserId(), "首条应属于 B");

        // B 看 A 的「提供 Java」技能：A 提供 Java ↔ B 需要 Java → 高度互补
        Integer aJavaOffer = skillMapper.selectPage(skillConditionOf(USER_A, TYPE_OFFER)).get(0).getId();
        SkillDetailVO detailB = detail(tokenB, aJavaOffer);
        assertTrue(Boolean.TRUE.equals(detailB.recommends.get(0).getHighComplement()),
                "B 也应看到 A 的 Java 高度互补");
    }

    /** 验收点 3：邀约自己 / 接受自己的邀约返回 2007。 */
    @Test
    void inviteOrAcceptSelfReturns2007() throws Exception {
        String tokenA = login("student01");
        int mySkill = saveSkillAndGetId(tokenA, "Java", TYPE_OFFER);

        // 邀约自己发布的技能
        mockMvc.perform(post("/api/skill/invite").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillId\":" + mySkill + "}")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2007));

        // 接受自己的邀约
        mockMvc.perform(post("/api/skill/accept").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviterId\":" + USER_A + ",\"inviterSkillId\":" + mySkill + "}")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2007));
    }

    /** 验收点 4 + 5：接受邀约生成技能互换单，核销完成后双方各 +5。 */
    @Test
    void acceptCreatesSkillOrderAndFinishAwardsCredit() throws Exception {
        String tokenA = login("student01");
        String tokenB = login("club01");

        int aJavaOffer = saveSkillAndGetId(tokenA, "Java", TYPE_OFFER);
        saveSkill(tokenB, null, "吉他", TYPE_OFFER, null, STATUS_ACTIVE);

        // B 接受 A 的邀约
        MvcResult accept = mockMvc.perform(post("/api/skill/accept").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviterId\":" + USER_A + ",\"inviterSkillId\":" + aJavaOffer + "}")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        int orderId = objectMapper.readTree(accept.getResponse().getContentAsString()).path("data").asInt();
        createdOrderIds.add(orderId);

        // 技能单：trade_mode=skill、item_id/offer_item_id 为空、带核销码
        ExchangeOrder order = orderMapper.selectById(orderId);
        assertNotNull(order);
        assertEquals("skill", order.getTradeMode());
        assertEquals(USER_A, order.getFromUserId());
        assertEquals(USER_B, order.getToUserId());
        assertTrue(order.getItemId() == null, "技能单 item_id 应为空");
        assertTrue(order.getOfferItemId() == null, "技能单 offer_item_id 应为空");
        assertNotNull(order.getVerifyCode(), "应有核销码");

        // 复用「确认 → 预约面交 → 核销完成」链路（B 是单据一方）
        confirm(tokenB, orderId);
        appoint(tokenB, orderId);
        finish(tokenB, orderId);

        assertEquals(ORDER_FINISHED, orderMapper.selectById(orderId).getOrderStatus(), "订单应为已完成");

        // 积分流水：双方各一条 finish +5
        assertEquals(1, creditLogsOf(orderId, USER_A).size(), "A 应有一条积分流水");
        assertEquals(1, creditLogsOf(orderId, USER_B).size(), "B 应有一条积分流水");
        assertEquals(CreditRule.FINISH.getScore(), creditLogsOf(orderId, USER_A).get(0).getChangeValue());
        assertEquals(CreditRule.FINISH.getScore(), creditLogsOf(orderId, USER_B).get(0).getChangeValue());

        // 汇总值：各自 +5
        assertEquals(creditBeforeA + CreditRule.FINISH.getScore(),
                userMapper.selectById(USER_A).getCreditScore(), "A 积分应 +5");
        assertEquals(creditBeforeB + CreditRule.FINISH.getScore(),
                userMapper.selectById(USER_B).getCreditScore(), "B 积分应 +5");
    }

    /** 验收点 6：未登录发布 1002；匿名可浏览列表。 */
    @Test
    void unauthorizedAndAnonymous() throws Exception {
        stubRedis();
        mockMvc.perform(post("/api/skill/save").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"Java\",\"skillType\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1002));

        mockMvc.perform(get("/api/skill/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    /* ==================== 辅助 ==================== */

    /** 登录指定账号，返回令牌。 */
    private String login(String username) throws Exception {
        stubRedis();
        MvcResult result = mockMvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"123456\"}"))
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.path("data").path("token").asText();
    }

    /** 发一次保存请求，返回响应体 code；成功时记录技能 id 以便清理。 */
    private int saveSkill(String token, Integer id, String name, int type, String level, int status)
            throws Exception {
        StringBuilder body = new StringBuilder("{");
        if (id != null) {
            body.append("\"id\":").append(id).append(',');
        }
        body.append("\"skillName\":\"").append(name).append("\",")
                .append("\"skillType\":").append(type).append(',')
                .append("\"status\":").append(status);
        if (level != null) {
            body.append(",\"level\":\"").append(level).append('"');
        }
        body.append('}');
        MvcResult result = mockMvc.perform(post("/api/skill/save")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        int code = node.path("code").asInt();
        if (code == 0 && id == null) {
            createdSkillIds.add(node.path("data").asInt());
        }
        return code;
    }

    /** 保存一条技能并返回其 id。 */
    private int saveSkillAndGetId(String token, String name, int type) throws Exception {
        int code = saveSkill(token, null, name, type, null, STATUS_ACTIVE);
        assertEquals(0, code, "保存技能应成功");
        Skill cond = new Skill();
        cond.setSkillName(name);
        cond.setSkillType(type);
        List<Skill> list = skillMapper.selectPage(cond);
        int id = list.get(list.size() - 1).getId();
        createdSkillIds.add(id);
        return id;
    }

    /** 查询技能详情。 */
    private SkillDetailVO detail(String token, int id) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/skill/detail").param("id", String.valueOf(id))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        SkillDetailVO vo = new SkillDetailVO();
        vo.recommends = new java.util.ArrayList<>();
        for (JsonNode item : data.path("recommends")) {
            SkillVO s = new SkillVO();
            s.setId(item.path("id").asInt());
            s.setUserId(item.path("userId").asInt());
            s.setSkillName(item.path("skillName").asText());
            s.setHighComplement(item.path("highComplement").asBoolean());
            vo.recommends.add(s);
        }
        return vo;
    }

    private void confirm(String token, int orderId) throws Exception {
        mockMvc.perform(post("/api/order/confirm").param("id", String.valueOf(orderId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(0));
    }

    private void appoint(String token, int orderId) throws Exception {
        mockMvc.perform(post("/api/order/appoint")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + orderId
                                + ",\"appointTime\":\"2026-12-10 15:00:00\""
                                + ",\"appointPlace\":\"图书馆一楼大厅\"}")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(0));
    }

    private void finish(String token, int orderId) throws Exception {
        mockMvc.perform(post("/api/order/finish").param("id", String.valueOf(orderId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(0));
    }

    private List<CreditLog> creditLogsOf(int orderId, int userId) {
        CreditLog cond = new CreditLog();
        cond.setRefId(orderId);
        cond.setUserId(userId);
        return creditLogMapper.selectPage(cond);
    }

    private Skill skillConditionOf(int userId, int type) {
        Skill cond = new Skill();
        cond.setUserId(userId);
        cond.setSkillType(type);
        return cond;
    }

    private Notify notifyCondition(int userId) {
        Notify cond = new Notify();
        cond.setUserId(userId);
        return cond;
    }

    private void restoreCredit(int userId, Integer score) {
        if (score == null) {
            return;
        }
        User patch = new User();
        patch.setId(userId);
        patch.setCreditScore(score);
        userMapper.updateById(patch);
    }

    /** 测试内部用：技能详情出参的轻量替身（避免依赖 JSON 反序列化）。 */
    private static class SkillDetailVO {
        private List<SkillVO> recommends;
    }

    /** 测试内部用：技能出参的轻量替身。 */
    private static class SkillVO {
        private Integer id;
        private Integer userId;
        private String skillName;
        private Boolean highComplement;

        public Integer getId() {
            return id;
        }

        public void setId(Integer id) {
            this.id = id;
        }

        public Integer getUserId() {
            return userId;
        }

        public void setUserId(Integer userId) {
            this.userId = userId;
        }

        public String getSkillName() {
            return skillName;
        }

        public void setSkillName(String skillName) {
            this.skillName = skillName;
        }

        public Boolean getHighComplement() {
            return highComplement;
        }

        public void setHighComplement(Boolean highComplement) {
            this.highComplement = highComplement;
        }
    }
}
