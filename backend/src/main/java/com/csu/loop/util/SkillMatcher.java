package com.csu.loop.util;

import org.springframework.util.StringUtils;

/**
 * 技能名称归一化工具，供「互补匹配」判定使用。
 *
 * <p>技能名由学生自由填写，同一技能常有不同写法（大小写、全角／半角、多余空格），
 * 直接字符串比较会漏匹配。{@link #normalize(String)} 把名称统一成可比较的形态：</p>
 * <ol>
 *   <li>去除首尾空白；</li>
 *   <li>全角字符转半角（含全角字母、数字、空格）；</li>
 *   <li>删除所有空白字符（含半角/全角空格与制表符）；</li>
 *   <li>转小写。</li>
 * </ol>
 *
 * <p>匹配前双方都过一遍本方法，再比较相等即可。本类是纯静态工具，无状态、不访问数据库。</p>
 */
public final class SkillMatcher {

    /** 全角字符起始码位（'！'）与半角偏移量（全角 = 半角 + 0xFEE0） */
    private static final char FULL_WIDTH_START = '！';
    private static final char FULL_WIDTH_END = '～';
    private static final char FULL_TO_HALF_OFFSET = 0xFEE0;
    /** 全角空格 U+3000，需转成半角空格后再统一删除 */
    private static final char FULL_WIDTH_SPACE = '　';

    private SkillMatcher() {
    }

    /**
     * 归一化技能名称：去首尾空白 + 全角转半角 + 去全部空白 + 转小写。
     *
     * @param raw 原始技能名，null / 空白返回空串
     * @return 归一化后的可比较字符串
     */
    public static String normalize(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String half = toHalfWidth(raw.trim());
        // 删除所有空白字符（半角空格、制表符等）
        StringBuilder sb = new StringBuilder(half.length());
        for (int i = 0; i < half.length(); i++) {
            char c = half.charAt(i);
            if (!Character.isWhitespace(c)) {
                sb.append(c);
            }
        }
        return sb.toString().toLowerCase();
    }

    /**
     * 两个技能名是否等价（归一化后相等），互补匹配用。
     *
     * @param a 技能名 a
     * @param b 技能名 b
     * @return 归一化后非空且相等返回 true
     */
    public static boolean matches(String a, String b) {
        String na = normalize(a);
        return !na.isEmpty() && na.equals(normalize(b));
    }

    /** 全角字符转半角：全角空格与全角可见字符统一转成对应半角。 */
    private static String toHalfWidth(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if (chars[i] == FULL_WIDTH_SPACE) {
                chars[i] = ' ';
            } else if (chars[i] >= FULL_WIDTH_START && chars[i] <= FULL_WIDTH_END) {
                chars[i] = (char) (chars[i] - FULL_TO_HALF_OFFSET);
            }
        }
        return new String(chars);
    }
}
