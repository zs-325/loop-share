package com.csu.loop.controller;

import com.csu.loop.common.Result;
import com.csu.loop.dto.OrderAppointDTO;
import com.csu.loop.dto.OrderCloseDTO;
import com.csu.loop.dto.OrderCreateDTO;
import com.csu.loop.service.OrderService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 流转单入口：下单、确认、约定面交、完成、取消、违约。
 *
 * <p>只做参数转发；状态机与物品锁定 / 解锁全在 {@link OrderService}。
 * <b>不在 Controller 里直接改状态</b>。</p>
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * POST /api/order/create：下单。
     *
     * <p>寄售/租赁/借用只传 itemId；交换模式须传 offerItemId。</p>
     *
     * @param dto 下单入参
     * @return 流转单 id
     */
    @PostMapping("/create")
    public Result<Integer> create(@RequestBody OrderCreateDTO dto) {
        return Result.ok(orderService.create(dto));
    }

    /**
     * POST /api/order/confirm：确认（0待确认 → 1已确认）。
     *
     * @param id 流转单 id
     */
    @PostMapping("/confirm")
    public Result<Void> confirm(@RequestParam("id") Integer id) {
        orderService.confirm(id);
        return Result.ok();
    }

    /**
     * POST /api/order/appoint：约定面交（1已确认 → 2待面交）。
     *
     * @param dto 流转单 id 与面交信息
     */
    @PostMapping("/appoint")
    public Result<Void> appoint(@RequestBody OrderAppointDTO dto) {
        orderService.appoint(dto);
        return Result.ok();
    }

    /**
     * POST /api/order/finish：完成（2待面交 → 3已完成）。
     *
     * @param id 流转单 id
     */
    @PostMapping("/finish")
    public Result<Void> finish(@RequestParam("id") Integer id) {
        orderService.finish(id);
        return Result.ok();
    }

    /**
     * POST /api/order/cancel：取消（→4已取消，物品成对解锁）。
     *
     * @param dto 流转单 id 与取消原因
     */
    @PostMapping("/cancel")
    public Result<Void> cancel(@RequestBody OrderCloseDTO dto) {
        orderService.cancel(dto);
        return Result.ok();
    }

    /**
     * POST /api/order/breach：违约（→5已违约，物品成对解锁）。
     *
     * @param dto 流转单 id 与违约原因
     */
    @PostMapping("/breach")
    public Result<Void> breach(@RequestBody OrderCloseDTO dto) {
        orderService.breach(dto);
        return Result.ok();
    }
}
