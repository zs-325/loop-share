package com.csu.loop.dto;

/**
 * 捐赠领取入参。
 */
public class DonationClaimDTO {

    /** 捐赠记录 id（必填，须为已通过审核且待领取的记录） */
    private Integer id;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }
}
