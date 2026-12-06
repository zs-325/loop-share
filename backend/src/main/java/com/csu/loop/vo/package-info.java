/**
 * 视图对象（VO, View Object）。
 *
 * <p>用在「出参」：返回给前端的类。它和 Entity 的关键区别是
 * <b>可以裁剪、拼接、格式化字段</b>：</p>
 * <ul>
 *   <li>裁剪：Entity 里有 password、deleted、version 等字段，绝不能返回给前端，
 *       VO 里干脆不声明这些字段；</li>
 *   <li>拼接：列表页需要「发布者昵称 + 是否已收藏」，这些不在同一张表里，
 *       在 VO 里组装好，前端就不用再发一次请求；</li>
 *   <li>格式化：把 status 数字翻译成前端好用的枚举描述。</li>
 * </ul>
 *
 * <p>命名约定：以 VO 结尾，如 UserVO、ItemDetailVO。</p>
 */
package com.csu.loop.vo;
