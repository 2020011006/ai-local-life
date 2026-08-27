CREATE DATABASE IF NOT EXISTS local_life
DEFAULT CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE local_life;

SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS merchant (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    address VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    description VARCHAR(1000),
    promotion VARCHAR(500),
    open_hours VARCHAR(100),
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_merchant_category (category)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS seckill_voucher (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    stock INT NOT NULL,
    begin_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_voucher_merchant FOREIGN KEY (merchant_id) REFERENCES merchant(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS voucher_order (
    id BIGINT NOT NULL PRIMARY KEY,
    voucher_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_voucher (user_id, voucher_id),
    INDEX idx_order_user (user_id),
    CONSTRAINT fk_order_voucher FOREIGN KEY (voucher_id) REFERENCES seckill_voucher(id)
) ENGINE=InnoDB;

INSERT IGNORE INTO merchant (id, name, category, address, phone, description, promotion, open_hours) VALUES
(1, '云巷咖啡', '咖啡甜品', '上海市静安区愚园路108号', '021-55550001', '安静的社区咖啡馆，提供手冲咖啡和现烤甜点。', '工作日第二杯半价；新用户到店立减10元。', '08:00-22:00'),
(2, '山海小馆', '中式餐饮', '上海市徐汇区安福路66号', '021-55550002', '主打江浙家常菜与当季海鲜，适合朋友聚餐。', '双人套餐188元，周末需提前预约。', '11:00-14:00, 17:00-21:30'),
(3, '跃动健身工作室', '运动健身', '上海市长宁区定西路520号', '021-55550003', '小班私教与功能性训练，提供体测和训练计划。', '首次体验课39元。', '07:00-23:00');

INSERT IGNORE INTO seckill_voucher (id, merchant_id, title, price, stock, begin_time, end_time) VALUES
(1001, 1, '云巷咖啡50元代金券', 19.90, 50, '2020-01-01 00:00:00', '2099-12-31 23:59:59'),
(1002, 2, '山海小馆双人秒杀套餐', 99.00, 20, '2020-01-01 00:00:00', '2099-12-31 23:59:59');
