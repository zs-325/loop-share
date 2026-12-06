package com.csu.loop.dto;

import java.time.LocalDateTime;

/**
 * 接受技能互换邀约入参：接受方据此生成一张技能互换流转单。
 *
 * <p>当约束「不新增表」时，invite 与 accept 之间不落库；accept 由接受方携带
 * 邀约发起人 {@code inviterId} 与其被邀技能 {@code inviterSkillId} 发起，
 * 建单时 {@code fromUserId=inviterId}（邀约发起方）、{@code toUserId=当前用户}（接受方）。</p>
 */
public class SkillAcceptDTO {

    /** 邀约发起人 id（必填，不能是当前用户自己） */
    private Integer inviterId;

    /** 被邀技能 id（必填，须属于 inviterId） */
    private Integer inviterSkillId;

    /** 预约面交时间（可空，确认后由 appoint 补充） */
    private LocalDateTime appointTime;

    /** 预约面交地点（可空，取值同 item.trade_place） */
    private String appointPlace;

    public Integer getInviterId() {
        return inviterId;
    }

    public void setInviterId(Integer inviterId) {
        this.inviterId = inviterId;
    }

    public Integer getInviterSkillId() {
        return inviterSkillId;
    }

    public void setInviterSkillId(Integer inviterSkillId) {
        this.inviterSkillId = inviterSkillId;
    }

    public LocalDateTime getAppointTime() {
        return appointTime;
    }

    public void setAppointTime(LocalDateTime appointTime) {
        this.appointTime = appointTime;
    }

    public String getAppointPlace() {
        return appointPlace;
    }

    public void setAppointPlace(String appointPlace) {
        this.appointPlace = appointPlace;
    }
}
