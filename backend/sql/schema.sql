-- ======================================================================
--  校园闲置互助流转平台 - 建表脚本 schema.sql
--
--  依据：《需求详细设计文档（DDD）》第五章、《需求开发概要设计》第五章、
--        《项目开发文档说明书》二（二）数据库设计。
--
--  执行方式（Windows 命令行）：
--    mysql --default-character-set=utf8mb4 -u root -p < sql/schema.sql
--
--  特性：
--    1. 可重复执行：先 DROP TABLE IF EXISTS 再 CREATE，连跑两遍不报错；
--    2. 库名 campus_loop，字符集 utf8mb4，引擎 InnoDB，共 15 张表；
--    3. 外键仅 item、item_image 保留，其余表用逻辑关联，避免级联误删历史单据；
--       为便于反复重建，脚本首尾关闭/恢复外键检查。
--
--  说明：成色、自提点、技能标签、积分规则四类为系统内置枚举，
--        不建表、不入库，统一在 Java 常量类中维护。
-- ======================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------------------------------------------------
-- 1. 创建数据库
--    utf8mb4 才能存下 emoji；utf8mb4_0900_ai_ci 为 MySQL 8.0 默认排序规则。
-- ----------------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS `campus_loop`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `campus_loop`;

-- ======================================================================
--  一、用户与字典
-- ======================================================================

