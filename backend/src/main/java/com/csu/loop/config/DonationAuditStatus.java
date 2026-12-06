package com.csu.loop.config;

import java.util.Arrays;

/**
 * 捐赠审核状态内置枚举。
 *
 * <p>属于系统内置枚举，<b>不建表、不入库</b>，数据库 {@code donation.audit_status}
 * 存的是这里的 {@link #getCode()}。业务代码不写裸数字。</p>
 */
public enum DonationAuditStatus {

    /** 待审核：申请提交后的初始状态 */
    PENDING(0, "待审核"),
    /** 通过：可领取，且已生成捐赠凭证 */
    PASSED(1, "已通过"),
    /** 驳回：物品解锁回在售 */
    REJECTED(2, "已驳回");

    /** 存库用的状态码 */
    private final int code;

    /** 展示用名称 */
    private final String label;

    DonationAuditStatus(int code, String label) {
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
