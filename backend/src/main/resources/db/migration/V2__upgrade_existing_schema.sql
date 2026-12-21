-- V2 upgrade for existing DB (Flyway baseline=V1 skips V1; fresh DB runs V1 then V2)

CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`        VARCHAR(50)  NOT NULL COMMENT '登录名（学号/单位账号/管理员账号）',
  `password`        VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
  `nickname`        VARCHAR(50)  DEFAULT NULL COMMENT '昵称/姓名',
  `phone`           VARCHAR(20)  DEFAULT NULL COMMENT '联系方式',
  `email`           VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `avatar_id`       BIGINT       DEFAULT NULL COMMENT '头像附件 id',
  `user_type`       VARCHAR(20)  NOT NULL COMMENT '用户类型：STUDENT/EMPLOYER/ADMIN',
  `status`          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE/FROZEN',
  `last_login_time` DATETIME     DEFAULT NULL COMMENT '最近登录时间',
  `create_by`       BIGINT       DEFAULT NULL COMMENT '创建人 id',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by`       BIGINT       DEFAULT NULL COMMENT '更新人 id',
  `update_time`     DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`         TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除 0/1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_user_type` (`user_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一账号表';

CREATE TABLE IF NOT EXISTS `sys_role` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code`   VARCHAR(30) NOT NULL COMMENT '角色编码：STUDENT/EMPLOYER/ADMIN',
  `role_name`   VARCHAR(50) NOT NULL COMMENT '角色名称',
  `create_by`   BIGINT      DEFAULT NULL,
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT      DEFAULT NULL,
  `update_time` DATETIME    DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)  NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `id`          BIGINT     NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT     NOT NULL COMMENT '用户 id',
  `role_id`     BIGINT     NOT NULL COMMENT '角色 id',
  `create_by`   BIGINT     DEFAULT NULL,
  `create_time` DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT     DEFAULT NULL,
  `update_time` DATETIME   DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户-角色关联表';

CREATE TABLE IF NOT EXISTS `sys_permission` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `perm_code`   VARCHAR(50) NOT NULL COMMENT '权限点编码，如 job:audit',
  `perm_name`   VARCHAR(50) NOT NULL COMMENT '权限点名称',
  `module`      VARCHAR(50) DEFAULT NULL COMMENT '所属模块',
  `create_by`   BIGINT      DEFAULT NULL,
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT      DEFAULT NULL,
  `update_time` DATETIME    DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)  NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_perm_code` (`perm_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='权限点表';

