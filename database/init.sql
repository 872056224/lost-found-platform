-- ============================================
-- 校园失物招领管理系统 - 数据库初始化脚本
-- MySQL 8.0+
-- ============================================

CREATE DATABASE IF NOT EXISTS `lost_found` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `lost_found`;

-- ============================================
-- 1. 用户表
-- ============================================
CREATE TABLE IF NOT EXISTS `user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`    VARCHAR(20)  NOT NULL COMMENT '用户名',
    `password`    VARCHAR(255) NOT NULL COMMENT '密码（BCrypt）',
    `real_name`   VARCHAR(20)  NOT NULL COMMENT '真实姓名',
    `phone`       VARCHAR(11)  DEFAULT NULL COMMENT '手机号',
    `role`        TINYINT      NOT NULL DEFAULT 0 COMMENT '角色：0普通用户 1管理员',
    `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0正常 1禁用',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ============================================
-- 2. 分类表
-- ============================================
CREATE TABLE IF NOT EXISTS `category` (
    `id`          INT          NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `name`        VARCHAR(20)  NOT NULL COMMENT '分类名称',
    `sort_order`  INT          NOT NULL DEFAULT 0 COMMENT '排序序号',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物品分类表';

INSERT INTO `category` (`name`, `sort_order`) VALUES
('证件卡片', 1), ('电子数码', 2), ('生活用品', 3),
('服饰配件', 4), ('书籍文具', 5), ('其他物品', 6);

-- ============================================
-- 3. 物品表（核心）
-- ============================================
CREATE TABLE IF NOT EXISTS `item` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '物品ID',
    `user_id`         BIGINT       NOT NULL COMMENT '发布者ID',
    `category_id`     INT          NOT NULL COMMENT '分类ID',
    `type`            TINYINT      NOT NULL COMMENT '类型：0失物 1拾物',
    `title`           VARCHAR(50)  NOT NULL COMMENT '物品标题',
    `keywords`        VARCHAR(255) DEFAULT NULL COMMENT '关键词（逗号分隔，用于判重）',
    `description`     TEXT         NOT NULL COMMENT '公开描述（外表特征）',
    `location`        VARCHAR(100) NOT NULL COMMENT '公开地点（大致位置）',
    `item_date`       DATE         NOT NULL COMMENT '物品日期',
    `overview_image`  VARCHAR(500) DEFAULT NULL COMMENT '总览图URL（失物可选、拾物必须）',
    `detail_images`   TEXT         DEFAULT NULL COMMENT '细节图URL列表（JSON数组，仅拾物需要）',
    `secret_location` VARCHAR(200) NOT NULL COMMENT '隐藏地点（精确位置，仅发布者和管理员可见）',
    `secret_time`     DATETIME     NOT NULL COMMENT '隐藏时间（精确时间，仅发布者和管理员可见）',
    `secret_detail`   TEXT         NOT NULL COMMENT '隐藏特征（内部细节，认领/归还核验凭据）',
    `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0待审核 1待认领 2已完成 3已驳回 4已过期',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `expire_time`     DATETIME     NOT NULL COMMENT '过期时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_category_id` (`category_id`),
    KEY `idx_status` (`status`),
    KEY `idx_type_status` (`type`, `status`),
    KEY `idx_status_expire` (`status`, `expire_time`),
    CONSTRAINT `fk_item_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
    CONSTRAINT `fk_item_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='物品表';

-- ============================================
-- 4. 认领/归还申请表（核心）
-- ============================================
CREATE TABLE IF NOT EXISTS `claim` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '申请ID',
    `item_id`         BIGINT       NOT NULL COMMENT '物品ID',
    `user_id`         BIGINT       NOT NULL COMMENT '申请人ID',
    `type`            TINYINT      NOT NULL COMMENT '申请类型：0认领拾物（失主发起） 1归还失物（捡到者发起）',
    `description`     TEXT         DEFAULT NULL COMMENT '非外观描述（type=0认领时必须；type=1归还时可为空）',
    `contact`         VARCHAR(100) NOT NULL COMMENT '联系方式',
    `status`          TINYINT      NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核 1通过 2驳回',
    `audit_remark`    VARCHAR(255) DEFAULT NULL COMMENT '审核备注',
    `auditor_id`      BIGINT       DEFAULT NULL COMMENT '审核人ID',
    `resolution_type` TINYINT      DEFAULT NULL COMMENT '交付方式：0交换联系方式自行商议 1仓库转交',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    `audit_time`      DATETIME     DEFAULT NULL COMMENT '审核时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_item_user` (`item_id`, `user_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_type_status` (`type`, `status`),
    KEY `idx_auditor_id` (`auditor_id`),
    CONSTRAINT `fk_claim_item` FOREIGN KEY (`item_id`) REFERENCES `item` (`id`),
    CONSTRAINT `fk_claim_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='认领/归还申请表';

-- ============================================
-- 5. 公告表
-- ============================================
CREATE TABLE IF NOT EXISTS `notice` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '公告ID',
    `title`        VARCHAR(100) NOT NULL COMMENT '公告标题',
    `content`      TEXT         NOT NULL COMMENT '公告内容',
    `publisher_id` BIGINT       NOT NULL COMMENT '发布者ID',
    `is_top`       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶：0否 1是',
    `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1发布',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_publisher_id` (`publisher_id`),
    CONSTRAINT `fk_notice_user` FOREIGN KEY (`publisher_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

-- ============================================
-- 6. 审核日志表
-- ============================================
CREATE TABLE IF NOT EXISTS `audit_log` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    `item_id`     BIGINT       NOT NULL COMMENT '物品ID',
    `auditor_id`  BIGINT       NOT NULL COMMENT '审核人ID',
    `action`      TINYINT      NOT NULL COMMENT '操作类型：0通过发布 1驳回发布 2下架 3通过认领 4驳回认领 5通过归还 6驳回归还',
    `remark`      VARCHAR(255) DEFAULT NULL COMMENT '审核备注',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_item_id` (`item_id`),
    KEY `idx_auditor_id` (`auditor_id`),
    KEY `idx_action_time` (`action`, `create_time`),
    CONSTRAINT `fk_log_item` FOREIGN KEY (`item_id`) REFERENCES `item` (`id`),
    CONSTRAINT `fk_log_auditor` FOREIGN KEY (`auditor_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审核日志表';

-- ============================================
-- 7. 关键词库表
-- ============================================
CREATE TABLE IF NOT EXISTS `keyword_dict` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `word`        VARCHAR(20)  NOT NULL COMMENT '关键词',
    `category_id` INT          NOT NULL COMMENT '关联分类ID',
    `freq`        INT          NOT NULL DEFAULT 1 COMMENT '出现频次',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后出现时间',
    PRIMARY KEY (`id`),
    KEY `idx_category_id` (`category_id`),
    KEY `idx_word` (`word`),
    CONSTRAINT `fk_kw_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='关键词库表';

-- ============================================
-- 初始数据：管理员账号 admin / admin123
-- ============================================
-- 初始管理员账号：admin / admin123（BCrypt 加密，应用启动时通过 DataInitializer 自动创建）
