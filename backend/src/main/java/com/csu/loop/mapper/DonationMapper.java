package com.csu.loop.mapper;

import com.csu.loop.entity.Donation;
import com.csu.loop.query.DonationQuery;
import com.csu.loop.vo.DonationVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 捐赠记录表（{@code donation}）的数据访问接口。
 *
 * <p>只做单表（联表只读）访问，不写业务判断；SQL 见 resources/mapper/DonationMapper.xml。</p>
 */
public interface DonationMapper {

    /** 按主键查询，查不到返回 null。 */
    Donation selectById(Integer id);

    /** 按条件查询列表；Service 先用 PageHelper.startPage 即为分页查询。 */
    List<Donation> selectPage(Donation condition);

    /** 新增，主键由数据库自增回填到实体 id。 */
    int insert(Donation entity);

    /** 按主键选择性更新，只更新非 null 字段。 */
    int updateById(Donation entity);

    /** 按主键删除。 */
    int deleteById(Integer id);

    /**
     * 审核条件更新：仅当记录仍为待审核（audit_status=0）时写入审核结果，
     * 保证并发下「先到先审」且不重复审核。
     *
     * @param entity 待写入的 id、audit_status、audit_user、audit_time、audit_remark、certificate_no、claim_status
     * @return 影响行数：0 表示已被他人审核或不满足条件
     */
    int updateAudit(Donation entity);

    /**
     * 领取条件更新：仅当记录已通过审核（audit_status=1）且待领取（claim_status=0）时置为已领取，
     * 保证并发领取只有 1 人成功。
     *
     * @param id        捐赠记录 id
     * @param claimerId 领取人 id
     * @param claimTime 领取时间
     * @return 影响行数：0 表示已被他人领取或不满足条件
     */
    int updateClaim(@Param("id") Integer id,
                    @Param("claimerId") Integer claimerId,
                    @Param("claimTime") LocalDateTime claimTime);

    /**
     * 按主键查单条出参（联 item / donor / club 补标题与人名）。
     *
     * @param id 捐赠记录 id
     * @return 出参；查不到返回 null
     */
    DonationVO selectVOById(Integer id);

    /**
     * 按条件分页查出参（联表补标题与人名）。
     *
     * @param query 业务筛选条件（donorId / clubId / auditStatus / claimStatus 由 Service 组装）
     * @return 出参列表
     */
    List<DonationVO> selectPageVO(DonationQuery query);

    /**
     * 某物品是否已有进行中的捐赠（待审核或已通过），用于防重复申请。
     *
     * @param itemId 物品 id
     * @return 进行中记录数
     */
    int countActiveByItem(Integer itemId);

    /**
     * 凭证号是否已存在，用于生成时的唯一性校验（表无唯一索引，靠查询重试保证）。
     *
     * @param certificateNo 凭证号
     * @return 已存在条数
     */
    int countByCertificateNo(String certificateNo);

}
