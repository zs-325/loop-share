package com.csu.loop.service.impl;

import com.csu.loop.config.ItemStatus;
import com.csu.loop.dto.ItemSaveDTO;
import com.csu.loop.dto.ItemStatusDTO;
import com.csu.loop.entity.Item;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.ItemImageMapper;
import com.csu.loop.mapper.ItemMapper;
import com.csu.loop.security.LoginUser;
import com.csu.loop.service.FileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * ItemServiceImpl 校验与状态机分支单元测试。
 *
 * <p>用 mock 的 Mapper 与 FileService，不依赖数据库与 Redis，专测端到端用例
 * 覆盖不到的边界分支：标题长度、图片数量、租赁必填、寄售价格上限与冷启动跳过、
 * 在售上限、状态机合法边与权限、并发条件更新。
 */
class ItemServiceImplTest {

    private final ItemMapper itemMapper = mock(ItemMapper.class);
    private final ItemImageMapper itemImageMapper = mock(ItemImageMapper.class);
    private final FileService fileService = mock(FileService.class);
    private final ItemServiceImpl service =
            new ItemServiceImpl(itemMapper, itemImageMapper, fileService);

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    /** 登录一个已认证的学生（发布允许）。 */
    private void loginStudent() {
        login("student", 1);
    }

    private void login(String role, Integer authStatus) {
        LoginUser user = new LoginUser(4, role, "中南大学", authStatus);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    /** 一张合法的 png 图（内容不校验，FileService 已 mock）。 */
    private List<MultipartFile> images(int n) {
        List<MultipartFile> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new MockMultipartFile("images", "a.png", "image/png", new byte[]{1}));
        }
        return list;
    }

    /** 一个合法的基础 DTO（交换模式），各用例在其上改字段。 */
    private ItemSaveDTO baseDto() {
        ItemSaveDTO dto = new ItemSaveDTO();
        dto.setTitle("九成新教材");
        dto.setCategoryId(1);
        dto.setConditionLevel("轻微使用");
        dto.setTradeMode("exchange");
        return dto;
    }

    /* ==================== 未认证不可发布 ==================== */

    /** 未认证（auth_status=0）→ 1006。 */
    @Test
    void unauthenticatedCannotPublish() {
        login("student", 0);
        BizException e = assertThrows(BizException.class,
                () -> service.save(baseDto(), images(1)));
        assertEquals(1006, e.getCode());
    }

    /* ==================== 标题 / 描述 ==================== */

    @Test
    void titleTooShortRejected() {
        loginStudent();
        ItemSaveDTO dto = baseDto();
        dto.setTitle("短");
        BizException e = assertThrows(BizException.class, () -> service.save(dto, images(1)));
        assertEquals(1001, e.getCode());
    }

    @Test
    void titleTooLongRejected() {
        loginStudent();
        ItemSaveDTO dto = baseDto();
        dto.setTitle("一".repeat(41));
        BizException e = assertThrows(BizException.class, () -> service.save(dto, images(1)));
        assertEquals(1001, e.getCode());
    }

    @Test
    void descriptionTooLongRejected() {
        loginStudent();
        ItemSaveDTO dto = baseDto();
        dto.setDescription("字".repeat(501));
        BizException e = assertThrows(BizException.class, () -> service.save(dto, images(1)));
        assertEquals(1001, e.getCode());
    }

    /* ==================== 图片数量 ==================== */

    @Test
    void noImageRejected() {
        loginStudent();
        BizException e = assertThrows(BizException.class,
                () -> service.save(baseDto(), List.of()));
        assertEquals(2001, e.getCode());
    }

    @Test
    void sixImagesRejected() {
        loginStudent();
        BizException e = assertThrows(BizException.class,
                () -> service.save(baseDto(), images(6)));
        assertEquals(2001, e.getCode());
    }

    /* ==================== 租赁必填 ==================== */

    @Test
    void rentWithoutDailyRentRejected() {
        loginStudent();
        ItemSaveDTO dto = baseDto();
        dto.setTradeMode("rent");
        dto.setMaxRentDays(7);
        BizException e = assertThrows(BizException.class, () -> service.save(dto, images(1)));
        assertEquals(2016, e.getCode());
    }

    @Test
    void rentMaxDaysOver30Rejected() {
        loginStudent();
        ItemSaveDTO dto = baseDto();
        dto.setTradeMode("rent");
        dto.setDailyRent(new BigDecimal("5"));
        dto.setMaxRentDays(31);
        BizException e = assertThrows(BizException.class, () -> service.save(dto, images(1)));
        assertEquals(2016, e.getCode());
    }

    /* ==================== 寄售价格 ==================== */

    @Test
    void consignNonPositivePriceRejected() {
        loginStudent();
        ItemSaveDTO dto = baseDto();
        dto.setTradeMode("consign");
        dto.setPrice(BigDecimal.ZERO);
        BizException e = assertThrows(BizException.class, () -> service.save(dto, images(1)));
        assertEquals(2002, e.getCode());
    }

    /** 样本充足（>=5）且价格超过均价 3 倍 → 2002。 */
    @Test
    void consignPriceOverTripleAvgRejected() {
        loginStudent();
        when(itemMapper.selectAvgPrice(eq(1), isNull())).thenReturn(new BigDecimal("10"));
        when(itemMapper.countByCategory(eq(1), isNull())).thenReturn(8);
        ItemSaveDTO dto = baseDto();
        dto.setTradeMode("consign");
        dto.setPrice(new BigDecimal("31"));
        BizException e = assertThrows(BizException.class, () -> service.save(dto, images(1)));
        assertEquals(2002, e.getCode());
    }

    /** 样本不足（<5）→ 跳过均价上限，仅需价格 > 0。 */
    @Test
    void consignColdStartSkipsAvgLimit() {
        loginStudent();
        when(itemMapper.selectAvgPrice(eq(1), isNull())).thenReturn(new BigDecimal("10"));
        when(itemMapper.countByCategory(eq(1), isNull())).thenReturn(3);
        when(itemMapper.countOnSale(eq(4), isNull())).thenReturn(0);
        when(fileService.saveImage(any(), any())).thenReturn("/upload/202612/4/a.png");
        doAnswer(inv -> {
            ((Item) inv.getArgument(0)).setId(4);
            return 1;
        }).when(itemMapper).insert(any(Item.class));
        ItemSaveDTO dto = baseDto();
        dto.setTradeMode("consign");
        dto.setPrice(new BigDecimal("999"));   // 远超 3 倍，但样本不足应放行
        // 应走到 insert，不抛价格异常
        service.save(dto, images(1));
        verify(itemMapper).insert(any(Item.class));
    }

    /* ==================== 在售上限 ==================== */

    @Test
    void onSaleLimitRejected() {
        loginStudent();
        when(itemMapper.countOnSale(eq(4), isNull())).thenReturn(10);
        BizException e = assertThrows(BizException.class,
                () -> service.save(baseDto(), images(1)));
        assertEquals(2003, e.getCode());
    }

    /* ==================== 发布成功：待审核 ==================== */

    @Test
    void publishSetsPendingStatus() {
        loginStudent();
        when(itemMapper.countOnSale(eq(4), isNull())).thenReturn(0);
        when(fileService.saveImage(any(), any())).thenReturn("/upload/202612/9/a.png");
        doAnswer(inv -> {
            ((Item) inv.getArgument(0)).setId(9);
            return 1;
        }).when(itemMapper).insert(any(Item.class));

        Integer id = service.save(baseDto(), images(2));
        assertEquals(9, id);
        // 新增物必须是待审核(0)且未删除
        verify(itemMapper).insert(org.mockito.ArgumentMatchers.argThat(
                it -> it.getStatus() == ItemStatus.PENDING.getCode() && it.getIsDeleted() == 0));
    }

    /* ==================== 状态机 ==================== */

    /** 非法边（如 3→1）→ 2005。 */
    @Test
    void illegalTransitRejected() {
        loginStudent();
        BizException e = assertThrows(BizException.class,
                () -> service.transit(9, 3, 1));
        assertEquals(2005, e.getCode());
    }

    /** 审核边（0→1）非管理员 → 1003。 */
    @Test
    void auditTransitRequiresAdmin() {
        loginStudent();
        Item item = new Item();
        item.setId(9);
        item.setOwnerId(4);
        item.setStatus(ItemStatus.PENDING.getCode());
        item.setIsDeleted(0);
        when(itemMapper.selectById(9)).thenReturn(item);

        BizException e = assertThrows(BizException.class,
                () -> service.transit(9, 0, 1));
        assertEquals(1003, e.getCode());
        verify(itemMapper, never()).updateStatus(anyInt(), anyInt(), anyInt());
    }

    /** 物主下架（1→4）成功，走条件更新。 */
    @Test
    void ownerOffShelfSucceeds() {
        loginStudent();
        Item item = new Item();
        item.setId(9);
        item.setOwnerId(4);
        item.setStatus(ItemStatus.ON_SALE.getCode());
        item.setIsDeleted(0);
        when(itemMapper.selectById(9)).thenReturn(item);
        when(itemMapper.updateStatus(9, 1, 4)).thenReturn(1);

        service.transit(9, 1, 4);
        verify(itemMapper).updateStatus(9, 1, 4);
    }

    /** 条件更新影响 0 行（状态已被他人改变）→ 2005。 */
    @Test
    void transitConflictRejected() {
        loginStudent();
        Item item = new Item();
        item.setId(9);
        item.setOwnerId(4);
        item.setStatus(ItemStatus.ON_SALE.getCode());
        item.setIsDeleted(0);
        when(itemMapper.selectById(9)).thenReturn(item);
        when(itemMapper.updateStatus(9, 1, 4)).thenReturn(0);

        BizException e = assertThrows(BizException.class,
                () -> service.transit(9, 1, 4));
        assertEquals(2005, e.getCode());
    }

    /* ==================== 上下架入参 ==================== */

    /** changeStatus 目标状态非法（如 2）→ 1001。 */
    @Test
    void changeStatusInvalidTargetRejected() {
        loginStudent();
        ItemStatusDTO dto = new ItemStatusDTO();
        dto.setId(9);
        dto.setTargetStatus(2);
        BizException e = assertThrows(BizException.class,
                () -> service.changeStatus(dto));
        assertEquals(1001, e.getCode());
    }

    /** 逻辑删除：置 is_deleted=1 并清理图片目录。 */
    @Test
    void deleteMarksDeletedAndClearsDir() {
        loginStudent();
        Item item = new Item();
        item.setId(9);
        item.setOwnerId(4);
        item.setIsDeleted(0);
        when(itemMapper.selectById(9)).thenReturn(item);

        service.delete(9);

        verify(itemMapper).updateById(org.mockito.ArgumentMatchers.argThat(
                it -> it.getIsDeleted() == 1 && it.getId() == 9));
        verify(fileService).deleteDir(9L);
    }
}
