package com.csu.loop.service;

import com.csu.loop.common.PageResult;
import com.csu.loop.dto.SkillAcceptDTO;
import com.csu.loop.dto.SkillInviteDTO;
import com.csu.loop.dto.SkillSaveDTO;
import com.csu.loop.query.SkillQuery;
import com.csu.loop.vo.SkillDetailVO;
import com.csu.loop.vo.SkillVO;

/**
 * 技能交换服务：发布/编辑、列表筛选、互补推荐、邀约与接受建单。
 *
 * <p>承载全部业务逻辑与事务边界；Controller 只转发。互补匹配统一经
 * {@link com.csu.loop.util.SkillMatcher#normalize(String)} 归一化后比较技能名。</p>
 */
public interface SkillService {

    /**
     * 发布 / 编辑技能（带 id 编辑、不带新增）；{@code status=0} 即关闭。
     *
     * <p>新增时同一用户同类（我能提供 / 我需要）有效技能最多 3 条，超出抛
     * {@link com.csu.loop.common.ErrorCode#SKILL_LIMIT}。</p>
     *
     * @param dto 技能入参
     * @return 技能 id
     */
    Integer save(SkillSaveDTO dto);

    /**
     * 技能列表：按名称模糊、类型、熟练度筛选并分页；{@code scope=mine} 返回本人技能。
     *
     * @param query 筛选条件与页码
     * @return 分页结果
     */
    PageResult<SkillVO> list(SkillQuery query);

    /**
     * 技能详情 + 互补推荐：对方「我能提供」命中我「我需要」（或反之）标记高度互补并置顶。
     *
     * @param id 目标技能 id
     * @return 目标技能与互补推荐列表
     */
    SkillDetailVO detail(Integer id);

    /**
     * 发起技能互换邀约并通知对方；不能邀约自己发布的技能。
     *
     * @param dto 被邀技能 id
     */
    void invite(SkillInviteDTO dto);

    /**
     * 接受邀约：生成一张技能互换流转单（trade_mode=skill，item_id/offer_item_id 为空）。
     *
     * @param dto 邀约发起人 id 与其被邀技能 id
     * @return 流转单 id
     */
    Integer accept(SkillAcceptDTO dto);
}
