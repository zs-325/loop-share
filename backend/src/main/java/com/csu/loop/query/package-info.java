/**
 * 查询条件对象（Query）。
 *
 * <p>专门承载「列表查询」的筛选参数，避免 Controller 方法出现
 * 一长串 @RequestParam。</p>
 *
 * <p>通常包含三部分：</p>
 * <ul>
 *   <li>业务筛选条件：keyword、categoryId、status 等；</li>
 *   <li>排序：sortField、sortOrder；</li>
 *   <li>分页：pageNum、pageSize（配合 PageHelper 使用）。</li>
 * </ul>
 *
 * <p>命名约定：以 Query 结尾，如 ItemQuery、OrderQuery。</p>
 */
package com.csu.loop.query;