-- 用户表：三类角色（admin/club/student）统一存放，社团账号以 role=club 区分
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user`
(
    `id`           int          NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `username`     varchar(30)  NOT NULL COMMENT '登录账号，唯一',
    `password`     varchar(100) NOT NULL COMMENT '密码（BCrypt 加密，课程环境可存明文）',
    `real_name`    varchar(50)  DEFAULT NULL COMMENT '真实姓名；社团账号存社团名称',
    `role`         varchar(20)  NOT NULL COMMENT '角色：admin-管理员 club-公益社团 student-学生',
    `student_no`   varchar(20)  DEFAULT NULL COMMENT '学号',
    `college`      varchar(50)  DEFAULT NULL COMMENT '学院',
    `campus`       varchar(30)  DEFAULT NULL COMMENT '所在校区',
    `credit_score` int          DEFAULT 100 COMMENT '诚信积分，初始 100',
    `auth_status`  tinyint      DEFAULT 0 COMMENT '校园认证状态：0未认证 1已认证 2驳回',
    `status`       tinyint      DEFAULT 1 COMMENT '账号状态：1正常 0停用',
    `create_time`  datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_role` (`role`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='系统用户表';

-- 物品分类表：二级分类字典（parent_id=0 为一级分类）
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category`
(
    `id`            int         NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `category_name` varchar(50) NOT NULL COMMENT '分类名称',
    `parent_id`     int         DEFAULT 0 COMMENT '上级分类id，一级分类为 0',
    `sort_no`       int         DEFAULT 0 COMMENT '排序号，越小越靠前',
    `is_show`       tinyint     DEFAULT 1 COMMENT '是否展示：1展示 0隐藏',
    PRIMARY KEY (`id`),
    KEY `idx_parent` (`parent_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='物品分类表';

-- ======================================================================
--  二、物品与图片
-- ======================================================================

-- 闲置物品表：含交换/寄售/租赁/借用四种模式与租赁扩展字段
DROP TABLE IF EXISTS `item`;
CREATE TABLE `item`
(
    `id`              int            NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `owner_id`        int            NOT NULL COMMENT '发布人id',
    `title`           varchar(100)   NOT NULL COMMENT '物品标题',
    `category_id`     int            NOT NULL COMMENT '分类id',
    `condition_level` varchar(20)    DEFAULT NULL COMMENT '成色（内置枚举：全新/几乎全新/轻微使用/明显使用）',
    `trade_mode`      varchar(20)    NOT NULL COMMENT '流转模式：exchange-交换 consign-寄售 rent-租赁 borrow-借用',
    `expect_item`     varchar(100)   DEFAULT NULL COMMENT '期望交换的物品',
    `price`           decimal(10, 2) DEFAULT 0.00 COMMENT '寄售价格，寄售模式使用',
    `daily_rent`      decimal(10, 2) DEFAULT 0.00 COMMENT '日租金，租赁模式使用',
    `max_rent_days`   int            DEFAULT 0 COMMENT '最长可租天数，租赁模式使用',
    `campus`          varchar(30)    DEFAULT NULL COMMENT '所在校区',
    `trade_place`     varchar(50)    DEFAULT NULL COMMENT '建议面交地点（内置枚举：自提点）',
    `description`     varchar(1000)  DEFAULT NULL COMMENT '物品描述',
    `cover_url`       varchar(255)   DEFAULT NULL COMMENT '封面图路径',
    `status`          tinyint        DEFAULT 0 COMMENT '状态：0待审核 1在售 2锁定 3已完成 4已下架',
    `view_count`      int            DEFAULT 0 COMMENT '浏览次数',
    `is_deleted`      tinyint        DEFAULT 0 COMMENT '逻辑删除：0正常 1已删除',
    `create_time`     datetime       DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    `update_time`     datetime       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_owner` (`owner_id`),
    KEY `idx_cate_status` (`category_id`, `status`),
    KEY `idx_campus_status` (`campus`, `status`),
    CONSTRAINT `fk_item_owner` FOREIGN KEY (`owner_id`) REFERENCES `user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='闲置物品表';

-- 物品图片表：一物多图，sort_no=0 为封面；删物品时级联删图
DROP TABLE IF EXISTS `item_image`;
CREATE TABLE `item_image`
(
    `id`          int         NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `item_id`     int         NOT NULL COMMENT '物品id',
    `img_url`     varchar(255) NOT NULL COMMENT '图片路径',
    `sort_no`     int         DEFAULT 0 COMMENT '排序号，0 为封面',
    `create_time` datetime    DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (`id`),
    KEY `idx_item` (`item_id`),
    CONSTRAINT `fk_image_item` FOREIGN KEY (`item_id`) REFERENCES `item` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='物品图片表';

-- ======================================================================
--  三、流转与交易
-- ======================================================================

-- 技能交换表：学生发布「我能提供/我需要」的技能，供互补匹配
DROP TABLE IF EXISTS `skill`;
CREATE TABLE `skill`
(
    `id`           int          NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `user_id`      int          NOT NULL COMMENT '发布人id',
    `skill_name`   varchar(50)  NOT NULL COMMENT '技能名称（内置技能标签枚举）',
    `skill_type`   tinyint      NOT NULL COMMENT '技能类型：1我能提供 2我需要',
    `level`        varchar(20)  DEFAULT NULL COMMENT '熟练程度：入门/熟练/精通',
    `description`  varchar(500) DEFAULT NULL COMMENT '技能说明',
    `expect_skill` varchar(100) DEFAULT NULL COMMENT '期望交换的技能',
    `status`       tinyint      DEFAULT 1 COMMENT '状态：1有效 0已关闭',
    `create_time`  datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (`id`),
    KEY `idx_skill_user` (`user_id`),
    KEY `idx_skill_name` (`skill_name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='技能交换表';

-- 流转单表：交换、寄售、租赁、借用、技能互换五类单据共用一张表
DROP TABLE IF EXISTS `exchange_order`;
CREATE TABLE `exchange_order`
(
    `id`            int            NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `order_no`      varchar(32)    NOT NULL COMMENT '流转单号（yyyyMMdd+6位随机数）',
    `item_id`       int            DEFAULT NULL COMMENT '目标物品id，技能互换模式下为空',
    `from_user_id`  int            NOT NULL COMMENT '发起方id',
    `to_user_id`    int            NOT NULL COMMENT '物品所有者id',
    `trade_mode`    varchar(20)    NOT NULL COMMENT '流转模式：exchange/consign/rent/borrow/skill',
    `offer_item_id` int            DEFAULT NULL COMMENT '交换模式下换出的物品id',
    `order_status`  tinyint        DEFAULT 0 COMMENT '状态：0待确认 1已确认 2待面交 3已完成 4已取消 5已违约 6租用中 7归还中 8已归还',
    `rent_days`     int            DEFAULT NULL COMMENT '租期天数，租赁模式使用',
    `rent_total`    decimal(10, 2) DEFAULT NULL COMMENT '租金合计，租赁模式使用',
    `damage_fee`    decimal(10, 2) DEFAULT NULL COMMENT '损坏赔偿金额，归还时记录',
    `appoint_time`  datetime       DEFAULT NULL COMMENT '预约面交时间',
    `appoint_place` varchar(50)    DEFAULT NULL COMMENT '预约面交地点',
    `verify_code`   varchar(64)    DEFAULT NULL COMMENT '核销码，前端据此渲染二维码',
    `finish_time`   datetime       DEFAULT NULL COMMENT '完成时间',
    `close_reason`  varchar(255)   DEFAULT NULL COMMENT '取消或违约原因',
    `create_time`   datetime       DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   datetime       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_item_status` (`item_id`, `order_status`),
    KEY `idx_from_user` (`from_user_id`),
    KEY `idx_to_user` (`to_user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='流转单表';

-- 捐赠记录表：捐—审—公示—领取闭环；含领取登记扩展字段
DROP TABLE IF EXISTS `donation`;
CREATE TABLE `donation`
(
    `id`             int          NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `item_id`        int          NOT NULL COMMENT '捐赠物品id',
    `donor_id`       int          NOT NULL COMMENT '捐赠人id',
    `club_id`        int          NOT NULL COMMENT '接收社团用户id',
    `audit_status`   tinyint      DEFAULT 0 COMMENT '审核状态：0待审核 1通过 2驳回',
    `audit_user`     varchar(30)  DEFAULT NULL COMMENT '审核人账号',
    `audit_time`     datetime     DEFAULT NULL COMMENT '审核时间',
    `audit_remark`   varchar(255) DEFAULT NULL COMMENT '审核意见',
    `certificate_no` varchar(32)  DEFAULT NULL COMMENT '捐赠凭证编号（CSU+年月+6位流水）',
    `claim_status`   tinyint      DEFAULT 0 COMMENT '领取状态：0待领取 1已领取',
    `claimer_id`     int          DEFAULT NULL COMMENT '领取人id',
    `claim_time`     datetime     DEFAULT NULL COMMENT '领取时间',
    `create_time`    datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    `update_time`    datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_donation_club` (`club_id`),
    KEY `idx_donation_item` (`item_id`),
    KEY `idx_donation_claim` (`claim_status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='捐赠记录表';

-- ======================================================================
--  四、信用与消息
-- ======================================================================

-- 诚信积分流水表：只追加，每条流水带 ref_id 回指业务单
DROP TABLE IF EXISTS `credit_log`;
CREATE TABLE `credit_log`
(
    `id`           int         NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `user_id`      int         NOT NULL COMMENT '用户id',
    `change_value` int         NOT NULL COMMENT '变动值，正加负减',
    `reason_type`  varchar(30) DEFAULT NULL COMMENT '积分规则：publish/finish/good_review/no_show/report_valid/donation/rent_finish/timeout',
    `ref_id`       int         DEFAULT NULL COMMENT '关联业务单号',
    `remark`       varchar(255) DEFAULT NULL COMMENT '变动说明',
    `create_time`  datetime    DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (`id`),
    KEY `idx_credit_user` (`user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='诚信积分流水表';

-- 履约评价表：双向评价，order_id+from_user_id 唯一防重复评价
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review`
(
    `id`           int          NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `order_id`     int          NOT NULL COMMENT '流转单id',
    `from_user_id` int          NOT NULL COMMENT '评价人id',
    `to_user_id`   int          NOT NULL COMMENT '被评价人id',
    `score`        tinyint      DEFAULT 5 COMMENT '评分：1-5',
    `content`      varchar(500) DEFAULT NULL COMMENT '评价内容',
    `tags`         varchar(255) DEFAULT NULL COMMENT '评价标签，逗号分隔',
    `create_time`  datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_from` (`order_id`, `from_user_id`),
    KEY `idx_review_to` (`to_user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='履约评价表';

-- 站内通知表：承载流转、审核、积分、系统四类消息
DROP TABLE IF EXISTS `notify`;
CREATE TABLE `notify`
(
    `id`          int          NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `user_id`     int          NOT NULL COMMENT '接收人id',
    `title`       varchar(100) NOT NULL COMMENT '通知标题',
    `content`     varchar(500) DEFAULT NULL COMMENT '通知正文',
    `notify_type` varchar(30)  DEFAULT NULL COMMENT '消息类型：order-流转 audit-审核 credit-积分 system-系统',
    `is_read`     tinyint      DEFAULT 0 COMMENT '是否已读：0未读 1已读',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    PRIMARY KEY (`id`),
    KEY `idx_notify_user` (`user_id`, `is_read`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='站内通知表';

-- ======================================================================
--  五、治理与审计
-- ======================================================================

-- 举报表：兼作问题反馈（report_type 增加功能异常/审核异议/改进建议）
DROP TABLE IF EXISTS `report`;
CREATE TABLE `report`
(
    `id`             int          NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `item_id`        int          DEFAULT NULL COMMENT '被举报物品id，问题反馈时为空',
    `reporter_id`    int          NOT NULL COMMENT '提交人id',
    `report_type`    varchar(30)  DEFAULT NULL COMMENT '类型：举报类/功能异常/审核异议/账号申诉/改进建议',
    `report_content` varchar(500) DEFAULT NULL COMMENT '举报或反馈内容',
    `handle_status`  tinyint      DEFAULT 0 COMMENT '处理状态：0待处理 1已处置 2已关闭/驳回',
    `handle_user`    varchar(30)  DEFAULT NULL COMMENT '处置人账号',
    `handle_time`    datetime     DEFAULT NULL COMMENT '处置时间',
    `create_time`    datetime     DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    PRIMARY KEY (`id`),
    KEY `idx_report_status` (`handle_status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='举报与反馈表';

-- 操作日志表：关键操作审计，只追加，不可删除
DROP TABLE IF EXISTS `oper_log`;
CREATE TABLE `oper_log`
(
    `id`         int         NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `user_id`    int         DEFAULT NULL COMMENT '操作人id',
    `user_name`  varchar(30) DEFAULT NULL COMMENT '操作账号',
    `role`       varchar(20) DEFAULT NULL COMMENT '操作角色',
    `oper_type`  varchar(50) DEFAULT NULL COMMENT '操作类型',
    `oper_desc`  varchar(255) DEFAULT NULL COMMENT '操作描述',
    `oper_time`  datetime    DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    `ip_address` varchar(50) DEFAULT NULL COMMENT '客户端ip',
    PRIMARY KEY (`id`),
    KEY `idx_log_time` (`oper_time`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='操作审计日志';

-- ======================================================================
--  六、统计与活动
-- ======================================================================

-- 统计日表：按「日期 × 校区」预聚合，只追加；campus=ALL 表示汇总
DROP TABLE IF EXISTS `stat_daily`;
CREATE TABLE `stat_daily`
(
    `id`                int         NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `stat_date`         date        NOT NULL COMMENT '统计日期',
    `campus`            varchar(30) DEFAULT 'ALL' COMMENT '校区，ALL 表示汇总',
    `publish_count`     int         DEFAULT 0 COMMENT '当日发布量',
    `order_count`       int         DEFAULT 0 COMMENT '当日流转单数',
    `finish_count`      int         DEFAULT 0 COMMENT '当日完成数',
    `donation_count`    int         DEFAULT 0 COMMENT '当日捐赠数',
    `no_show_count`     int         DEFAULT 0 COMMENT '当日违约数',
    `active_user_count` int         DEFAULT 0 COMMENT '当日活跃用户数',
    `create_time`       datetime    DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_date_campus` (`stat_date`, `campus`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='运营统计日表';

-- 活动表：换物集市与主题活动，管理员或社团发布，名额 Redis+Lua 原子扣减
DROP TABLE IF EXISTS `activity`;
CREATE TABLE `activity`
(
    `id`           int            NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `title`        varchar(100)   NOT NULL COMMENT '活动标题',
    `content`      varchar(1000)  DEFAULT NULL COMMENT '活动介绍',
    `cover_url`    varchar(255)   DEFAULT NULL COMMENT '活动封面图路径',
    `start_time`   datetime       NOT NULL COMMENT '活动开始时间',
    `end_time`     datetime       NOT NULL COMMENT '活动结束时间',
    `place`        varchar(50)    DEFAULT NULL COMMENT '活动地点（内置自提点枚举或自定义）',
    `campus`       varchar(30)    DEFAULT NULL COMMENT '所在校区',
    `category_id`  int            DEFAULT 0 COMMENT '可参与物品分类id，0 表示不限',
    `quota`        int            NOT NULL DEFAULT 0 COMMENT '报名名额上限',
    `join_count`   int            NOT NULL DEFAULT 0 COMMENT '已报名人数',
    `item_count`   int            NOT NULL DEFAULT 0 COMMENT '参与物品数，结束后汇总',
    `deal_count`   int            NOT NULL DEFAULT 0 COMMENT '成交数，结束后汇总',
    `publisher_id` int            NOT NULL COMMENT '发布人id（管理员或社团）',
    `status`       tinyint        NOT NULL DEFAULT 0 COMMENT '状态：0未开始 1进行中 2已结束',
    `create_time`  datetime       DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  datetime       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_activity_time` (`start_time`, `end_time`),
    KEY `idx_activity_publisher` (`publisher_id`),
    KEY `idx_activity_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='换物集市与主题活动表';

-- 活动报名表：同一活动同一用户只能报名一次
DROP TABLE IF EXISTS `activity_join`;
CREATE TABLE `activity_join`
(
    `id`          int      NOT NULL AUTO_INCREMENT COMMENT '主键自增',
    `activity_id` int      NOT NULL COMMENT '活动id',
    `user_id`     int      NOT NULL COMMENT '报名用户id',
    `join_time`   datetime DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_activity_user` (`activity_id`, `user_id`),
    KEY `idx_activity_user` (`user_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='活动报名表';

SET FOREIGN_KEY_CHECKS = 1;
