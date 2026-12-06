-- ======================================================================
--  校园闲置互助流转平台 - 初始化数据脚本 data.sql
--
--  依据：《需求详细设计文档（DDD）》五（五）初始化数据。
--
--  执行方式（Windows 命令行）：
--    mysql --default-character-set=utf8mb4 -u root -p < sql/data.sql
--  前置：先执行 schema.sql 建库建表。
--
--  特性：可重复执行，全部使用 INSERT ... ON DUPLICATE KEY UPDATE，
--        重复执行不报错、不产生重复数据。
--
--  包含：3 类角色账号（admin / club01 / student01）+ 补充社团 club02、
--        6 个一级分类、2 个公益社团账号。
--
--  说明：成色、自提点、技能标签、积分规则四类为系统内置枚举，
--        不建表、不入库，统一在 Java 常量类中维护，故本脚本不含这四类数据。
-- ======================================================================

SET NAMES utf8mb4;

USE `campus_loop`;

-- ----------------------------------------------------------------------
-- 1. 用户账号
--    密码统一为 123456，存 BCrypt 加密结果（对应 Spring Security 的
--    BCryptPasswordEncoder，登录时用 matches("123456", password) 校验）。
--    club01 归属「爱心社」，club02 归属「环保社」，为两个公益社团账号。
--    显式指定 id，保证重复执行幂等。
-- ----------------------------------------------------------------------
INSERT INTO `user` (`id`, `username`, `password`, `real_name`, `role`, `student_no`, `college`,
                    `campus`, `credit_score`, `auth_status`, `status`)
VALUES (1, 'admin', '$2a$10$.yUOeNvdDl21auF/jGvgre1BKc.k6r/eItiwdvrq/nEHFai2msww2', '平台管理员', 'admin', NULL,
        NULL, NULL, 100, 1, 1),
       (2, 'club01', '$2a$10$.yUOeNvdDl21auF/jGvgre1BKc.k6r/eItiwdvrq/nEHFai2msww2', '爱心社', 'club', NULL, NULL,
        '中南大学', 100, 1, 1),
       (3, 'club02', '$2a$10$.yUOeNvdDl21auF/jGvgre1BKc.k6r/eItiwdvrq/nEHFai2msww2', '环保社', 'club', NULL, NULL,
        '中南大学', 100, 1, 1),
       (4, 'student01', '$2a$10$.yUOeNvdDl21auF/jGvgre1BKc.k6r/eItiwdvrq/nEHFai2msww2', '张同学', 'student',
        '8208250001', '计算机学院', '中南大学', 100, 1, 1)
ON DUPLICATE KEY UPDATE `password`   = VALUES(`password`),
                        `real_name`  = VALUES(`real_name`),
                        `role`       = VALUES(`role`),
                        `campus`     = VALUES(`campus`),
                        `credit_score` = VALUES(`credit_score`),
                        `auth_status`  = VALUES(`auth_status`),
                        `status`     = VALUES(`status`);

-- ----------------------------------------------------------------------
-- 2. 一级分类（parent_id=0），共 6 个，与 DDD 五（五）一致
-- ----------------------------------------------------------------------
INSERT INTO `category` (`id`, `category_name`, `parent_id`, `sort_no`, `is_show`)
VALUES (1, '教材资料', 0, 1, 1),
       (2, '数码电子', 0, 2, 1),
       (3, '生活用品', 0, 3, 1),
       (4, '运动器材', 0, 4, 1),
       (5, '服饰鞋包', 0, 5, 1),
       (6, '其他', 0, 6, 1)
ON DUPLICATE KEY UPDATE `category_name` = VALUES(`category_name`),
                        `parent_id`     = VALUES(`parent_id`),
                        `sort_no`       = VALUES(`sort_no`),
                        `is_show`       = VALUES(`is_show`);
