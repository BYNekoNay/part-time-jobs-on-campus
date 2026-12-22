-- =====================================================================
-- 高校勤工助学管理系统 seed.sql（演示/种子数据）
-- 版本：V1.4 ｜ 日期：2026-12 ｜ 对应文档：《数据库表清单》
-- V1.4：考勤/工时/工资/请假日期改为相对 CURDATE()（D-2/D-1 已确认并入已结算周期，D 当天待确认），
--       任意日期向空库导入后与工时页默认今天、工资趋势近 8 周窗口对齐
-- V1.3：保证金种子改为公式可复算金额，补 RECHARGE 初始充值，流水方向与代码语义一致
-- 用法：应用启动时 Flyway 自动建表（V1/V2）；再执行本脚本（也可执行 docs/sql/schema.sql 后执行），全部使用固定 id 保证演示可复现
-- 【重导须知】本脚本为固定主键的普通 INSERT，非幂等：同一库二次导入必主键冲突。
--   刷新演示基线（相对日期/24h 确认截止）须先重建空库再导入，步骤见 README「重置演示数据」；
--   直接对已导入的库重复执行本脚本会报错中止，属预期行为，不会损坏已有数据。
--
-- 【演示账号】（统一演示口令：Campus@2026，下方为真实可登录的 BCrypt 密文；生产环境请勿导入）
--   管理员  ：admin / 系统管理员
--   学生    ：stu01（张明）/ stu02（李华）/ stu03（王芳）
--   单位    ：lib01（校图书馆）/ lab01（物理实验室）/ corp01（华晨科技）/ office01（创新创业学院办公室·待审核）
-- 密文对应明文 Campus@2026，可直接登录演示；如需更换口令请重新生成 BCrypt 密文
-- =====================================================================

USE `work_study`;
SET NAMES utf8mb4;

-- 演示用 BCrypt 密文（明文：Campus@2026）

-- ---------------------------------------------------------------------
-- 1. 账号与角色
-- ---------------------------------------------------------------------
INSERT INTO `sys_user` (`id`,`username`,`password`,`nickname`,`phone`,`user_type`,`status`) VALUES
(1,'admin','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','系统管理员','13900000000','ADMIN','ACTIVE'),
(2,'stu01','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','张明','13800000001','STUDENT','ACTIVE'),
(3,'stu02','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','李华','13800000002','STUDENT','ACTIVE'),
(4,'stu03','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','王芳','13800000003','STUDENT','ACTIVE'),
(5,'lib01','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','校图书馆','13900000001','EMPLOYER','ACTIVE'),
(6,'lab01','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','物理实验室','13900000002','EMPLOYER','ACTIVE'),
(7,'corp01','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','华晨科技','13900000003','EMPLOYER','ACTIVE'),
(8,'office01','$2a$10$pdkswmvppOPi.faEt/1EnuWtj6ir71pPh0FsFjnNEeGYwXDbLNfFC','创新创业学院办公室','13900000004','EMPLOYER','ACTIVE');

INSERT INTO `sys_role` (`id`,`role_code`,`role_name`) VALUES
(1,'STUDENT','学生'),
(2,'EMPLOYER','雇佣单位'),
(3,'ADMIN','学校管理员');

INSERT INTO `sys_user_role` (`id`,`user_id`,`role_id`) VALUES
(1,1,3),
(2,2,1),(3,3,1),(4,4,1),
(5,5,2),(6,6,2),(7,7,2),(8,8,2);

-- ---------------------------------------------------------------------
-- 2. 权限点（对应《详细设计说明书》§4.1，管理端按钮级）
-- ---------------------------------------------------------------------
INSERT INTO `sys_permission` (`id`,`perm_code`,`perm_name`,`module`) VALUES
(1,'job:view','查看岗位','岗位'),
(2,'job:publish','发布岗位','岗位'),
(3,'job:edit','修改岗位','岗位'),
(4,'job:offline','下架岗位','岗位'),
(5,'job:audit','审核岗位','岗位'),
(6,'application:submit','提交报名','报名'),
(7,'application:cancel','撤销报名','报名'),
(8,'application:confirm','确认录用','报名'),
(9,'application:review','审核报名','报名'),
(10,'application:batch-review','批量审核报名','报名'),
(11,'application:appeal','报名申诉','报名'),
(12,'attendance:check-in','考勤签到','考勤'),
(13,'attendance:manage','考勤管理','考勤'),
(14,'workhour:confirm','工时确认','工时'),
(15,'salary:create','生成工资结算','工资'),
(16,'salary:submit','提交工资审核','工资'),
(17,'salary:pay-voucher','工资发放凭证','工资'),
(18,'salary:audit','工资审核','工资'),
(19,'deposit:manage','保证金管理','保证金'),
(20,'evaluation:create','信誉评价','信誉'),
(21,'arbitration:apply','提交仲裁','信誉'),
(22,'arbitration:audit','仲裁审核','信誉'),
(23,'dispute:apply','发起纠纷','纠纷'),
(24,'dispute:handle','纠纷处理','纠纷'),
(25,'notice:publish','发布公告','通知');

