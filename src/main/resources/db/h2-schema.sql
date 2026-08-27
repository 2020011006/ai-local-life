DROP TABLE IF EXISTS voucher_order;
DROP TABLE IF EXISTS seckill_voucher;
DROP TABLE IF EXISTS merchant;

CREATE TABLE merchant (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    address VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    description VARCHAR(1000),
    promotion VARCHAR(500),
    open_hours VARCHAR(100),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE seckill_voucher (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    merchant_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    stock INT NOT NULL,
    begin_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_voucher_merchant FOREIGN KEY (merchant_id) REFERENCES merchant(id)
);

CREATE TABLE voucher_order (
    id BIGINT PRIMARY KEY,
    voucher_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_user_voucher UNIQUE (user_id, voucher_id),
    CONSTRAINT fk_order_voucher FOREIGN KEY (voucher_id) REFERENCES seckill_voucher(id)
);

CREATE INDEX idx_merchant_category ON merchant(category);
CREATE INDEX idx_order_user ON voucher_order(user_id);

