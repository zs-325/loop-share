package com.csu.loop.config;

import java.util.Arrays;

/**
 * 捐赠领取状态内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，数据库 {@code donation.claim_status}
 * 存的是这里的 {@link #getCode()}。</p>
 */
public enum DonationClaimStatus {

    /** 待领取：审核通过后的初始状态 */
    WAITING(0, "待领取"),
    /** 已领取：由在校学生领取后置位 */
    CLAIMED(1, "已领取");

    /** 存库用的状态码 */
    private final int code;

    /** 展示用名称 */
    private final String label;

    DonationClaimStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** 是否为合法状态码。 */
    public static boolean isValid(Integer code) {
        return code != null && Arrays.stream(values()).anyMatch(e -> e.code == code);
    }
}
