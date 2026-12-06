/**
 * 持久层（Mapper / DAO）。
 *
 * <p>每个接口对应一张表的数据库操作，方法名统一为
 * selectById / selectPage / insert / updateById / deleteById。</p>
 *
 * <p>注意：</p>
 * <ul>
 *   <li>接口由启动类上的 @MapperScan("com.csu.loop.mapper") 统一扫描，
 *       不必在每个接口上再写 @Mapper；</li>
 *   <li>SQL 统一写在 resources/mapper/*.xml，接口与 XML 的 namespace 必须一致，
 *       resultMap 显式声明 column -> property，禁止 select *；</li>
 *   <li>Mapper 只负责执行 SQL，业务判断留在 Service 层。</li>
 * </ul>
 */
package com.csu.loop.mapper;
