-- 初始化数据库与最小权限应用账号（仅建库/建账号，表结构由 Flyway 在应用启动时自动迁移）
-- 使用前请把 <STRONG_PASSWORD> 替换为随机强口令，并与 /etc/workstudy/workstudy.env 中 DB_PASSWORD 保持一致
CREATE DATABASE IF NOT EXISTS work_study DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- 如需自定义账号名/口令，请通过环境变量在部署脚本中替换本文件占位符，仓库不保存真实口令
CREATE USER IF NOT EXISTS 'work_app'@'localhost' IDENTIFIED BY '<STRONG_PASSWORD>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, REFERENCES ON work_study.* TO 'work_app'@'localhost';
-- TCP 直连 127.0.0.1 时部分环境不做反向解析，补同名账号保证本地演示可连
CREATE USER IF NOT EXISTS 'work_app'@'127.0.0.1' IDENTIFIED BY '<STRONG_PASSWORD>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, DROP, REFERENCES ON work_study.* TO 'work_app'@'127.0.0.1';
FLUSH PRIVILEGES;
