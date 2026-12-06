package com.csu.loop.common;

import org.springframework.util.StringUtils;

/**
 * 敏感词过滤常量与判定。
 *
 * <p>发布/编辑物品时，标题与描述需过一遍敏感词校验，命中即拒。</p>
 *
 * <p><b>TODO：词库来源待定</b>——当前 {@link #WORDS} 为空数组，
 * {@link #contains(String)} 恒返回 false，相当于「占位不拦截」。
 * 待词库（配置项 / 词表文件 / 第三方服务）确定后，在此填充或改为从配置读取，
 * 调用方（{@code ItemServiceImpl}）无需改动。</p>
 */
public final class SensitiveWord {

    private SensitiveWord() {
    }

    /**
     * 敏感词表。
     *
     * <p>TODO：暂空。填充时保持小写、去空白，便于与转小写后的文本比对。</p>
     */
    private static final String[] WORDS = {};

    /**
     * 文本是否命中敏感词。
     *
     * @param text 待校验文本，null / 空白直接放行
     * @return 命中任一敏感词返回 true；词表为空时恒 false
     */
    public static boolean contains(String text) {
        if (!StringUtils.hasText(text) || WORDS.length == 0) {
            return false;
        }
        String lower = text.toLowerCase();
        for (String word : WORDS) {
            if (word != null && !word.isEmpty() && lower.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
