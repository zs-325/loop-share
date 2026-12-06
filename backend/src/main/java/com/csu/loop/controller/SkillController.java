package com.csu.loop.controller;

import com.csu.loop.common.PageResult;
import com.csu.loop.common.Result;
import com.csu.loop.dto.SkillAcceptDTO;
import com.csu.loop.dto.SkillInviteDTO;
import com.csu.loop.dto.SkillSaveDTO;
import com.csu.loop.query.SkillQuery;
import com.csu.loop.service.SkillService;
import com.csu.loop.vo.SkillDetailVO;
import com.csu.loop.vo.SkillVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 技能交换入口：发布/编辑、列表、详情（互补推荐）、邀约、接受建单。
 *
 * <p>只做参数转发；校验、互补匹配、建单全在 {@link SkillService}。
 * {@code /api/skill/list} 在登录白名单内，匿名可浏览；其余接口需登录。</p>
 */
@RestController
@RequestMapping("/api/skill")
public class SkillController {

    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    /**
     * POST /api/skill/save：发布 / 编辑技能（带 id 编辑、不带新增，status=0 即关闭）。
     *
     * @param dto 技能入参
     * @return 技能 id
     */
    @PostMapping("/save")
    public Result<Integer> save(@RequestBody SkillSaveDTO dto) {
        return Result.ok(skillService.save(dto));
    }

    /**
     * GET /api/skill/list：技能列表，按名称模糊、类型、熟练度筛选并分页；scope=mine 返回我的技能。
     *
     * @param query 筛选条件与页码
     * @return 分页结果
     */
    @GetMapping("/list")
    public Result<PageResult<SkillVO>> list(SkillQuery query) {
        return Result.ok(skillService.list(query));
    }

    /**
     * GET /api/skill/detail：技能详情 + 互补推荐（高度互补置顶）。
     *
     * @param id 目标技能 id
     * @return 目标技能与互补推荐列表
     */
    @GetMapping("/detail")
    public Result<SkillDetailVO> detail(@RequestParam("id") Integer id) {
        return Result.ok(skillService.detail(id));
    }

    /**
     * POST /api/skill/invite：发起技能互换邀约并通知对方。
     *
     * @param dto 被邀技能 id
     */
    @PostMapping("/invite")
    public Result<Void> invite(@RequestBody SkillInviteDTO dto) {
        skillService.invite(dto);
        return Result.ok();
    }

    /**
     * POST /api/skill/accept：接受邀约，生成技能互换流转单。
     *
     * @param dto 邀约发起人 id 与其被邀技能 id
     * @return 流转单 id
     */
    @PostMapping("/accept")
    public Result<Integer> accept(@RequestBody SkillAcceptDTO dto) {
        return Result.ok(skillService.accept(dto));
    }
}
