CREATE DATABASE IF NOT EXISTS dbmind
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE dbmind;

CREATE TABLE IF NOT EXISTS datasource_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    datasource_name VARCHAR(100) NOT NULL,
    db_type VARCHAR(30) NOT NULL,
    host VARCHAR(255) NOT NULL,
    port INT NOT NULL,
    database_name VARCHAR(100) NOT NULL,
    username VARCHAR(100) NOT NULL,
    password_cipher VARCHAR(512) NOT NULL,

    test_status TINYINT NOT NULL DEFAULT 0,
    last_test_time DATETIME NULL,
    last_error VARCHAR(500) NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_datasource_name (datasource_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
