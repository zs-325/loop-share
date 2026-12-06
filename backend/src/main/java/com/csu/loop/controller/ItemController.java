package com.csu.loop.controller;

import com.csu.loop.common.PageResult;
import com.csu.loop.common.Result;
import com.csu.loop.dto.ItemSaveDTO;
import com.csu.loop.dto.ItemStatusDTO;
import com.csu.loop.query.ItemQuery;
import com.csu.loop.service.ItemService;
import com.csu.loop.vo.ItemVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 闲置物品入口：发布/编辑、上下架、删除、我的发布。
 *
 * <p>只做参数转发；校验、状态机、图片落盘全在 {@link ItemService}。
 * <b>不在 Controller 里直接改 status</b>。</p>
 */
@RestController
@RequestMapping("/api/item")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    /**
     * POST /api/item/save：发布 / 编辑（multipart/form-data）。
     *
     * <p>表单字段绑定到 {@link ItemSaveDTO}，图片用 {@code images} 多文件参数接收。
     * 带 id 编辑、不带新增；返回物品 id。</p>
     *
     * @param dto    表单字段
     * @param images 图片（1~5 张，第一张作封面）
     * @return 物品 id
     */
    @PostMapping("/save")
    public Result<Integer> save(ItemSaveDTO dto,
                                @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        return Result.ok(itemService.save(dto, images));
    }

    /**
     * POST /api/item/changeStatus：上下架。
     *
     * @param dto 物品 id 与目标状态（1 上架 / 4 下架）
     */
    @PostMapping("/changeStatus")
    public Result<Void> changeStatus(@RequestBody ItemStatusDTO dto) {
        itemService.changeStatus(dto);
        return Result.ok();
    }

    /**
     * POST /api/item/delete：逻辑删除（is_deleted=1 并清理图片目录）。
     *
     * @param id 物品 id
     */
    @PostMapping("/delete")
    public Result<Void> delete(@RequestParam("id") Integer id) {
        itemService.delete(id);
        return Result.ok();
    }

    /**
     * GET /api/item/my：我发布的物品，按状态筛选、分页每页 12 条。
     *
     * @param query 状态与页码
     * @return 分页结果
     */
    @GetMapping("/my")
    public Result<PageResult<ItemVO>> my(ItemQuery query) {
        return Result.ok(itemService.my(query));
    }
}