-- 角色-权限映射
INSERT INTO `sys_role_permission` (`role_id`,`permission_id`) VALUES
-- 管理员：全部
(3,1),(3,2),(3,3),(3,4),(3,5),(3,6),(3,7),(3,8),(3,9),(3,10),(3,11),(3,12),(3,13),(3,14),(3,15),(3,16),(3,17),(3,18),(3,19),(3,20),(3,21),(3,22),(3,23),(3,24),(3,25),
-- 学生
(1,1),(1,6),(1,7),(1,8),(1,11),(1,12),(1,20),(1,21),(1,23),
-- 单位
(2,1),(2,2),(2,3),(2,4),(2,9),(2,10),(2,13),(2,14),(2,15),(2,16),(2,17),(2,19),(2,20),(2,21),(2,23);

-- ---------------------------------------------------------------------
-- 3. 系统参数与字典
-- ---------------------------------------------------------------------
INSERT INTO `sys_config` (`config_key`,`config_value`,`description`) VALUES
('confirm_timeout_hours','24','学生录用确认超时时间（小时），超时自动释放名额'),
('identity_audit_workdays','5','单位身份审核时限（工作日）'),
('job_audit_workdays','3','岗位审核时限（工作日）'),
('exit_audit_workdays','3','退出申请处理时限（工作日）'),
('appeal_deadline_days','7','报名申诉截止期限（天）');

INSERT INTO `sys_dict` (`dict_type`,`dict_key`,`dict_value`,`sort_no`) VALUES
('application_status','PENDING_REVIEW','待审核',1),
('application_status','UNIT_REJECTED','单位已拒绝',3),
('application_status','AWAIT_STUDENT_CONFIRM','待学生确认',4),
('application_status','ACTIVE','已生效',5),
('application_status','CANCELLED','已取消',6),
('application_status','APPEALING','申诉中',7),
('employment_status','ACTIVE','生效中',1),
('employment_status','EXIT_PENDING','退出申请中',2),
('employment_status','EXITED','已退出',3),
('employment_status','COMPLETED','已结束',4),
('salary_status','PENDING_SUBMIT','待提交',1),
('salary_status','PENDING_ADMIN_REVIEW','待管理员审核',2),
('salary_status','APPROVED','已审核待发放',3),
('salary_status','PAID','已发放',4),
('salary_status','DISPUTING','申诉中',5),
('settlement_type','HOURLY','按小时',1),
('settlement_type','PER_SHIFT','按次',2);

-- ---------------------------------------------------------------------
-- 4. 档案
-- ---------------------------------------------------------------------
INSERT INTO `student_profile` (`id`,`user_id`,`student_no`,`name`,`college`,`major`,`gender`,`phone`,`free_time`,`hobbies`,`family_info`,`reputation_score`) VALUES
(1,2,'20230001','张明','计算机学院','软件工程','男','13800000001','周一至周五 18:00-21:00','编程,阅读,羽毛球','一般家庭',100.00),
(2,3,'20230002','李华','文学院','汉语言文学','女','13800000002','周二、周四下午','阅读,写作','一般家庭',100.00),
(3,4,'20230003','王芳','物理学院','物理学','女','13800000003','周三、周五晚上','实验,研究','一般家庭',100.00);

INSERT INTO `employer_profile` (`id`,`user_id`,`unit_name`,`unit_type`,`category`,`contact_name`,`contact_phone`,`status`,`reputation_level`,`reputation_score`,`audit_time`) VALUES
(1,5,'校图书馆','CAMPUS_INTERNAL','图书馆','陈馆长','13900000001','APPROVED','S',100.00,NOW()),
(2,6,'物理实验室','CAMPUS_INTERNAL','物理学院','刘老师','13900000002','APPROVED','S',100.00,NOW()),
(3,7,'华晨科技有限公司','EXTERNAL','校外企业','赵经理','13900000003','APPROVED','S',100.00,NOW()),
(4,8,'创新创业学院办公室','CAMPUS_INTERNAL','学生事务中心','王老师','13900000004','PENDING_REVIEW',NULL,100.00,NULL);

