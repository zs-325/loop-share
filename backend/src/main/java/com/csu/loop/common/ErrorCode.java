package com.csu.loop.common;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 业务错误码常量类。
 *
 * <p>约定：成功一律为 {@code 0}，失败用 4 位数字区分场景，方便前端按码做分支处理。
 * 这里的码用于 HTTP 200 响应体内部的 {@code code} 字段，跟 HTTP 状态码是两回事。
 * 业务代码里<b>禁止写魔法数字</b>，一律引用本类常量。</p>
 *
 * <p>分段：</p>
 * <ul>
 *   <li>1xxx —— 请求与权限类（登录、权限、参数、上传等）；</li>
 *   <li>2xxx —— 业务规则类（状态不允许、重复操作、超出限制等）；</li>
 *   <li>3xxx —— 系统与依赖类（未捕获异常、Redis 等外部依赖故障）。</li>
 * </ul>
 *
 * <p>码值含义与《需求详细设计文档（DDD）》六（三）错误码总表一致。
 * 每个码的默认提示语集中在 {@link #MESSAGES}，业务需要更具体的提示时
 * 用 {@code new BizException(code, "自定义提示")} 覆盖。</p>
 */
public final class ErrorCode {

    /** 工具类，禁止实例化 */
    private ErrorCode() {
    }

    /* ==================== 成功 ==================== */

    /** 成功 */
    public static final int SUCCESS = 0;

    /* ==================== 1xxx 请求与权限 ==================== */

    /** 参数错误（@Valid 校验失败、格式非法、必填项缺失） */
    public static final int PARAM_ERROR = 1001;
    /** 未登录（令牌缺失或已过期） */
    public static final int UNAUTHORIZED = 1002;
    /** 无权限（角色不符或越权访问他人资源） */
    public static final int FORBIDDEN = 1003;
    /** 账号或密码错误（登录失败统一提示，不区分具体原因） */
    public static final int LOGIN_FAILED = 1004;
    /** 账号已停用 */
    public static final int ACCOUNT_DISABLED = 1005;
    /** 校园身份未认证 */
    public static final int NOT_AUTHENTICATED = 1006;

    /* ==================== 2xxx 业务规则 ==================== */

    /** 图片超出数量或大小限制 */
    public static final int IMAGE_LIMIT = 2001;
    /** 价格不合法（≤0 或超出同类均价上限） */
    public static final int PRICE_INVALID = 2002;
    /** 发布数量已达上限 */
    public static final int PUBLISH_LIMIT = 2003;
    /** 物品已被抢先（并发下单，条件更新影响行数为 0） */
    public static final int ITEM_TAKEN = 2004;
    /** 当前状态不允许该操作（越级流转或重复操作） */
    public static final int STATUS_NOT_ALLOWED = 2005;
    /** 技能数量已达上限 */
    public static final int SKILL_LIMIT = 2006;
    /** 不能邀约自己 */
    public static final int CANNOT_INVITE_SELF = 2007;
    /** 物品状态不允许捐赠 */
    public static final int DONATE_NOT_ALLOWED = 2008;
    /** 重复评价 / 重复提交（唯一索引冲突） */
    public static final int DUPLICATE = 2009;
    /** 超过评价期限 */
    public static final int REVIEW_EXPIRED = 2010;
    /** 核销码无效或已使用 */
    public static final int VERIFY_CODE_INVALID = 2011;
    /** 单据已超时关闭 */
    public static final int ORDER_TIMEOUT = 2012;
    /** 原密码错误 */
    public static final int OLD_PASSWORD_ERROR = 2013;
    /** 活动名额已满 */
    public static final int QUOTA_FULL = 2014;
    /** 重复报名 */
    public static final int DUPLICATE_JOIN = 2015;
    /** 租期不合法（超出最长可租期或日期区间非法） */
    public static final int RENT_DAYS_INVALID = 2016;
    /** 归还状态不允许（非租用中或借用中的单据发起归还） */
    public static final int RETURN_NOT_ALLOWED = 2017;
    /** 反馈提交过于频繁 */
    public static final int FEEDBACK_TOO_FREQUENT = 2018;
    /** 物品已被领取 */
    public static final int DONATION_CLAIMED = 2019;
    /** 资源不存在 */
    public static final int NOT_FOUND = 2020;

    /* ==================== 3xxx 系统与依赖 ==================== */

    /** 系统异常（未捕获异常统一兜底） */
    public static final int SYSTEM_ERROR = 3001;
    /** 依赖服务不可用（Redis 等外部依赖异常） */
    public static final int DEPENDENCY_UNAVAILABLE = 3002;

    /** 错误码 -> 默认提示语；不可变，供 {@link #msgOf(int)} 查询 */
    private static final Map<Integer, String> MESSAGES;

    static {
        Map<Integer, String> m = new HashMap<>();
        m.put(SUCCESS, "ok");
        m.put(PARAM_ERROR, "参数错误");
        m.put(UNAUTHORIZED, "未登录或登录已过期");
        m.put(FORBIDDEN, "没有操作权限");
        m.put(LOGIN_FAILED, "账号或密码错误");
        m.put(ACCOUNT_DISABLED, "账号已停用");
        m.put(NOT_AUTHENTICATED, "校园身份未认证");
        m.put(IMAGE_LIMIT, "图片数量或大小超出限制");
        m.put(PRICE_INVALID, "价格不合法");
        m.put(PUBLISH_LIMIT, "发布数量已达上限");
        m.put(ITEM_TAKEN, "物品已被抢先");
        m.put(STATUS_NOT_ALLOWED, "当前状态不允许该操作");
        m.put(SKILL_LIMIT, "技能数量已达上限");
        m.put(CANNOT_INVITE_SELF, "不能邀约自己");
        m.put(DONATE_NOT_ALLOWED, "物品状态不允许捐赠");
        m.put(DUPLICATE, "请勿重复提交");
        m.put(REVIEW_EXPIRED, "已超过评价期限");
        m.put(VERIFY_CODE_INVALID, "核销码无效或已使用");
        m.put(ORDER_TIMEOUT, "单据已超时关闭");
        m.put(OLD_PASSWORD_ERROR, "原密码错误");
        m.put(QUOTA_FULL, "活动名额已满");
        m.put(DUPLICATE_JOIN, "请勿重复报名");
        m.put(RENT_DAYS_INVALID, "租期不合法");
        m.put(RETURN_NOT_ALLOWED, "当前状态不允许归还");
        m.put(FEEDBACK_TOO_FREQUENT, "提交过于频繁，请稍后再试");
        m.put(DONATION_CLAIMED, "物品已被领取");
        m.put(NOT_FOUND, "资源不存在");
        m.put(SYSTEM_ERROR, "系统繁忙，请稍后重试");
        m.put(DEPENDENCY_UNAVAILABLE, "依赖服务暂不可用");
        MESSAGES = Collections.unmodifiableMap(m);
    }

    /**
     * 取错误码对应的默认提示语；未登记的自定义码统一返回「系统繁忙」。
     *
     * @param code 错误码
     * @return 可直接展示给用户的提示语
     */
    public static String msgOf(int code) {
        return MESSAGES.getOrDefault(code, "系统繁忙，请稍后重试");
    }
}
