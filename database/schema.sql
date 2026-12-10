-- ============================================================================
-- SCHEMA CƠ SỞ DỮ LIỆU VIDEOHUB (MySQL 8+)
-- Dự án: BT9_24162006_LeDangHoangAnh
-- ============================================================================

CREATE DATABASE IF NOT EXISTS BanHang
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE BanHang;

-- 1. Bảng roles
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(30) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng users
CREATE TABLE IF NOT EXISTS users (
    id INT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NULL,
    username VARCHAR(255) NOT NULL,
    fullname VARCHAR(255) NULL,
    password VARCHAR(255) NOT NULL,
    avatar VARCHAR(255) NULL,
    roleid INT NULL,
    phone VARCHAR(50) NULL,
    createddate DATETIME(6) NULL,
    status INT NULL,
    role_id BIGINT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bảng categories
CREATE TABLE IF NOT EXISTS categories (
    CategoryId INT NOT NULL AUTO_INCREMENT,
    CategoryName NVARCHAR(50) NOT NULL,
    Images NVARCHAR(500) NULL,
    Status INT NULL,
    PRIMARY KEY (CategoryId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bảng videos
CREATE TABLE IF NOT EXISTS videos (
    VideoId VARCHAR(50) NOT NULL,
    Title VARCHAR(500) NOT NULL,
    Description VARCHAR(1000) NULL,
    Poster VARCHAR(500) NULL,
    VideoPath VARCHAR(500) NULL,
    Views INT NULL DEFAULT 0,
    Active INT NULL DEFAULT 1,
    CreatedDate DATETIME(6) NULL,
    userId INT NOT NULL,
    CategoryId INT NULL,
    PRIMARY KEY (VideoId),
    CONSTRAINT fk_videos_user FOREIGN KEY (userId) REFERENCES users (id),
    CONSTRAINT fk_videos_category FOREIGN KEY (CategoryId) REFERENCES categories (CategoryId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
