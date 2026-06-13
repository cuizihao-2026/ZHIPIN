-- 创建数据库
CREATE DATABASE IF NOT EXISTS zhipin DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 使用数据库
USE zhipin;

-- 创建求职者表（包含登录认证和求职者信息）
CREATE TABLE `jobseeker` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `password` varchar(255) NOT NULL COMMENT '密码',
    `phone` varchar(20) NOT NULL COMMENT '手机号',
    `email` varchar(200) DEFAULT NULL COMMENT '邮箱',
    `avatar` text DEFAULT NULL COMMENT '头像URL',
    `nickname` varchar(50) NOT NULL COMMENT '昵称',
    `gender` varchar(20) NOT NULL DEFAULT '未知' COMMENT '性别：未知-男-女',
    `city` varchar(50) NOT NULL DEFAULT '未知' COMMENT '所在城市',
    `bio` varchar(500) DEFAULT NULL COMMENT '个人简介',
    `status` tinyint DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
    `deleted` tinyint DEFAULT '0' COMMENT '逻辑删除：0-未删除，1-已删除',
    `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `phone` (`phone`),
    KEY `idx_phone` (`phone`)
) ENGINE = InnoDB AUTO_INCREMENT = 2 DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '求职者表';

-- 创建企业表（包含登录认证和企业信息）
CREATE TABLE `employer` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '企业ID',
    `password` varchar(255) NOT NULL COMMENT '密码',
    `phone` varchar(20) NOT NULL COMMENT '手机号',
    `email` varchar(200) DEFAULT NULL COMMENT '邮箱',
    `avatar` text DEFAULT NULL COMMENT '联系人头像URL',
    `company_name` varchar(100) NOT NULL COMMENT '企业名称',
    `credit_code` varchar(50) DEFAULT NULL COMMENT '统一社会信用代码',
    `industry` varchar(50) DEFAULT NULL COMMENT '所属行业',
    `scale` varchar(50) DEFAULT NULL COMMENT '企业规模',
    `city` varchar(50) DEFAULT NULL COMMENT '所在城市',
    `address` varchar(200) DEFAULT NULL COMMENT '详细地址',
    `description` text DEFAULT NULL COMMENT '企业简介',
    `contact_name` varchar(50) DEFAULT NULL COMMENT '联系人姓名',
    `contact_position` varchar(50) DEFAULT NULL COMMENT '联系人职位',
    `website` varchar(200) DEFAULT NULL COMMENT '企业官网',
    `logo` text DEFAULT NULL COMMENT '企业 Logo URL',
    `status` tinyint DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
    `deleted` tinyint DEFAULT '0' COMMENT '逻辑删除：0-未删除，1-已删除',
    `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `phone` (`phone`),
    KEY `idx_phone` (`phone`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '企业表';

-- 创建城市表
CREATE TABLE IF NOT EXISTS `city` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '城市ID',
    `name` varchar(50) NOT NULL COMMENT '城市名称',
    `province` varchar(50) DEFAULT NULL COMMENT '所属省份',
    `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序（数字越小越靠前）',
    `status` tinyint DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
    PRIMARY KEY (`id`),
    UNIQUE KEY `name` (`name`),
    KEY `idx_status` (`status`),
    KEY `idx_sort_order` (`sort_order`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '城市表';

-- 创建简历表
CREATE TABLE IF NOT EXISTS `resume` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '简历ID',
    `user_id` bigint NOT NULL COMMENT '用户ID',
    `original_filename` varchar(255) NOT NULL COMMENT '原始文件名',
    `file_url` varchar(500) NOT NULL COMMENT '文件访问URL',
    `file_size` bigint NOT NULL DEFAULT '0' COMMENT '文件大小（字节）',
    `content` mediumtext DEFAULT NULL COMMENT '解析后的纯文本内容',
    `name` varchar(100) DEFAULT NULL COMMENT '姓名',
    `email` varchar(200) DEFAULT NULL COMMENT '邮箱',
    `phone` varchar(20) DEFAULT NULL COMMENT '电话',
    `experience` varchar(50) DEFAULT NULL COMMENT '工作年限',
    `summary` text DEFAULT NULL COMMENT '个人简介',
    `skills` text DEFAULT NULL COMMENT '技能标签（JSON 数组）',
    `status` varchar(20) NOT NULL DEFAULT '已上传' COMMENT '状态：已上传-已解析-解析失败',
    `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '简历表';

-- 创建职位表
CREATE TABLE IF NOT EXISTS `job` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '职位ID',
    `employer_id` bigint NOT NULL COMMENT '发布企业ID',
    `title` varchar(100) NOT NULL COMMENT '职位名称',
    `description` text NOT NULL COMMENT '职位描述',
    `skills` text DEFAULT NULL COMMENT '技能要求（JSON 数组）',
    `experience` varchar(20) DEFAULT NULL COMMENT '经验要求',
    `education` varchar(20) DEFAULT NULL COMMENT '学历要求',
    `salary_min` int DEFAULT NULL COMMENT '最低薪资（K/月）',
    `salary_max` int DEFAULT NULL COMMENT '最高薪资（K/月）',
    `location` varchar(200) DEFAULT NULL COMMENT '工作地点',
    `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-下架，1-上架，2-草稿',
    `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除，1-已删除',
    `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_employer_id` (`employer_id`),
    KEY `idx_status` (`status`),
    KEY `idx_experience` (`experience`),
    KEY `idx_education` (`education`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '职位表';

-- 创建技能表
CREATE TABLE IF NOT EXISTS `skill` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '技能ID',
    `name` varchar(50) NOT NULL COMMENT '技能名称',
    `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序（数字越小越靠前）',
    `status` tinyint DEFAULT '1' COMMENT '状态：0-禁用，1-启用',
    PRIMARY KEY (`id`),
    UNIQUE KEY `name` (`name`),
    KEY `idx_status` (`status`),
    KEY `idx_sort_order` (`sort_order`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '技能表';

-- 创建申请记录表（用于统计趋势）
CREATE TABLE IF NOT EXISTS `application_record` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    `jobseeker_id` bigint NOT NULL COMMENT '求职者ID',
    `job_id` bigint NOT NULL COMMENT '职位ID',
    `employer_id` bigint NOT NULL COMMENT '企业ID',
    `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    PRIMARY KEY (`id`),
    KEY `idx_employer_created` (`employer_id`, `created_at`),
    KEY `idx_jobseeker_id` (`jobseeker_id`),
    KEY `idx_created_at` (`created_at`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '申请记录表（趋势统计用）';

-- 创建投递记录表
CREATE TABLE IF NOT EXISTS `job_application` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '投递记录ID',
    `jobseeker_id` bigint NOT NULL COMMENT '求职者ID',
    `job_id` bigint NOT NULL COMMENT '职位ID',
    `employer_id` bigint NOT NULL COMMENT '企业ID（冗余，方便企业端查询）',
    `resume_id` bigint DEFAULT NULL COMMENT '简历ID',
    `status` tinyint NOT NULL DEFAULT '1' COMMENT '投递状态：1-待查看，2-已查看，3-面试邀请，4-不合适，5-已录用，6-已取消',
    `employer_note` varchar(500) DEFAULT NULL COMMENT '企业备注',
    `interview_time` datetime DEFAULT NULL COMMENT '面试时间',
    `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除，1-已删除',
    `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '投递时间',
    `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `idx_jobseeker_job` (`jobseeker_id`, `job_id`),
    KEY `idx_jobseeker_id` (`jobseeker_id`),
    KEY `idx_employer_id` (`employer_id`),
    KEY `idx_job_id` (`job_id`),
    KEY `idx_status` (`status`),
    KEY `idx_created_at` (`created_at`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '投递记录表';