CREATE TABLE IF NOT EXISTS `sys_role_permission` (
  `id`            BIGINT     NOT NULL AUTO_INCREMENT,
  `role_id`       BIGINT     NOT NULL COMMENT '角色 id',
  `permission_id` BIGINT     NOT NULL COMMENT '权限点 id',
  `create_by`     BIGINT     DEFAULT NULL,
  `create_time`   DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`     BIGINT     DEFAULT NULL,
  `update_time`   DATETIME   DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_perm` (`role_id`, `permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色-权限关联表';

CREATE TABLE IF NOT EXISTS `sys_dict` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `dict_type`   VARCHAR(50) NOT NULL COMMENT '字典类型（状态/岗位类型/结算方式等）',
  `dict_key`    VARCHAR(50) NOT NULL COMMENT '字典键（枚举值）',
  `dict_value`  VARCHAR(100) NOT NULL COMMENT '字典显示值',
  `sort_no`     INT         DEFAULT NULL COMMENT '排序号',
  `create_by`   BIGINT      DEFAULT NULL,
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT      DEFAULT NULL,
  `update_time` DATETIME    DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)  NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_key` (`dict_type`, `dict_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据字典表';

CREATE TABLE IF NOT EXISTS `sys_config` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `config_key`   VARCHAR(50)  NOT NULL COMMENT '参数键',
  `config_value` VARCHAR(200) NOT NULL COMMENT '参数值',
  `description`  VARCHAR(200) DEFAULT NULL COMMENT '说明',
  `create_by`    BIGINT       DEFAULT NULL,
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`    BIGINT       DEFAULT NULL,
  `update_time`  DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`      TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统参数表';

CREATE TABLE IF NOT EXISTS `sys_operation_log` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT       NOT NULL COMMENT '操作人',
  `username`    VARCHAR(50)  DEFAULT NULL COMMENT '操作人账号快照',
  `module`      VARCHAR(50)  DEFAULT NULL COMMENT '模块',
  `action`      VARCHAR(50)  NOT NULL COMMENT '操作动作',
  `biz_id`      BIGINT       DEFAULT NULL COMMENT '业务 id',
  `content`     VARCHAR(500) DEFAULT NULL COMMENT '操作内容',
  `ip`          VARCHAR(50)  DEFAULT NULL COMMENT '请求 IP',
  `create_by`   BIGINT       DEFAULT NULL,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT       DEFAULT NULL,
  `update_time` DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_biz_id` (`biz_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作留痕日志表';

CREATE TABLE IF NOT EXISTS `sys_attachment` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `biz_type`    VARCHAR(30)  NOT NULL COMMENT '业务类型：RESUME/QUALIFICATION/DISPUTE_MATERIAL/ARBITRATION_MATERIAL/SALARY_VOUCHER/MEDIATION_CERT/OTHER',
  `biz_id`      BIGINT       DEFAULT NULL COMMENT '业务 id',
  `file_name`   VARCHAR(200) NOT NULL COMMENT '原始文件名',
  `file_path`   VARCHAR(300) NOT NULL COMMENT '存储路径',
  `file_size`   BIGINT       DEFAULT NULL COMMENT '大小（字节）',
  `file_type`   VARCHAR(50)  DEFAULT NULL COMMENT 'MIME/扩展名',
  `create_by`   BIGINT       DEFAULT NULL,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT       DEFAULT NULL,
  `update_time` DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_biz` (`biz_type`, `biz_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='统一附件表';

CREATE TABLE IF NOT EXISTS `sys_notice` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `title`        VARCHAR(200) NOT NULL COMMENT '标题',
  `content`      TEXT         NOT NULL COMMENT '内容',
  `target_type`  VARCHAR(20)  NOT NULL COMMENT '目标：ALL/STUDENT/EMPLOYER',
  `publisher_id` BIGINT       NOT NULL COMMENT '发布人（管理员）',
  `publish_time` DATETIME     DEFAULT NULL COMMENT '发布时间',
  `status`       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/OFFLINE',
  `create_by`    BIGINT       DEFAULT NULL,
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`    BIGINT       DEFAULT NULL,
  `update_time`  DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`      TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`),
  KEY `idx_publish_time` (`publish_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

CREATE TABLE IF NOT EXISTS `sys_message` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT,
  `receiver_id` BIGINT        NOT NULL COMMENT '接收人',
  `msg_type`    VARCHAR(30)   NOT NULL COMMENT '类型：APPLICATION_REVIEW/CONFIRM_REMIND/ATTENDANCE_REMIND/SALARY/DISPUTE/ARBITRATION/NOTICE/CHAT',
  `title`       VARCHAR(200)  NOT NULL COMMENT '标题',
  `content`     VARCHAR(1000) DEFAULT NULL COMMENT '内容',
  `biz_id`      BIGINT        DEFAULT NULL COMMENT '关联业务 id',
  `is_read`     TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '已读 0/1',
  `channel`     VARCHAR(20)   NOT NULL DEFAULT 'IN_APP' COMMENT '渠道：IN_APP/SMS(占位)',
  `create_by`   BIGINT        DEFAULT NULL,
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT        DEFAULT NULL,
  `update_time` DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_receiver_id` (`receiver_id`),
  KEY `idx_receiver_read` (`receiver_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='站内消息表';

CREATE TABLE IF NOT EXISTS `student_profile` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`           BIGINT       NOT NULL COMMENT '关联 sys_user',
  `student_no`        VARCHAR(30)  NOT NULL COMMENT '学号',
  `name`              VARCHAR(50)  NOT NULL COMMENT '姓名',
  `college`           VARCHAR(100) NOT NULL COMMENT '学院',
  `major`             VARCHAR(100) NOT NULL COMMENT '专业',
  `gender`            VARCHAR(10)  DEFAULT NULL COMMENT '性别',
  `phone`             VARCHAR(20)  DEFAULT NULL COMMENT '联系方式',
  `free_time`         VARCHAR(200) DEFAULT NULL COMMENT '空闲时间',
  `hobbies`           VARCHAR(200) DEFAULT NULL COMMENT '兴趣爱好（逗号分隔标签）',
  `family_info`       VARCHAR(500) DEFAULT NULL COMMENT '家庭情况',
  `reputation_score`  DECIMAL(5,2) NOT NULL DEFAULT 100.00 COMMENT '信誉度分数（冗余）',
  `restriction_reason` VARCHAR(500) DEFAULT NULL COMMENT '限制原因',
  `create_by`         BIGINT       DEFAULT NULL,
  `create_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`         BIGINT       DEFAULT NULL,
  `update_time`       DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`           TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  UNIQUE KEY `uk_student_no` (`student_no`),
  KEY `idx_college_major` (`college`, `major`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生扩展档案表';

CREATE TABLE IF NOT EXISTS `employer_profile` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`           BIGINT       NOT NULL COMMENT '关联 sys_user',
  `unit_name`         VARCHAR(100) NOT NULL COMMENT '单位名称',
  `unit_type`         VARCHAR(20)  NOT NULL COMMENT 'CAMPUS_INTERNAL（校内）/EXTERNAL（校外）',
  `category`          VARCHAR(50)  DEFAULT NULL COMMENT '校内部门名/企业类型',
  `contact_name`      VARCHAR(50)  NOT NULL COMMENT '负责人',
  `contact_phone`     VARCHAR(20)  NOT NULL COMMENT '联系方式',
  `qualification_ids` VARCHAR(200) DEFAULT NULL COMMENT '资质/证明附件 id（逗号分隔）',
  `status`            VARCHAR(20)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/APPROVED/REJECTED/BLACKLISTED',
  `reject_reason`     VARCHAR(500) DEFAULT NULL COMMENT '驳回原因',
  `reputation_level`  VARCHAR(20)  DEFAULT NULL COMMENT '信誉等级：S/A/B/C',
  `reputation_score`  DECIMAL(5,2) NOT NULL DEFAULT 100.00 COMMENT '信誉度分数（冗余）',
  `audit_time`        DATETIME     DEFAULT NULL COMMENT '审核时间',
  `create_by`         BIGINT       DEFAULT NULL,
  `create_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`         BIGINT       DEFAULT NULL,
  `update_time`       DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`           TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  UNIQUE KEY `uk_unit_name` (`unit_name`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='单位扩展档案表';

CREATE TABLE IF NOT EXISTS `work_job_category` (
  `id`            BIGINT      NOT NULL AUTO_INCREMENT,
  `category_name` VARCHAR(50) NOT NULL COMMENT '分类名',
  `sort_no`       INT         DEFAULT NULL COMMENT '排序',
  `create_by`     BIGINT      DEFAULT NULL,
  `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`     BIGINT      DEFAULT NULL,
  `update_time`   DATETIME    DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT(1)  NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`category_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位分类表';

CREATE TABLE IF NOT EXISTS `work_job_position` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT,
  `employer_id`      BIGINT        NOT NULL COMMENT '单位档案 id',
  `category_id`      BIGINT        NOT NULL COMMENT '岗位分类 id（必填，用于推荐）',
  `job_name`         VARCHAR(100)  NOT NULL COMMENT '岗位名称',
  `job_type`         VARCHAR(50)   DEFAULT NULL COMMENT '岗位类型说明',
  `work_content`     TEXT          NOT NULL COMMENT '工作内容',
  `work_location`    VARCHAR(200)  NOT NULL COMMENT '工作地点',
  `work_time_desc`   VARCHAR(200)  NOT NULL COMMENT '工作时间说明',
  `recruit_count`    INT           NOT NULL COMMENT '招聘人数',
  `hired_count`      INT           NOT NULL DEFAULT 0 COMMENT '已录用/占用名额数',
  `salary_standard`  DECIMAL(12,2) NOT NULL COMMENT '工资标准',
  `settlement_type`  VARCHAR(20)   NOT NULL COMMENT '结算方式：HOURLY（按小时）/PER_SHIFT（按次）',
  `requirements`     TEXT          COMMENT '岗位要求',
  `suitable_major`   VARCHAR(200)  DEFAULT NULL COMMENT '适合专业（逗号分隔）',
  `skill_tags`       VARCHAR(200)  DEFAULT NULL COMMENT '技能标签（逗号分隔）',
  `work_intensity`   VARCHAR(20)   DEFAULT NULL COMMENT '工作强度：LOW/MEDIUM/HIGH',
  `env_description`  VARCHAR(500)  DEFAULT NULL COMMENT '工作环境说明',
  `gender_note`      VARCHAR(500)  DEFAULT NULL COMMENT '性别适配客观说明（可选，需审核）',
  `deposit_amount`   DECIMAL(12,2) DEFAULT NULL COMMENT '已缴保证金金额',
  `status`           VARCHAR(20)   NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/PUBLISHED/REJECTED/OFFLINE/CANCELLED',
  `reject_reason`    VARCHAR(500)  DEFAULT NULL COMMENT '驳回/退回原因',
  `version`          INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  `create_by`        BIGINT        DEFAULT NULL,
  `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`        BIGINT        DEFAULT NULL,
  `update_time`      DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`          TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_employer_id` (`employer_id`),
  KEY `idx_category_id` (`category_id`),
  KEY `idx_status` (`status`),
  KEY `idx_job_name` (`job_name`),
  KEY `idx_salary_standard` (`salary_standard`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位表';

CREATE TABLE IF NOT EXISTS `work_job_favorite` (
  `id`          BIGINT     NOT NULL AUTO_INCREMENT,
  `student_id`  BIGINT     NOT NULL COMMENT '学生档案 id',
  `job_id`      BIGINT     NOT NULL COMMENT '岗位 id',
  `create_by`   BIGINT     DEFAULT NULL,
  `create_time` DATETIME   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT     DEFAULT NULL,
  `update_time` DATETIME   DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1) NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_job` (`student_id`, `job_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位收藏表';

CREATE TABLE IF NOT EXISTS `work_job_subscription` (
  `id`            BIGINT      NOT NULL AUTO_INCREMENT,
  `student_id`    BIGINT      NOT NULL COMMENT '学生档案 id',
  `sub_type`      VARCHAR(20) NOT NULL COMMENT 'CATEGORY（岗位类型）/EMPLOYER（单位）',
  `sub_target_id` BIGINT      NOT NULL COMMENT '分类 id 或单位 id',
  `status`        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
  `create_by`     BIGINT      DEFAULT NULL,
  `create_time`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`     BIGINT      DEFAULT NULL,
  `update_time`   DATETIME    DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT(1)  NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_sub` (`student_id`, `sub_type`, `sub_target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订阅表';

CREATE TABLE IF NOT EXISTS `work_application` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `job_id`            BIGINT       NOT NULL COMMENT '岗位 id',
  `student_id`        BIGINT       NOT NULL COMMENT '学生档案 id',
  `resume_id`         BIGINT       DEFAULT NULL COMMENT '简历附件 id',
  `apply_reason`      VARCHAR(500) DEFAULT NULL COMMENT '报名理由',
  `personal_strengths` VARCHAR(500) DEFAULT NULL COMMENT '个人特长',
  `free_time`         VARCHAR(200) DEFAULT NULL COMMENT '报名时空闲时间',
  `status`            VARCHAR(30)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/UNIT_REJECTED/AWAIT_STUDENT_CONFIRM/ACTIVE/CANCELLED/APPEALING',
  `reject_reason`     VARCHAR(500) DEFAULT NULL COMMENT '单位拒绝原因（拒绝必填）',
  `confirm_deadline`  DATETIME     DEFAULT NULL COMMENT '学生确认截止时间',
  `confirm_time`      DATETIME     DEFAULT NULL COMMENT '学生确认/拒绝时间',
  `audit_time`        DATETIME     DEFAULT NULL COMMENT '单位审核时间',
  `version`           INT          NOT NULL DEFAULT 0 COMMENT '乐观锁',
  `active_key`        VARCHAR(64)  GENERATED ALWAYS AS (IF(`deleted` = 0 AND `status` IN ('PENDING_REVIEW','AWAIT_STUDENT_CONFIRM','ACTIVE','APPEALING'), CONCAT(`student_id`,'-',`job_id`), NULL)) STORED COMMENT '进行中的报名唯一键', 
  `create_by`         BIGINT       DEFAULT NULL,
  `create_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`         BIGINT       DEFAULT NULL,
  `update_time`       DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`           TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_job_id` (`job_id`),
  KEY `idx_student_id` (`student_id`),
  KEY `idx_status` (`status`),
  UNIQUE KEY `uk_active_application` (`active_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位报名表';

CREATE TABLE IF NOT EXISTS `work_application_appeal` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT,
  `application_id`   BIGINT       NOT NULL COMMENT '报名 id',
  `student_id`       BIGINT       NOT NULL COMMENT '学生 id',
  `reason`           VARCHAR(500) NOT NULL COMMENT '申诉理由',
  `status`           VARCHAR(20)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/APPROVED/REJECTED',
  `admin_remark`     VARCHAR(500) DEFAULT NULL COMMENT '管理员处理说明',
  `deadline`         DATETIME     DEFAULT NULL COMMENT '申诉截止',
  `create_by`        BIGINT       DEFAULT NULL,
  `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`        BIGINT       DEFAULT NULL,
  `update_time`      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`          TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_application_id` (`application_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='报名申诉表';

CREATE TABLE IF NOT EXISTS `work_employment` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT,
  `application_id`  BIGINT        NOT NULL COMMENT '来源报名 id',
  `job_id`          BIGINT        NOT NULL COMMENT '岗位 id',
  `student_id`      BIGINT        NOT NULL COMMENT '学生档案 id',
  `employer_id`     BIGINT        NOT NULL COMMENT '单位档案 id',
  `salary_standard` DECIMAL(12,2) NOT NULL COMMENT '工资标准快照',
  `settlement_type` VARCHAR(20)   NOT NULL COMMENT '结算方式快照',
  `status`          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/EXIT_PENDING/EXITED/COMPLETED',
  `start_time`      DATETIME      DEFAULT NULL COMMENT '生效时间',
  `end_time`        DATETIME      DEFAULT NULL COMMENT '结束时间',
  `deposit_status`  VARCHAR(20)   DEFAULT NULL COMMENT '保证金状态',
  `create_by`       BIGINT        DEFAULT NULL,
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`       BIGINT        DEFAULT NULL,
  `update_time`     DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_application_id` (`application_id`),
  KEY `idx_student_id` (`student_id`),
  KEY `idx_employer_id` (`employer_id`),
  KEY `idx_job_id` (`job_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='雇佣记录表';

CREATE TABLE IF NOT EXISTS `work_employment_exit` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `employment_id`     BIGINT       NOT NULL COMMENT '雇佣记录 id',
  `student_id`        BIGINT       NOT NULL COMMENT '学生 id',
  `reason`            VARCHAR(500) NOT NULL COMMENT '退出原因',
  `status`            VARCHAR(20)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/APPROVED/REJECTED',
  `audit_by`          BIGINT       DEFAULT NULL COMMENT '审核人（单位或管理员）',
  `audit_time`        DATETIME     DEFAULT NULL COMMENT '审核时间',
  `audit_remark`      VARCHAR(500) DEFAULT NULL COMMENT '审核备注',
  `deadline`          DATETIME     DEFAULT NULL COMMENT '处理截止（3 个工作日）',
  `settlement_cert_id` BIGINT      DEFAULT NULL COMMENT '实际工时结算凭证附件 id',
  `create_by`         BIGINT       DEFAULT NULL,
  `create_time`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`         BIGINT       DEFAULT NULL,
  `update_time`       DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`           TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_employment_id` (`employment_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位退出申请表';

CREATE TABLE IF NOT EXISTS `work_attendance` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `employment_id`   BIGINT       NOT NULL COMMENT '雇佣记录 id',
  `student_id`      BIGINT       NOT NULL COMMENT '学生 id',
  `work_date`       DATE         NOT NULL COMMENT '工作日期',
  `check_in_time`   DATETIME     DEFAULT NULL COMMENT '签到时间',
  `check_out_time`  DATETIME     DEFAULT NULL COMMENT '签退时间',
  `status`          VARCHAR(20)  NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/LATE/EARLY_LEAVE/ABSENT/LEAVE_APPROVED',
  `unit_remark`     VARCHAR(500) DEFAULT NULL COMMENT '单位说明/修正',
  `corrected_by`    BIGINT       DEFAULT NULL COMMENT '修正操作人（留痕）',
  `corrected_time`  DATETIME     DEFAULT NULL COMMENT '修正时间',
  `create_by`       BIGINT       DEFAULT NULL,
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`       BIGINT       DEFAULT NULL,
  `update_time`     DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_date` (`employment_id`, `work_date`),
  KEY `idx_student_id` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='考勤表';

CREATE TABLE IF NOT EXISTS `work_leave_request` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `employment_id`  BIGINT       NOT NULL COMMENT '雇佣记录 id',
  `student_id`     BIGINT       NOT NULL COMMENT '学生 id',
  `leave_type`     VARCHAR(20)  NOT NULL COMMENT 'SICK/PERSONAL/OTHER',
  `reason`         VARCHAR(500) NOT NULL COMMENT '请假原因',
  `start_time`     DATETIME     NOT NULL COMMENT '请假开始',
  `end_time`       DATETIME     NOT NULL COMMENT '请假结束',
  `status`         VARCHAR(20)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/APPROVED/REJECTED',
  `audit_time`     DATETIME     DEFAULT NULL COMMENT '审核时间',
  `create_by`      BIGINT       DEFAULT NULL,
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`      BIGINT       DEFAULT NULL,
  `update_time`    DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`        TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_employment_id` (`employment_id`),
  KEY `idx_student_id` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='请假表';

CREATE TABLE IF NOT EXISTS `work_workhour` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT,
  `employment_id`  BIGINT        NOT NULL COMMENT '雇佣记录 id',
  `student_id`     BIGINT        NOT NULL COMMENT '学生 id',
  `stat_period`    VARCHAR(20)   NOT NULL COMMENT '统计周期：DAY/WEEK/MONTH',
  `period_start`   DATE          NOT NULL COMMENT '周期开始',
  `period_end`     DATE          NOT NULL COMMENT '周期结束',
  `work_hours`     DECIMAL(10,2) NOT NULL COMMENT '工时（小时）',
  `confirm_status` VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/CONFIRMED/DISPUTING',
  `confirmed_by`   BIGINT        DEFAULT NULL COMMENT '确认人（单位）',
  `confirm_time`   DATETIME      DEFAULT NULL COMMENT '确认时间',
  `create_by`      BIGINT        DEFAULT NULL,
  `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`      BIGINT        DEFAULT NULL,
  `update_time`    DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`        TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_emp_period` (`employment_id`, `stat_period`, `period_start`),
  KEY `idx_student_id` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工时记录表';

CREATE TABLE IF NOT EXISTS `work_workhour_appeal` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT,
  `workhour_id`    BIGINT        NOT NULL COMMENT '工时记录 id',
  `student_id`     BIGINT        NOT NULL COMMENT '学生 id',
  `reason`         VARCHAR(500)  NOT NULL COMMENT '申诉理由',
  `expected_hours` DECIMAL(10,2) DEFAULT NULL COMMENT '期望工时',
  `status`         VARCHAR(20)   NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/APPROVED/REJECTED',
  `admin_remark`   VARCHAR(500)  DEFAULT NULL COMMENT '处理说明',
  `create_by`      BIGINT        DEFAULT NULL,
  `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`      BIGINT        DEFAULT NULL,
  `update_time`    DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`        TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_workhour_id` (`workhour_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工时申诉表';

CREATE TABLE IF NOT EXISTS `work_salary_settlement` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT,
  `employment_id`    BIGINT        NOT NULL COMMENT '雇佣记录 id',
  `student_id`       BIGINT        NOT NULL COMMENT '学生 id',
  `employer_id`      BIGINT        NOT NULL COMMENT '单位 id',
  `period_start`     DATE          NOT NULL COMMENT '结算周期开始',
  `period_end`       DATE          NOT NULL COMMENT '结算周期结束',
  `work_hours`       DECIMAL(10,2) NOT NULL COMMENT '确认工时',
  `shift_count`      INT           NOT NULL DEFAULT 0 COMMENT '按班次结算时的班次数',
  `unit_price`       DECIMAL(12,2) NOT NULL COMMENT '单价',
  `gross_amount`     DECIMAL(12,2) NOT NULL COMMENT '应发金额',
  `deduction_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '扣除项合计',
  `net_amount`       DECIMAL(12,2) NOT NULL COMMENT '实发金额',
  `deduction_detail` VARCHAR(500)  DEFAULT NULL COMMENT '扣除项明细',
  `status`           VARCHAR(20)   NOT NULL DEFAULT 'PENDING_SUBMIT' COMMENT 'PENDING_SUBMIT/PENDING_ADMIN_REVIEW/APPROVED/PAID/DISPUTING',
  `voucher_id`       BIGINT        DEFAULT NULL COMMENT '发放凭证附件 id',
  `paid_amount`      DECIMAL(12,2) DEFAULT NULL COMMENT '已累计发放金额（申诉通过重算时抵扣）',
  `pay_time`         DATETIME      DEFAULT NULL COMMENT '实际发放时间',
  `confirm_status`   VARCHAR(20)   NOT NULL DEFAULT 'UNCONFIRMED' COMMENT 'UNCONFIRMED/CONFIRMED/DISPUTING',
  `audit_time`       DATETIME      DEFAULT NULL COMMENT '管理员审核时间',
  `create_by`        BIGINT        DEFAULT NULL,
  `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`        BIGINT        DEFAULT NULL,
  `update_time`      DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`          TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_student_id` (`student_id`),
  KEY `idx_employer_id` (`employer_id`),
  KEY `idx_employment_id` (`employment_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工资结算单表';

CREATE TABLE IF NOT EXISTS `work_salary_appeal` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `settlement_id` BIGINT       NOT NULL COMMENT '结算单 id',
  `student_id`    BIGINT       NOT NULL COMMENT '学生 id',
  `appeal_type`   VARCHAR(20)  NOT NULL COMMENT 'TIMELINESS（及时性）/ACCURACY（准确性）',
  `reason`        VARCHAR(500) NOT NULL COMMENT '申诉理由',
  `status`        VARCHAR(20)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/APPROVED/REJECTED',
  `admin_remark`  VARCHAR(500) DEFAULT NULL COMMENT '处理说明',
  `prev_status`   VARCHAR(20)  DEFAULT NULL COMMENT '申诉前结算单状态（APPROVED/PAID）',
  `create_by`     BIGINT       DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`     BIGINT       DEFAULT NULL,
  `update_time`   DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_settlement_id` (`settlement_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工资申诉表';

CREATE TABLE IF NOT EXISTS `work_deposit_config` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT,
  `reputation_level` VARCHAR(10)  NOT NULL COMMENT '单位信誉等级：S/A/B/C',
  `ratio`            DECIMAL(5,2) NOT NULL COMMENT '比例（如 10.00 = 10%）',
  `status`           VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
  `create_by`        BIGINT       DEFAULT NULL,
  `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`        BIGINT       DEFAULT NULL,
  `update_time`      DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`          TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_level` (`reputation_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='保证金比例配置表';

CREATE TABLE IF NOT EXISTS `work_deposit_record` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT,
  `employer_id` BIGINT        NOT NULL COMMENT '单位 id',
  `job_id`      BIGINT        DEFAULT NULL COMMENT '关联岗位',
  `record_type` VARCHAR(20)   NOT NULL COMMENT 'PAID/RECHARGE/FROZEN/UNFROZEN/DEDUCTED/REFUNDED',
  `amount`      DECIMAL(12,2) NOT NULL COMMENT '金额',
  `balance`           DECIMAL(12,2) NOT NULL COMMENT '操作后可用余额（兼容字段）',
  `available_balance` DECIMAL(12,2) DEFAULT NULL COMMENT '操作后可用余额',
  `frozen_balance`    DECIMAL(12,2) DEFAULT NULL COMMENT '操作后冻结余额',
  `relate_biz`  VARCHAR(50)   DEFAULT NULL COMMENT '关联业务（纠纷 id 等）',
  `operator_id` BIGINT        NOT NULL COMMENT '操作人（管理员/单位）',
  `remark`      VARCHAR(500)  DEFAULT NULL COMMENT '备注',
  `create_by`   BIGINT        DEFAULT NULL,
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`   BIGINT        DEFAULT NULL,
  `update_time` DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`     TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_employer_id` (`employer_id`),
  KEY `idx_job_id` (`job_id`),
  KEY `idx_record_type` (`record_type`),
  UNIQUE KEY `uk_deposit_biz` (`employer_id`, `record_type`, `relate_biz`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='保证金流水表';

CREATE TABLE IF NOT EXISTS `work_reputation_score` (
  `id`           BIGINT        NOT NULL AUTO_INCREMENT,
  `target_type`  VARCHAR(20)   NOT NULL COMMENT 'STUDENT/EMPLOYER',
  `target_id`    BIGINT        NOT NULL COMMENT '学生档案 id 或单位档案 id',
  `score`        DECIMAL(5,2)  NOT NULL COMMENT '变动后信誉分',
  `change_type`  VARCHAR(30)   NOT NULL COMMENT 'INIT/EVALUATION/ARBITRATION_PASS/ADMIN_ADJUST/PENALTY',
  `change_score` DECIMAL(5,2)  NOT NULL COMMENT '变动值（正负）',
  `relate_id`    BIGINT        DEFAULT NULL COMMENT '关联评价/仲裁 id',
  `reason`       VARCHAR(500)  DEFAULT NULL COMMENT '变动原因',
  `create_by`    BIGINT        DEFAULT NULL,
  `create_time`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`    BIGINT        DEFAULT NULL,
  `update_time`  DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`      TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='信誉分变动表';

CREATE TABLE IF NOT EXISTS `work_reputation_evaluation` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `employment_id`      BIGINT       NOT NULL COMMENT '雇佣记录 id',
  `evaluator_type`     VARCHAR(20)  NOT NULL COMMENT 'STUDENT/EMPLOYER（评价方）',
  `evaluator_id`       BIGINT       NOT NULL COMMENT '评价方 id',
  `target_id`          BIGINT       NOT NULL COMMENT '被评价方 id',
  `dim_work_arrange`   TINYINT      DEFAULT NULL COMMENT '工作安排合理性（学生评单位）',
  `dim_salary_timely`  TINYINT      DEFAULT NULL COMMENT '工资发放及时性',
  `dim_environment`    TINYINT      DEFAULT NULL COMMENT '工作环境',
  `dim_communication`  TINYINT      DEFAULT NULL COMMENT '沟通顺畅',
  `dim_attitude`       TINYINT      DEFAULT NULL COMMENT '工作态度（单位评学生）',
  `dim_attendance`     TINYINT      DEFAULT NULL COMMENT '出勤情况',
  `dim_quality`        TINYINT      DEFAULT NULL COMMENT '任务完成质量',
  `content`            VARCHAR(1000) DEFAULT NULL COMMENT '评语',
  `status`             VARCHAR(20)  NOT NULL DEFAULT 'VALID' COMMENT 'VALID/INVALID/UNDER_ARBITRATION',
  `invalid_reason`     VARCHAR(500) DEFAULT NULL COMMENT '无效原因',
  `create_by`          BIGINT       DEFAULT NULL,
  `create_time`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`          BIGINT       DEFAULT NULL,
  `update_time`        DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`            TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_employment_evaluator` (`employment_id`, `evaluator_type`, `evaluator_id`),
  KEY `idx_employment_id` (`employment_id`),
  KEY `idx_target` (`target_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='双向评价表';

CREATE TABLE IF NOT EXISTS `work_arbitration` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `evaluation_id`  BIGINT       NOT NULL COMMENT '被仲裁评价 id',
  `applicant_type` VARCHAR(20)  NOT NULL COMMENT 'STUDENT/EMPLOYER',
  `applicant_id`   BIGINT       NOT NULL COMMENT '申请方 id',
  `reason`         VARCHAR(500) NOT NULL COMMENT '申诉理由',
  `material_ids`   VARCHAR(200) DEFAULT NULL COMMENT '证明材料附件 id',
  `status`         VARCHAR(20)  NOT NULL DEFAULT 'PENDING_REVIEW' COMMENT 'PENDING_REVIEW/APPROVED/REJECTED',
  `admin_remark`   VARCHAR(500) DEFAULT NULL COMMENT '处理说明',
  `audit_time`     DATETIME     DEFAULT NULL COMMENT '审核时间',
  `create_by`      BIGINT       DEFAULT NULL,
  `create_time`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`      BIGINT       DEFAULT NULL,
  `update_time`    DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`        TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_evaluation_id` (`evaluation_id`),
  KEY `idx_status` (`status`),
  KEY `idx_applicant` (`applicant_type`, `applicant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='仲裁申请表';

CREATE TABLE IF NOT EXISTS `work_blacklist` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `target_type`  VARCHAR(20)  NOT NULL COMMENT 'STUDENT/EMPLOYER',
  `target_id`    BIGINT       NOT NULL COMMENT '目标 id',
  `limit_type`   VARCHAR(20)  NOT NULL COMMENT 'APPLICATION（限制报名）/POSTING（限制发岗）/FULL_BLACKLIST（黑名单）',
  `reason`       VARCHAR(500) NOT NULL COMMENT '原因',
  `status`       VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/RELEASED',
  `release_time` DATETIME     DEFAULT NULL COMMENT '解除时间',
  `create_by`    BIGINT       DEFAULT NULL,
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`    BIGINT       DEFAULT NULL,
  `update_time`  DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`      TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`, `target_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='黑名单/限制表';

CREATE TABLE IF NOT EXISTS `work_dispute` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `employment_id`   BIGINT       DEFAULT NULL COMMENT '关联雇佣',
  `initiator_type`  VARCHAR(20)  NOT NULL COMMENT 'STUDENT/EMPLOYER',
  `initiator_id`    BIGINT       NOT NULL COMMENT '发起方 id',
  `dispute_type`    VARCHAR(30)  NOT NULL COMMENT 'WAGE_ARREARS/JOB_MISMATCH/WORK_TIME_ABNORMAL/MALICIOUS_EVAL/OTHER',
  `description`     TEXT         NOT NULL COMMENT '纠纷描述',
  `material_ids`    VARCHAR(200) DEFAULT NULL COMMENT '证明材料附件 id',
  `status`          VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/RESOLVED',
  `party_statement` TEXT         COMMENT '对方说明/材料',
  `mediation_record` TEXT        COMMENT '调解过程与结果',
  `cert_id`         BIGINT       DEFAULT NULL COMMENT '处理凭证附件 id',
  `deposit_frozen`  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否冻结相关保证金',
  `frozen_amount`   DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '本次纠纷冻结的保证金金额',
  `resolution`      VARCHAR(30)  DEFAULT NULL COMMENT '处理结论：DEDUCT/UNFREEZE/REFUND/NORMAL',
  `create_by`       BIGINT       DEFAULT NULL,
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`       BIGINT       DEFAULT NULL,
  `update_time`     DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`         TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_employment_id` (`employment_id`),
  KEY `idx_initiator` (`initiator_type`, `initiator_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='劳动纠纷表';

CREATE TABLE IF NOT EXISTS `work_recommend_pref` (
  `id`                 BIGINT       NOT NULL AUTO_INCREMENT,
  `student_id`         BIGINT       NOT NULL COMMENT '学生档案 id',
  `hobbies`            VARCHAR(200) DEFAULT NULL COMMENT '兴趣爱好标签',
  `expected_job_types` VARCHAR(200) DEFAULT NULL COMMENT '期望岗位类型（分类 id 逗号分隔）',
  `available_time`     VARCHAR(200) DEFAULT NULL COMMENT '可工作时间',
  `recommend_enabled`  TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否开启个性化推荐',
  `create_by`          BIGINT       DEFAULT NULL,
  `create_time`        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`          BIGINT       DEFAULT NULL,
  `update_time`        DATETIME     DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`            TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_student_id` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='推荐偏好表';

CREATE TABLE IF NOT EXISTS `work_chat` (
  `id`             BIGINT        NOT NULL AUTO_INCREMENT,
  `employment_id`  BIGINT        DEFAULT NULL COMMENT '关联雇佣（可空）',
  `application_id` BIGINT        DEFAULT NULL COMMENT '关联报名（可空）',
  `sender_id`      BIGINT        NOT NULL COMMENT '发送方用户 id',
  `receiver_id`    BIGINT        NOT NULL COMMENT '接收方用户 id',
  `content`        VARCHAR(1000) DEFAULT NULL COMMENT '文字内容',
  `attachment_id`  BIGINT        DEFAULT NULL COMMENT '文件附件 id',
  `send_time`      DATETIME      NOT NULL COMMENT '发送时间',
  `is_read`        TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '已读 0/1',
  `create_by`      BIGINT        DEFAULT NULL,
  `create_time`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`      BIGINT        DEFAULT NULL,
  `update_time`    DATETIME      DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `deleted`        TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_pair` (`sender_id`, `receiver_id`),
  KEY `idx_employment_id` (`employment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='在线沟通表';


-- Conditional column/index upgrades (idempotent, non-destructive)
SET @db := DATABASE();

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_application' AND COLUMN_NAME='active_key')=0,
  'ALTER TABLE `work_application` ADD COLUMN `active_key` VARCHAR(64) GENERATED ALWAYS AS (IF(`deleted` = 0 AND `status` IN (''PENDING_REVIEW'',''AWAIT_STUDENT_CONFIRM'',''ACTIVE'',''APPEALING''), CONCAT(`student_id`,''-'',`job_id`), NULL)) STORED COMMENT ''active unique key''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_application' AND INDEX_NAME='uk_active_application')=0,
  'ALTER TABLE `work_application` ADD UNIQUE KEY `uk_active_application` (`active_key`)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_salary_settlement' AND COLUMN_NAME='shift_count')=0,
  'ALTER TABLE `work_salary_settlement` ADD COLUMN `shift_count` INT NOT NULL DEFAULT 0 COMMENT ''shift count''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_salary_settlement' AND COLUMN_NAME='paid_amount')=0,
  'ALTER TABLE `work_salary_settlement` ADD COLUMN `paid_amount` DECIMAL(12,2) DEFAULT NULL COMMENT ''paid amount''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_salary_settlement' AND COLUMN_NAME='pay_time')=0,
  'ALTER TABLE `work_salary_settlement` ADD COLUMN `pay_time` DATETIME DEFAULT NULL COMMENT ''pay time''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_salary_appeal' AND COLUMN_NAME='prev_status')=0,
  'ALTER TABLE `work_salary_appeal` ADD COLUMN `prev_status` VARCHAR(20) DEFAULT NULL COMMENT ''prev status''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_deposit_record' AND COLUMN_NAME='available_balance')=0,
  'ALTER TABLE `work_deposit_record` ADD COLUMN `available_balance` DECIMAL(12,2) DEFAULT NULL COMMENT ''available balance''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_deposit_record' AND COLUMN_NAME='frozen_balance')=0,
  'ALTER TABLE `work_deposit_record` ADD COLUMN `frozen_balance` DECIMAL(12,2) DEFAULT NULL COMMENT ''frozen balance''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_deposit_record' AND INDEX_NAME='uk_deposit_biz')=0,
  'ALTER TABLE `work_deposit_record` ADD UNIQUE KEY `uk_deposit_biz` (`employer_id`,`record_type`,`relate_biz`)', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;

SET @sql := IF((SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=@db AND TABLE_NAME='work_dispute' AND COLUMN_NAME='frozen_amount')=0,
  'ALTER TABLE `work_dispute` ADD COLUMN `frozen_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT ''frozen amount''', 'SELECT 1');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;