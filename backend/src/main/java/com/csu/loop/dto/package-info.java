/**
 * 数据传输对象（DTO, Data Transfer Object）。
 *
 * <p>用在「入参」：前端提交上来的 JSON 映射成这一层的类。
 * 比如注册请求 UserRegisterDTO，只包含 username / password / phone，
 * 而不是整个 User 实体 —— 免得前端「顺手」把 role、status 这些字段也传进来，
 * 造成越权修改。</p>
 *
 * <p>校验注解（@NotBlank / @Pattern / @Size 等）加在这一层，
 * Controller 上用 @Valid 触发校验，校验失败由 GlobalExceptionHandler 统一返回。</p>
 *
 * <p>命名约定：以 DTO 结尾，如 ItemPublishDTO、LoginDTO。</p>
 */
package com.csu.loop.dto;
