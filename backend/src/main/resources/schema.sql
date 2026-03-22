-- TranslateDoc Database Setup
-- Run this ONCE to create the database. Tables are auto-created by Hibernate (ddl-auto=update).

CREATE DATABASE IF NOT EXISTS translatedoc
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE translatedoc;

-- Hibernate sẽ tự tạo các bảng: users, translation_history, system_config
-- Nếu muốn tạo manual, chạy các lệnh dưới:

-- CREATE TABLE IF NOT EXISTS users (
--     id BIGINT AUTO_INCREMENT PRIMARY KEY,
--     username VARCHAR(50) NOT NULL UNIQUE,
--     email VARCHAR(100) NOT NULL UNIQUE,
--     password VARCHAR(255) NOT NULL,
--     full_name VARCHAR(100) NOT NULL,
--     role VARCHAR(20) NOT NULL DEFAULT 'USER',
--     enabled BOOLEAN NOT NULL DEFAULT TRUE,
--     created_at DATETIME NOT NULL,
--     last_login_at DATETIME
-- ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- CREATE TABLE IF NOT EXISTS translation_history (
--     id BIGINT AUTO_INCREMENT PRIMARY KEY,
--     user_id BIGINT,
--     task_id VARCHAR(50) NOT NULL,
--     original_file_name VARCHAR(500) NOT NULL,
--     translated_file_name VARCHAR(500),
--     file_type VARCHAR(10) NOT NULL,
--     file_size BIGINT,
--     source_lang VARCHAR(10) NOT NULL,
--     target_lang VARCHAR(10) NOT NULL,
--     status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING',
--     error_message TEXT,
--     upload_path VARCHAR(1000),
--     output_path VARCHAR(1000),
--     created_at DATETIME NOT NULL,
--     completed_at DATETIME,
--     expires_at DATETIME,
--     FOREIGN KEY (user_id) REFERENCES users(id)
-- ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- CREATE TABLE IF NOT EXISTS system_config (
--     id BIGINT AUTO_INCREMENT PRIMARY KEY,
--     config_key VARCHAR(100) NOT NULL UNIQUE,
--     config_value VARCHAR(500) NOT NULL,
--     description VARCHAR(500)
-- ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