-- ---------------------------------------------------------------------
-- 5. 岗位
-- ---------------------------------------------------------------------
INSERT INTO `work_job_category` (`id`,`category_name`,`sort_no`) VALUES
(1,'图书馆助理',1),(2,'办公室助理',2),(3,'实验室助理',3),(4,'校园服务',4),(5,'企业兼职',5);

INSERT INTO `work_job_position`
(`id`,`employer_id`,`category_id`,`job_name`,`job_type`,`work_content`,`work_location`,`work_time_desc`,`recruit_count`,`hired_count`,`salary_standard`,`settlement_type`,`requirements`,`suitable_major`,`skill_tags`,`work_intensity`,`env_description`,`deposit_amount`,`status`,`version`) VALUES
(1,1,1,'图书馆图书整理助理','图书管理','图书上架、整理、借阅协助','校图书馆一层','每周一至周五 18:00-20:00',3,1,20.00,'HOURLY','认真负责，服从安排','不限','整理,细心','LOW','安静整洁',3.00,'PUBLISHED',0),
(2,1,2,'办公室文员助理','行政文员','文件整理、通知拟稿、会务协助','行政楼 301','每周二、周四下午 14:00-17:00',2,0,22.00,'HOURLY','熟练使用 Office，文字功底好','文秘,汉语言文学','Office,写作','MEDIUM','办公环境',2.20,'PUBLISHED',0),
(3,2,3,'实验室设备维护助理','实验辅助','设备登记、日常维护、耗材管理','物理实验楼 205','每周三、周五晚上 19:00-21:00',2,0,25.00,'HOURLY','物理相关专业优先，细心','物理学,电子','实验,设备','MEDIUM','实验室',2.50,'PUBLISHED',0),
(4,2,4,'校园活动志愿者','活动服务','活动布置、签到引导、秩序维护','校园活动中心','活动当天 08:00-17:00（按次）',5,0,80.00,'PER_SHIFT','沟通能力强，有责任心','不限','沟通,服务','MEDIUM','户外/室内结合',20.00,'PENDING_REVIEW',0),
(5,3,5,'企业数据录入兼职','数据录入','客户数据录入与核对','华晨科技办公区（校门口）','每周六、周日 09:00-12:00',5,0,18.00,'HOURLY','打字速度快，认真仔细','不限','录入,Excel','MEDIUM','办公环境',4.50,'PUBLISHED',0);

-- 收藏与订阅
INSERT INTO `work_job_favorite` (`student_id`,`job_id`) VALUES (1,3);
INSERT INTO `work_job_subscription` (`student_id`,`sub_type`,`sub_target_id`,`status`) VALUES (1,'CATEGORY',1,'ACTIVE');

-- ---------------------------------------------------------------------
-- 6. 报名与雇佣（覆盖各状态，供演示）
-- ---------------------------------------------------------------------
INSERT INTO `work_application`
(`id`,`job_id`,`student_id`,`apply_reason`,`personal_strengths`,`free_time`,`status`,`confirm_deadline`,`confirm_time`,`audit_time`,`version`) VALUES
(1,1,1,'希望利用课余时间勤工助学','细心耐心，喜欢阅读','周一至周五 18:00-21:00','ACTIVE',NOW(),NOW(),NOW(),0),
(2,2,2,'希望锻炼办公能力','写作功底好，熟悉 Office','周二、周四下午','AWAIT_STUDENT_CONFIRM',DATE_ADD(NOW(), INTERVAL 24 HOUR),NULL,NOW(),0),
(3,3,3,'对实验室工作感兴趣','物理学专业，动手能力强','周三、周五晚上','PENDING_REVIEW',NULL,NULL,NULL,0),
(4,5,2,'希望获得企业实习经验','打字速度快','周六、周日','APPEALING',NULL,NULL,NOW(),0),
(5,1,3,'兼职补贴生活开销','认真负责','周三、周五晚上','CANCELLED',NULL,NULL,NULL,0);

INSERT INTO `work_application_appeal` (`application_id`,`student_id`,`reason`,`status`,`deadline`) VALUES
(4,2,'单位以"名额已满"拒绝，但岗位仍显示在招，申请复核','PENDING_REVIEW',DATE_ADD(NOW(), INTERVAL 7 DAY));

INSERT INTO `work_employment` (`id`,`application_id`,`job_id`,`student_id`,`employer_id`,`salary_standard`,`settlement_type`,`status`,`start_time`,`deposit_status`) VALUES
(1,1,1,1,1,20.00,'HOURLY','ACTIVE',TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '18:00:00'),'PAID');

