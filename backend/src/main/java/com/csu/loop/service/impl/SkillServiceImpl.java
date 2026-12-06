package com.csu.loop.service.impl;

import com.csu.loop.common.ErrorCode;
import com.csu.loop.common.PageResult;
import com.csu.loop.config.SkillLevel;
import com.csu.loop.config.SkillType;
import com.csu.loop.dto.SkillAcceptDTO;
import com.csu.loop.dto.SkillInviteDTO;
import com.csu.loop.dto.SkillSaveDTO;
import com.csu.loop.entity.Skill;
import com.csu.loop.exception.BizException;
import com.csu.loop.mapper.SkillMapper;
import com.csu.loop.query.SkillQuery;
import com.csu.loop.security.PermissionUtil;
import com.csu.loop.service.NotifyService;
import com.csu.loop.service.OrderService;
import com.csu.loop.service.SkillService;
import com.csu.loop.util.SkillMatcher;
import com.csu.loop.vo.SkillDetailVO;
import com.csu.loop.vo.SkillVO;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 技能交换服务实现。
 *
 * <p>校验、上限判定、互补匹配、邀约与建单全部收敛在这里：Controller 只转发，
 * Mapper 只访问数据；互补匹配统一经 {@link SkillMatcher#normalize(String)} 归一化后比较。</p>
 */
@Service
public class SkillServiceImpl implements SkillService {

    private static final Logger log = LoggerFactory.getLogger(SkillServiceImpl.class);

    /** 同一用户同类（我能提供 / 我需要）有效技能上限 */
    private static final int SKILL_LIMIT_PER_TYPE = 3;

    /** 技能列表每页条数 */
    private static final int SKILL_PAGE_SIZE = 12;

    /** 互补推荐最多返回条数 */
    private static final int RECOMMEND_MAX = 20;

    /** 技能说明长度上限 */
    private static final int DESC_MAX = 500;

    /** 技能名称长度上限（对齐表结构 varchar(50)） */
    private static final int NAME_MAX = 50;

    /** 状态：有效 / 已关闭 */
    private static final int STATUS_ACTIVE = 1;
    private static final int STATUS_CLOSED = 0;

    /** 查询范围：仅本人 */
    private static final String SCOPE_MINE = "mine";

    private final SkillMapper skillMapper;
    private final OrderService orderService;
    private final NotifyService notifyService;

    public SkillServiceImpl(SkillMapper skillMapper,
                            OrderService orderService,
                            NotifyService notifyService) {
        this.skillMapper = skillMapper;
        this.orderService = orderService;
        this.notifyService = notifyService;
    }

    /* ==================== 发布 / 编辑 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer save(SkillSaveDTO dto) {
        // 1. 未认证不可发布（抛 1006）
        PermissionUtil.requireAuthenticated();
        Integer userId = PermissionUtil.currentUserId();

        // 2. 表单校验
        validate(dto);

        boolean edit = dto.getId() != null;
        Integer skillId;
        if (edit) {
            // 编辑：仅本人名下技能可改；status=0 即关闭
            Skill exist = requireOwnedSkill(dto.getId());
            skillId = exist.getId();
            Skill update = buildEntity(dto, userId);
            update.setId(skillId);
            if (dto.getStatus() != null) {
                update.setStatus(dto.getStatus());
            }
            skillMapper.updateById(update);
        } else {
            // 新增：同一用户同类有效技能 <= 3 条
            if (skillMapper.countByUserAndType(userId, dto.getSkillType()) >= SKILL_LIMIT_PER_TYPE) {
                throw new BizException(ErrorCode.SKILL_LIMIT);
            }
            Skill entity = buildEntity(dto, userId);
            entity.setStatus(STATUS_ACTIVE);
            entity.setCreateTime(LocalDateTime.now());
            skillMapper.insert(entity);
            skillId = entity.getId();
        }

        log.info("技能{}成功 skillId={} userId={}", edit ? "编辑" : "发布", skillId, userId);
        return skillId;
    }

    /* ==================== 列表 ==================== */

    @Override
    public PageResult<SkillVO> list(SkillQuery query) {
        Skill condition = new Skill();
        boolean mine = query != null && SCOPE_MINE.equalsIgnoreCase(query.getScope());
        if (mine) {
            // 我的技能：返回本人全部（含已关闭），忽略类型等筛选
            condition.setUserId(PermissionUtil.currentUserId());
            condition.setSkillName(normalizeFilter(query));
        } else {
            condition.setStatus(STATUS_ACTIVE);
            if (query != null) {
                condition.setSkillName(normalizeFilter(query));
                condition.setSkillType(query.getSkillType());
                condition.setLevel(query.getLevel());
            }
        }

        int pageNum = (query != null && query.getPageNum() != null) ? query.getPageNum() : 1;
        PageHelper.startPage(pageNum, SKILL_PAGE_SIZE);
        List<Skill> list = skillMapper.selectPage(condition);
        PageInfo<Skill> pageInfo = new PageInfo<>(list);

        List<SkillVO> vos = new ArrayList<>(list.size());
        for (Skill skill : list) {
            vos.add(toVO(skill, null));
        }
        return new PageResult<>(pageInfo.getTotal(), vos, pageInfo.getPages());
    }

    /* ==================== 详情 + 互补推荐 ==================== */

    @Override
    public SkillDetailVO detail(Integer id) {
        Integer me = PermissionUtil.currentUserId();
        if (id == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "技能 id 不能为空");
        }
        Skill target = skillMapper.selectById(id);
        if (target == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }

        // 我的技能名集合：myNeeds 用于互补判定，mySkillKeys 用于判断目标技能是否已在我名下
        Set<String> myNeeds = new HashSet<>();
        Set<String> mySkillKeys = new HashSet<>();
        Skill mineCond = new Skill();
        mineCond.setUserId(me);
        mineCond.setStatus(STATUS_ACTIVE);
        for (Skill s : skillMapper.selectPage(mineCond)) {
            String key = SkillMatcher.normalize(s.getSkillName());
            if (key.isEmpty()) {
                continue;
            }
            mySkillKeys.add(key);
            if (isNeed(s.getSkillType())) {
                myNeeds.add(key);
            }
        }

        // 互补推荐：他人「我能提供」命中我「我需要」的项标记高度互补并置顶
        Skill othersCond = new Skill();
        othersCond.setStatus(STATUS_ACTIVE);
        List<SkillVO> recommends = new ArrayList<>();
        for (Skill s : skillMapper.selectPage(othersCond)) {
            if (me.equals(s.getUserId())) {
                continue;
            }
            recommends.add(toVO(s, isComplementary(s, myNeeds)));
        }
        recommends.sort(Comparator
                .comparing((SkillVO v) -> Boolean.TRUE.equals(v.getHighComplement()) ? 0 : 1)
                .thenComparing(SkillVO::getCreateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())));
        if (recommends.size() > RECOMMEND_MAX) {
            recommends = new ArrayList<>(recommends.subList(0, RECOMMEND_MAX));
        }

        SkillDetailVO vo = new SkillDetailVO();
        // 目标技能互补标记：其「提供」命中我「需要」，且不是我自己的技能
        String targetKey = SkillMatcher.normalize(target.getSkillName());
        boolean targetComplement = !targetKey.isEmpty()
                && !mySkillKeys.contains(targetKey)
                && isComplementary(target, myNeeds);
        vo.setSkill(toVO(target, targetComplement));
        vo.setRecommends(recommends);
        return vo;
    }

    /* ==================== 邀约 / 接受 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void invite(SkillInviteDTO dto) {
        PermissionUtil.requireAuthenticated();
        Integer me = PermissionUtil.currentUserId();
        if (dto == null || dto.getSkillId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "技能 id 不能为空");
        }
        Skill skill = skillMapper.selectById(dto.getSkillId());
        if (skill == null || !Integer.valueOf(STATUS_ACTIVE).equals(skill.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        // 不能邀约自己发布的技能
        if (me.equals(skill.getUserId())) {
            throw new BizException(ErrorCode.CANNOT_INVITE_SELF);
        }
        notifyService.send(skill.getUserId(), "技能互换邀约",
                "有人想与你交换技能：" + skill.getSkillName() + "，请到技能互助板块查看。",
                NotifyService.TYPE_ORDER);
        log.info("技能邀约已发送 inviter={} skillId={} target={}", me, skill.getId(), skill.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Integer accept(SkillAcceptDTO dto) {
        PermissionUtil.requireAuthenticated();
        Integer me = PermissionUtil.currentUserId();
        if (dto == null || dto.getInviterId() == null || dto.getInviterSkillId() == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "邀约人与被邀技能不能为空");
        }
        // 不能邀约 / 接受自己
        if (me.equals(dto.getInviterId())) {
            throw new BizException(ErrorCode.CANNOT_INVITE_SELF);
        }
        // 被邀技能必须属于邀约发起人
        Skill skill = skillMapper.selectById(dto.getInviterSkillId());
        if (skill == null || !dto.getInviterId().equals(skill.getUserId())) {
            throw new BizException(ErrorCode.NOT_FOUND, "被邀技能不存在或不属于邀约发起人");
        }
        // 生成技能互换流转单：from=邀约发起人，to=接受方（当前用户）
        Integer orderId = orderService.createSkillOrder(
                dto.getInviterId(), me, dto.getAppointTime(), dto.getAppointPlace());
        log.info("接受技能邀约，生成流转单 orderId={} inviter={} acceptor={}", orderId, dto.getInviterId(), me);
        return orderId;
    }

    /* ==================== 内部方法 ==================== */

    /** 校验表单：名称 / 类型 / 熟练度 / 说明长度。 */
    private void validate(SkillSaveDTO dto) {
        if (dto == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "参数不能为空");
        }
        String name = dto.getSkillName() == null ? null : dto.getSkillName().trim();
        if (!StringUtils.hasText(name) || name.length() > NAME_MAX) {
            throw new BizException(ErrorCode.PARAM_ERROR, "技能名称不能为空且不超过 " + NAME_MAX + " 字");
        }
        if (!SkillType.isValid(dto.getSkillType())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "技能类型不合法");
        }
        if (StringUtils.hasText(dto.getLevel()) && !SkillLevel.isValid(dto.getLevel())) {
            throw new BizException(ErrorCode.PARAM_ERROR, "熟练度取值不合法");
        }
        if (dto.getDescription() != null && dto.getDescription().length() > DESC_MAX) {
            throw new BizException(ErrorCode.PARAM_ERROR, "技能说明不能超过 " + DESC_MAX + " 字");
        }
    }

    /** 由 DTO 组装实体（不含 id/status/createTime，由调用方补齐）。 */
    private Skill buildEntity(SkillSaveDTO dto, Integer userId) {
        Skill skill = new Skill();
        skill.setUserId(userId);
        skill.setSkillName(dto.getSkillName().trim());
        skill.setSkillType(dto.getSkillType());
        skill.setLevel(dto.getLevel());
        skill.setDescription(dto.getDescription());
        skill.setExpectSkill(dto.getExpectSkill());
        return skill;
    }

    /** 取本人名下技能；不存在抛 2020，非本人抛 1003。 */
    private Skill requireOwnedSkill(Integer id) {
        if (id == null) {
            throw new BizException(ErrorCode.PARAM_ERROR, "技能 id 不能为空");
        }
        Skill skill = skillMapper.selectById(id);
        if (skill == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        PermissionUtil.checkOwner(skill.getUserId());
        return skill;
    }

    /**
     * 候选技能是否与我高度互补：对方「我能提供」的技能名命中我「我需要」的技能名。
     *
     * <p>与需求口径一致——只判「对方提供 ↔ 我需要」一个方向；匹配前先经
     * {@link SkillMatcher#normalize(String)} 归一化（去空格 + 全角转半角）。</p>
     */
    private boolean isComplementary(Skill candidate, Set<String> myNeeds) {
        if (!isOffer(candidate.getSkillType())) {
            return false;
        }
        String key = SkillMatcher.normalize(candidate.getSkillName());
        return !key.isEmpty() && myNeeds.contains(key);
    }

    private boolean isOffer(Integer skillType) {
        return skillType != null && skillType == SkillType.OFFER.getCode();
    }

    private boolean isNeed(Integer skillType) {
        return skillType != null && skillType == SkillType.NEED.getCode();
    }

    /** 列表筛选用的名称：去掉首尾空白后返回，空串转 null（不参与条件）。 */
    private String normalizeFilter(SkillQuery query) {
        if (query == null || !StringUtils.hasText(query.getSkillName())) {
            return null;
        }
        return query.getSkillName().trim();
    }

    /** 实体转出参；highComplement 为 null 表示非推荐场景。 */
    private SkillVO toVO(Skill skill, Boolean highComplement) {
        SkillVO vo = new SkillVO();
        vo.setId(skill.getId());
        vo.setUserId(skill.getUserId());
        vo.setSkillName(skill.getSkillName());
        vo.setSkillType(skill.getSkillType());
        vo.setLevel(skill.getLevel());
        vo.setDescription(skill.getDescription());
        vo.setExpectSkill(skill.getExpectSkill());
        vo.setStatus(skill.getStatus());
        vo.setCreateTime(skill.getCreateTime());
        vo.setHighComplement(highComplement);
        return vo;
    }
}
