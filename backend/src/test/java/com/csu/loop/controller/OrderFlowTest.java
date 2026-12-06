package com.csu.loop.controller;

import com.csu.loop.entity.ExchangeOrder;
import com.csu.loop.entity.Item;
import com.csu.loop.mapper.ExchangeOrderMapper;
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
import java.util.List;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 物品流转单的端到端验收测试（真实 MySQL + 内存版 Redis）。
 *
 * <p>覆盖验收点：</p>
 * <ol>
 *   <li>同一物品连点两次只生成一张单；</li>
 *   <li>交换单取消后两件物品都回到在售；</li>
 *   <li>结束路径执行后库里不存在卡在 status=2 的物品；</li>
 *   <li>越级流转返回 2005；</li>
 *   <li>未登录下单返回 1002。</li>
 * </ol>
 *
 * <p>用真实 Mapper 操作数据库（本机 MySQL 已备好 campus_loop）：目标物品挂到演示账号
 * club01(id=2) 名下，换出物品挂到当前登录学生 student01(id=4) 名下，用例结束后物理删除。</p>
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class OrderFlowTest {

    /** 目标物品的持有者（演示账号 club01），确保不等于当前登录学生。 */
    private static final Integer OTHER_OWNER_ID = 2;

    /** 物品状态：在售 / 锁定 / 已完成 */
    private static final int ON_SALE = 1;
    private static final int LOCKED = 2;
    private static final int FINISHED = 3;

    /** 订单状态：待确认 / 已取消 */
    private static final int ORDER_PENDING = 0;
    private static final int ORDER_CANCELED = 4;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ItemMapper itemMapper;

    @Autowired
    private ExchangeOrderMapper orderMapper;

    @MockBean
    private RedisTemplate<String, Object> redisTemplate;

    private final Map<String, Object> store = new ConcurrentHashMap<>();

    /** 本次用例创建的物品 / 订单 id，用例结束物理删除，避免污染演示数据。 */
    private final java.util.Set<Integer> createdItemIds = new java.util.HashSet<>();
    private final java.util.Set<Integer> createdOrderIds = new java.util.HashSet<>();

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
        createdOrderIds.forEach(orderMapper::deleteById);
        createdItemIds.forEach(itemMapper::deleteById);
        createdOrderIds.clear();
        createdItemIds.clear();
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

    /** 直插一件在售物品，返回 itemId。 */
    private int insertItem(int ownerId, String tradeMode) {
        Item item = new Item();
        item.setOwnerId(ownerId);
        item.setTitle("验收用物品" + System.nanoTime());
        item.setCategoryId(1);
        item.setConditionLevel("轻微使用");
        item.setTradeMode(tradeMode);
        item.setPrice(new BigDecimal("9.90"));
        item.setStatus(ON_SALE);
        item.setIsDeleted(0);
        item.setViewCount(0);
        itemMapper.insert(item);
        createdItemIds.add(item.getId());
        return item.getId();
    }

    /** 发一次下单请求，返回响应体里的 code。 */
    private int createOrder(String token, int itemId, Integer offerItemId) throws Exception {
        StringBuilder body = new StringBuilder("{\"itemId\":").append(itemId);
        if (offerItemId != null) {
            body.append(",\"offerItemId\":").append(offerItemId);
        }
        body.append("}");
        MvcResult result = mockMvc.perform(post("/api/order/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        int code = node.path("code").asInt();
        if (code == 0) {
            createdOrderIds.add(node.path("data").asInt());
        }
        return code;
    }

    /** 统计某物品关联的流转单条数。 */
    private int countOrdersOfItem(int itemId) {
        ExchangeOrder cond = new ExchangeOrder();
        cond.setItemId(itemId);
        return orderMapper.selectPage(cond).size();
    }

    /**
     * 验收点 1：寄售物品连点两次，只生成一张单，第二次返回 2004；
     * 物品被锁为 status=2。
     */
    @Test
    void doubleClickCreatesSingleOrder() throws Exception {
        String token = login();
        int itemId = insertItem(OTHER_OWNER_ID, "consign");

        int first = createOrder(token, itemId, null);
        int second = createOrder(token, itemId, null);

        assertEquals(0, first, "首次下单应成功");
        assertEquals(2004, second, "同一物品第二次下单应返回 2004 物品已被抢先");
        assertEquals(1, countOrdersOfItem(itemId), "同一物品只应生成一张单");
        assertEquals(LOCKED, itemMapper.selectById(itemId).getStatus(), "下单后物品应为锁定");
    }

    /**
     * 验收点 2：交换单下单后两件物品都锁定，取消后都回到在售（成对解锁）。
     */
    @Test
    void exchangeCancelUnlocksBothItems() throws Exception {
        String token = login();
        int targetId = insertItem(OTHER_OWNER_ID, "exchange");
        int offerId = insertItem(currentUserId(token), "exchange");

        int code = createOrder(token, targetId, offerId);
        assertEquals(0, code, "交换下单应成功");
        assertEquals(LOCKED, itemMapper.selectById(targetId).getStatus(), "目标物品应锁定");
        assertEquals(LOCKED, itemMapper.selectById(offerId).getStatus(), "换出物品应锁定");

        ExchangeOrder cond = new ExchangeOrder();
        cond.setItemId(targetId);
        int orderId = orderMapper.selectPage(cond).get(0).getId();

        mockMvc.perform(post("/api/order/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + orderId + ",\"closeReason\":\"不换了\"}")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        assertEquals(ON_SALE, itemMapper.selectById(targetId).getStatus(), "取消后目标物品应回到在售");
        assertEquals(ON_SALE, itemMapper.selectById(offerId).getStatus(), "取消后换出物品应回到在售");
        assertEquals(ORDER_CANCELED, orderMapper.selectById(orderId).getOrderStatus(), "订单应为已取消");
    }

    /**
     * 验收点 3：取消 / 违约 / 完成三条结束路径执行后，本单涉及的物品都不残留 status=2。
     */
    @Test
    void noItemStuckAtLocked() throws Exception {
        String token = login();

        // 取消路径：0→4
        int cancelTarget = insertItem(OTHER_OWNER_ID, "consign");
        int cancelOrder = createOrderAndReturnOrderId(token, cancelTarget, null);
        cancel(token, cancelOrder);

        // 违约路径：先确认(0→1)，再违约(1→5)
        int breachTarget = insertItem(OTHER_OWNER_ID, "consign");
        int breachOrder = createOrderAndReturnOrderId(token, breachTarget, null);
        confirm(token, breachOrder);
        breach(token, breachOrder);

        // 完成路径：确认(0→1) → 面交(1→2) → 完成(2→3)
        int finishTarget = insertItem(OTHER_OWNER_ID, "consign");
        int finishOrder = createOrderAndReturnOrderId(token, finishTarget, null);
        confirm(token, finishOrder);
        appoint(token, finishOrder);
        finish(token, finishOrder);

        // 断言：三条链路涉及的物品无一卡在 status=2
        assertEquals(ON_SALE, itemMapper.selectById(cancelTarget).getStatus(), "取消后应在售");
        assertEquals(ON_SALE, itemMapper.selectById(breachTarget).getStatus(), "违约后应在售");
        assertEquals(FINISHED, itemMapper.selectById(finishTarget).getStatus(), "完成后应已完成");
        for (Integer itemId : List.of(cancelTarget, breachTarget, finishTarget)) {
            assertTrue(itemMapper.selectById(itemId).getStatus() != LOCKED,
                    "结束后不应有卡在 status=2 的物品: " + itemId);
        }
    }

    /**
     * 验收点 4：越级流转（待确认单直接完成）返回 2005。
     */
    @Test
    void skipStateReturns2005() throws Exception {
        String token = login();
        int itemId = insertItem(OTHER_OWNER_ID, "consign");
        int orderId = createOrderAndReturnOrderId(token, itemId, null);

        mockMvc.perform(post("/api/order/finish").param("id", String.valueOf(orderId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(2005));

        assertEquals(ORDER_PENDING, orderMapper.selectById(orderId).getOrderStatus(), "越级失败后订单状态应不变");
    }

    /**
     * 验收点 5：未登录下单返回 1002。
     */
    @Test
    void createWithoutTokenReturns1002() throws Exception {
        stubRedis();
        int itemId = insertItem(OTHER_OWNER_ID, "consign");
        int code = createOrder("no-such-token", itemId, null);
        assertEquals(1002, code, "未登录下单应返回 1002");
        assertEquals(ON_SALE, itemMapper.selectById(itemId).getStatus(), "未登录不应锁定物品");
    }

    /* ==================== 辅助 ==================== */

    /** 当前登录学生 student01 在演示数据里固定为 id=4。 */
    private Integer currentUserId(String token) {
        return 4;
    }

    private int createOrderAndReturnOrderId(String token, int itemId, Integer offerItemId) throws Exception {
        int code = createOrder(token, itemId, offerItemId);
        assertEquals(0, code, "下单应成功");
        return lastCreatedOrderId(itemId);
    }

    private int lastCreatedOrderId(int itemId) {
        ExchangeOrder cond = new ExchangeOrder();
        cond.setItemId(itemId);
        List<ExchangeOrder> list = orderMapper.selectPage(cond);
        assertNotNull(list);
        return list.get(list.size() - 1).getId();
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

    private void cancel(String token, int orderId) throws Exception {
        mockMvc.perform(post("/api/order/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + orderId + ",\"closeReason\":\"取消\"}")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(0));
    }

    private void breach(String token, int orderId) throws Exception {
        mockMvc.perform(post("/api/order/breach")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":" + orderId + ",\"closeReason\":\"违约\"}")
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.code").value(0));
    }
}
