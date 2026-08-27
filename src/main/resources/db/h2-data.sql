INSERT INTO merchant (id, name, category, address, phone, description, promotion, open_hours, updated_at) VALUES
(1, '云巷咖啡', '咖啡甜品', '上海市静安区愚园路108号', '021-55550001', '安静的社区咖啡馆，提供手冲咖啡和现烤甜点。', '工作日第二杯半价；新用户到店立减10元。', '08:00-22:00', CURRENT_TIMESTAMP),
(2, '山海小馆', '中式餐饮', '上海市徐汇区安福路66号', '021-55550002', '主打江浙家常菜与当季海鲜，适合朋友聚餐。', '双人套餐188元，周末需提前预约。', '11:00-14:00, 17:00-21:30', CURRENT_TIMESTAMP),
(3, '跃动健身工作室', '运动健身', '上海市长宁区定西路520号', '021-55550003', '小班私教与功能性训练，提供体测和训练计划。', '首次体验课39元。', '07:00-23:00', CURRENT_TIMESTAMP);

INSERT INTO seckill_voucher (id, merchant_id, title, price, stock, begin_time, end_time, created_at) VALUES
(1001, 1, '云巷咖啡50元代金券', 19.90, 50, TIMESTAMP '2020-01-01 00:00:00', TIMESTAMP '2099-12-31 23:59:59', CURRENT_TIMESTAMP),
(1002, 2, '山海小馆双人秒杀套餐', 99.00, 20, TIMESTAMP '2020-01-01 00:00:00', TIMESTAMP '2099-12-31 23:59:59', CURRENT_TIMESTAMP);

