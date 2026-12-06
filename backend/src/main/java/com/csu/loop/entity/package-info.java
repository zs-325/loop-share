/**
 * 实体层（Entity）。
 *
 * <p>与数据库表<b>一一对应</b>的类：一个类一张表，一个属性一列。
 * 属性名用驼峰，列名用下划线，MyBatis 打开
 * {@code map-underscore-to-camel-case} 后会自动完成映射。</p>
 *
 * <p>约定：</p>
 * <ul>
 *   <li>这一层只做数据搬运，不放业务逻辑，也不加校验注解；</li>
 *   <li>主键类型用 {@code Integer}，与建表脚本的 {@code int auto_increment} 一致；</li>
 *   <li>createTime / updateTime 这类公共字段，后续可以抽到基类里统一维护。</li>
 * </ul>
 */
package com.csu.loop.entity;
