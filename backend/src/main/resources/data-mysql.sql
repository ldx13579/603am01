-- 初始化用户数据
INSERT IGNORE INTO users (username, password, role, email) VALUES ('organizer1', '123456', 'ORGANIZER', 'organizer1@campus.edu');
INSERT IGNORE INTO users (username, password, role, email) VALUES ('organizer2', '123456', 'ORGANIZER', 'organizer2@campus.edu');
INSERT IGNORE INTO users (username, password, role, email) VALUES ('buyer1', '123456', 'BUYER', 'buyer1@campus.edu');
INSERT IGNORE INTO users (username, password, role, email) VALUES ('buyer2', '123456', 'BUYER', 'buyer2@campus.edu');

-- 初始化活动数据
INSERT IGNORE INTO events (title, description, venue, event_time, organizer_id, status, created_at)
VALUES ('2026校园音乐节', '一年一度的校园音乐盛典，邀请多位知名歌手参与演出', '大学生活动中心', '2026-06-20 19:00:00', 1, 'PUBLISHED', '2026-06-01 10:00:00');

INSERT IGNORE INTO events (title, description, venue, event_time, organizer_id, status, created_at)
VALUES ('人工智能技术讲座', '探讨AI前沿技术与应用，特邀业界专家分享', '图书馆报告厅', '2026-06-15 14:00:00', 1, 'PUBLISHED', '2026-06-01 11:00:00');

INSERT IGNORE INTO events (title, description, venue, event_time, organizer_id, status, created_at)
VALUES ('毕业晚会', '2026届毕业生欢送晚会，精彩节目不断', '体育馆', '2026-06-25 18:30:00', 2, 'PUBLISHED', '2026-06-02 09:00:00');

-- 初始化票种数据
INSERT IGNORE INTO ticket_types (event_id, name, price, stock) VALUES (1, 'VIP票', 99.00, 50);
INSERT IGNORE INTO ticket_types (event_id, name, price, stock) VALUES (1, '普通票', 39.00, 200);
INSERT IGNORE INTO ticket_types (event_id, name, price, stock) VALUES (2, '免费票', 0.00, 100);
INSERT IGNORE INTO ticket_types (event_id, name, price, stock) VALUES (3, 'VIP票', 59.00, 30);
INSERT IGNORE INTO ticket_types (event_id, name, price, stock) VALUES (3, '普通票', 19.00, 300);
