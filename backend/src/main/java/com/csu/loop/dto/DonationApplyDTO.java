package com.csu.loop.dto;

/**
 * 捐赠申请入参。
 *
 * <p>物品状态与归属由 Service 从库中读取校验，前端只传物品 id 与接收社团 id，
 * 避免伪造物品状态绕过校验。</p>
 */
public class DonationApplyDTO {

    /** 捐赠物品 id（必填，须为本人名下在售物品） */
    private Integer itemId;

    /** 接收社团用户 id（必填，须为 role=club 的账号，其 user.id 即捐赠记录的 club_id） */
    private Integer clubId;

    public Integer getItemId() {
        return itemId;
    }

    public void setItemId(Integer itemId) {
        this.itemId = itemId;
    }

    public Integer getClubId() {
        return clubId;
    }

    public void setClubId(Integer clubId) {
        this.clubId = clubId;
    }
}