-- ---------------------------------------------------------------------
-- 7. 考勤 / 请假 / 工时
-- 口径：日期全部相对 CURDATE()（D=导入当天），与报名截止 NOW() 同一时间基准，
--   保证任意日期向空库导入 seed 后：工时页默认（今天）可见待确认工时、
--   工资趋势（近 8 周）包含已发放记录，不再与默认时间窗口错位。
--   D-2/D-1 两条已确认日工时进入已结算周期；D 当天迟到考勤对应待确认工时。
-- ---------------------------------------------------------------------
INSERT INTO `work_attendance` (`employment_id`,`student_id`,`work_date`,`check_in_time`,`check_out_time`,`status`) VALUES
(1,1,DATE_SUB(CURDATE(), INTERVAL 2 DAY),TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '18:00:00'),TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'),'NORMAL'),
(1,1,DATE_SUB(CURDATE(), INTERVAL 1 DAY),TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'),TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:30:00'),'NORMAL'),
(1,1,CURDATE(),TIMESTAMP(CURDATE(), '18:10:00'),TIMESTAMP(CURDATE(), '20:00:00'),'LATE');

INSERT INTO `work_leave_request` (`employment_id`,`student_id`,`leave_type`,`reason`,`start_time`,`end_time`,`status`,`audit_time`) VALUES
(1,1,'PERSONAL','课程冲突，请假一次',TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 1 DAY), '18:00:00'),TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 1 DAY), '20:00:00'),'APPROVED',TIMESTAMP(CURDATE(), '10:00:00'));

INSERT INTO `work_workhour` (`employment_id`,`student_id`,`stat_period`,`period_start`,`period_end`,`work_hours`,`confirm_status`,`confirmed_by`,`confirm_time`) VALUES
(1,1,'DAY',DATE_SUB(CURDATE(), INTERVAL 2 DAY),DATE_SUB(CURDATE(), INTERVAL 2 DAY),2.00,'CONFIRMED',5,TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:05:00')),
(1,1,'DAY',DATE_SUB(CURDATE(), INTERVAL 1 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),1.50,'CONFIRMED',5,TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:35:00')),
(1,1,'DAY',CURDATE(),CURDATE(),1.83,'PENDING',NULL,NULL);

-- ---------------------------------------------------------------------
-- 8. 工资结算
-- 口径：周期 D-2~D-1 仅覆盖两条已确认日工时（2.00+1.50=3.50h）；
--   D 当天待确认工时不在已结算周期内，确认后可正常生成新结算单；
--   PAID 单补齐 paid_amount/pay_time，已发=实发，申诉成立重提时按 paid_amount 抵扣差额；
--   审核/发放时间在 D-1 晚间（工时确认之后），落在近 8 周趋势窗口内。
-- ---------------------------------------------------------------------
INSERT INTO `work_salary_settlement`
(`employment_id`,`student_id`,`employer_id`,`period_start`,`period_end`,`work_hours`,`unit_price`,`gross_amount`,`deduction_amount`,`net_amount`,`deduction_detail`,`status`,`paid_amount`,`pay_time`,`confirm_status`,`audit_time`) VALUES
(1,1,1,DATE_SUB(CURDATE(), INTERVAL 2 DAY),DATE_SUB(CURDATE(), INTERVAL 1 DAY),3.50,20.00,70.00,0.00,70.00,NULL,'PAID',70.00,TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '20:35:00'),'CONFIRMED',TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '20:30:00'));

-- ---------------------------------------------------------------------
-- 9. 保证金
-- 口径与代码一致（DepositServiceImpl）：
--   保证金 = 薪资标准 × 招募人数 × 信誉等级比例 / 100（S=5%、A=10%、B=15%、C=20%）
--   三个种子单位均为 S 档（5%），各岗位保证金可由公式复算：
--     岗位1：20×3×5% = 3.00   岗位2：22×2×5% = 2.20   岗位3：25×2×5% = 2.50
--     岗位4：80×5×5% = 20.00  岗位5：18×5×5% = 4.50
--   RECHARGE 增加可用余额；PAID（发岗扣款，创建岗位即扣）减少可用余额；
--   REFUNDED（下架/纠纷退款）退回可用余额。流水按 id 顺序逐条可复算，
--   演示下架任一种子岗位退还的金额恰为该岗位保证金，账实一致。
-- ---------------------------------------------------------------------
INSERT INTO `work_deposit_config` (`reputation_level`,`ratio`,`status`) VALUES
('S',5.00,'ACTIVE'),('A',10.00,'ACTIVE'),('B',15.00,'ACTIVE'),('C',20.00,'ACTIVE');

