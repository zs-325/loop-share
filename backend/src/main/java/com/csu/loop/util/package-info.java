/**
 * 工具类层。
 *
 * <p>放与业务无关、可复用的静态工具，例如 JwtUtil、SnowflakeIdUtil、
 * DateUtil、UserContext（基于 ThreadLocal 保存当前登录用户）。</p>
 *
 * <p>约定：</p>
 * <ul>
 *   <li>工具类不要交给 Spring 管理，除非它需要读配置（那就做成 @Component）；</li>
 *   <li>私有构造器 + 类声明为 final，防止被实例化或继承；</li>
 *   <li>纯函数、无状态，不在这里访问数据库。</li>
 * </ul>
 */
package com.csu.loop.util;