INSERT INTO `work_deposit_record` (`employer_id`,`job_id`,`record_type`,`amount`,`balance`,`available_balance`,`frozen_balance`,`relate_biz`,`operator_id`,`remark`) VALUES
(1,NULL,'RECHARGE',500.00,500.00,500.00,0.00,'SEED_RECHARGE_1',1,'演示初始充值（模拟）'),
(1,1,'PAID',3.00,497.00,497.00,0.00,'JOB_PUBLISH_1',5,'发岗保证金：图书馆图书整理助理'),
(1,2,'PAID',2.20,494.80,494.80,0.00,'JOB_PUBLISH_2',5,'发岗保证金：办公室文员助理'),
(2,NULL,'RECHARGE',500.00,500.00,500.00,0.00,'SEED_RECHARGE_2',1,'演示初始充值（模拟）'),
(2,3,'PAID',2.50,497.50,497.50,0.00,'JOB_PUBLISH_3',6,'发岗保证金：实验室设备维护助理'),
(2,4,'PAID',20.00,477.50,477.50,0.00,'JOB_PUBLISH_4',6,'发岗保证金：校园活动志愿者'),
(3,NULL,'RECHARGE',500.00,500.00,500.00,0.00,'SEED_RECHARGE_3',1,'演示初始充值（模拟）'),
(3,5,'PAID',4.50,495.50,495.50,0.00,'JOB_PUBLISH_5',7,'发岗保证金：企业数据录入兼职');

-- ---------------------------------------------------------------------
-- 10. 信誉
-- ---------------------------------------------------------------------
INSERT INTO `work_reputation_score` (`target_type`,`target_id`,`score`,`change_type`,`change_score`,`reason`) VALUES
('STUDENT',1,100.00,'INIT',0.00,'初始信誉分'),
('EMPLOYER',1,100.00,'INIT',0.00,'初始信誉分'),
('EMPLOYER',2,100.00,'INIT',0.00,'初始信誉分'),
('EMPLOYER',3,100.00,'INIT',0.00,'初始信誉分');

INSERT INTO `work_reputation_evaluation`
(`employment_id`,`evaluator_type`,`evaluator_id`,`target_id`,`dim_work_arrange`,`dim_salary_timely`,`dim_environment`,`dim_communication`,`content`,`status`) VALUES
(1,'STUDENT',1,1,5,4,4,5,'图书馆工作安排合理，工资发放及时，环境良好','VALID');

-- ---------------------------------------------------------------------
-- 11. 通知与消息
-- ---------------------------------------------------------------------
INSERT INTO `sys_notice` (`title`,`content`,`target_type`,`publisher_id`,`publish_time`,`status`) VALUES
('2026 年秋季勤工助学岗位报名正式启动','本学期勤工助学岗位现已开放报名，请同学们完善个人信息后浏览岗位并提交报名申请。','ALL',1,NOW(),'PUBLISHED'),
('关于 9 月工资发放时间的通知','9 月工资结算将于 9 月底前完成审核与发放，请各位同学留意站内消息。','STUDENT',1,NOW(),'PUBLISHED');

INSERT INTO `sys_message` (`receiver_id`,`msg_type`,`title`,`content`,`biz_id`,`is_read`,`channel`) VALUES
(2,'APPLICATION_REVIEW','报名审核通过','您报名的"图书馆图书整理助理"已审核通过，请在 24 小时内确认录用。',1,0,'IN_APP'),
(3,'CONFIRM_REMIND','待确认录用提醒','您报名的"办公室文员助理"已通过单位审核，请及时确认是否接受。',2,0,'IN_APP'),
(3,'APPLICATION_REVIEW','报名审核未通过','您报名的"企业数据录入兼职"未通过审核：岗位名额已满，建议关注其他岗位。',4,1,'IN_APP');

-- ---------------------------------------------------------------------
-- 12. 推荐偏好
-- ---------------------------------------------------------------------
INSERT INTO `work_recommend_pref` (`student_id`,`hobbies`,`expected_job_types`,`available_time`,`recommend_enabled`) VALUES
(1,'编程,阅读','1,2','周一至周五 18:00-21:00',1);

-- =====================================================================
-- 校验语句：
--   SELECT COUNT(*) FROM sys_user WHERE deleted=0;                      -- 8
--   SELECT COUNT(*) FROM work_job_position WHERE deleted=0;             -- 5
--   SELECT COUNT(*) FROM work_application WHERE deleted=0;              -- 5
--   SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='work_study';  -- 36
-- =====================================================================


