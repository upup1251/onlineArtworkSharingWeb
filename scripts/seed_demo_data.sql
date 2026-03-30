START TRANSACTION;

SET @seed_password = '$2y$10$SqRkfg49drUh3R6qs22HXOPF.19kXp/3o7ew.msUH8H1CsDEt8mAS';

INSERT INTO category (name, parent_id, icon_url)
SELECT '插画', 0, NULL FROM dual WHERE NOT EXISTS (SELECT 1 FROM category WHERE name = '插画');
INSERT INTO category (name, parent_id, icon_url)
SELECT '摄影', 0, NULL FROM dual WHERE NOT EXISTS (SELECT 1 FROM category WHERE name = '摄影');
INSERT INTO category (name, parent_id, icon_url)
SELECT '设计', 0, NULL FROM dual WHERE NOT EXISTS (SELECT 1 FROM category WHERE name = '设计');
INSERT INTO category (name, parent_id, icon_url)
SELECT '概念艺术', 0, NULL FROM dual WHERE NOT EXISTS (SELECT 1 FROM category WHERE name = '概念艺术');

INSERT INTO tag (name, create_time, use_count)
SELECT '治愈', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '治愈');
INSERT INTO tag (name, create_time, use_count)
SELECT '风景', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '风景');
INSERT INTO tag (name, create_time, use_count)
SELECT '角色', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '角色');
INSERT INTO tag (name, create_time, use_count)
SELECT '光影', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '光影');
INSERT INTO tag (name, create_time, use_count)
SELECT '城市', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '城市');
INSERT INTO tag (name, create_time, use_count)
SELECT '海报', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '海报');
INSERT INTO tag (name, create_time, use_count)
SELECT '手绘', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '手绘');
INSERT INTO tag (name, create_time, use_count)
SELECT '二次元', NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = '二次元');

DELETE FROM comment_like
WHERE comment_id IN (
    SELECT id FROM comment WHERE artwork_id IN (
        SELECT id FROM artwork WHERE title LIKE '演示作品:%'
    )
)
OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%');

DELETE FROM comment
WHERE artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')
OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%');

DELETE FROM artwork_like
WHERE artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')
OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%');

DELETE FROM artwork_favorite
WHERE artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')
OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%');

DELETE FROM artwork_view
WHERE artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')
OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%');

DELETE FROM artwork_tag
WHERE artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%');

DELETE FROM audit_log
WHERE artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%');

DELETE FROM report
WHERE target_type = 1 AND target_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')
OR target_type = 2 AND target_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%')
OR reporter_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%');

DELETE FROM notification
WHERE receiver_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%')
OR sender_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%')
OR (target_type = 1 AND target_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%'))
OR (target_type = 3 AND target_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%'));

DELETE FROM user_follow
WHERE follower_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%')
OR followed_id IN (SELECT id FROM user WHERE username LIKE 'seed\_%');

DELETE FROM artwork_resource
WHERE artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%');

DELETE FROM artwork
WHERE title LIKE '演示作品:%';

DELETE FROM user
WHERE username LIKE 'seed\_%';

INSERT INTO user (
    username, password, email, avatar, role, status, create_time, last_login_time, bio, birthday, gender,
    follow_count, fan_count, like_received_count, favorite_count, artwork_count, is_deleted
) VALUES
('seed_aurora', @seed_password, 'seed_aurora@example.com', '11.png', 0, 0, NOW() - INTERVAL 20 DAY, NOW() - INTERVAL 1 DAY, '偏爱柔和色彩和夜景氛围。', '1999-08-16', 2, 0, 0, 0, 0, 0, 0),
('seed_mori',   @seed_password, 'seed_mori@example.com',   '12.png', 0, 0, NOW() - INTERVAL 18 DAY, NOW() - INTERVAL 2 DAY, '喜欢手绘场景与角色设定。', '1998-04-09', 1, 0, 0, 0, 0, 0, 0),
('seed_echo',   @seed_password, 'seed_echo@example.com',   '11.png', 0, 0, NOW() - INTERVAL 16 DAY, NOW() - INTERVAL 1 DAY, '做一点海报和城市视觉。', '2000-11-03', 0, 0, 0, 0, 0, 0, 0),
('seed_iris',   @seed_password, 'seed_iris@example.com',   '12.png', 0, 0, NOW() - INTERVAL 14 DAY, NOW() - INTERVAL 3 HOUR, '更关注插画和摄影的质感。', '2001-06-21', 2, 0, 0, 0, 0, 0, 0),
('seed_orbit',  @seed_password, 'seed_orbit@example.com',  '11.png', 0, 0, NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 6 HOUR, '主要拿来测试推荐和热门流。', '1997-02-14', 1, 0, 0, 0, 0, 0, 0);

SET @cat_illustration = (SELECT id FROM category WHERE name = '插画' LIMIT 1);
SET @cat_photo = (SELECT id FROM category WHERE name = '摄影' LIMIT 1);
SET @cat_design = (SELECT id FROM category WHERE name = '设计' LIMIT 1);
SET @cat_concept = (SELECT id FROM category WHERE name = '概念艺术' LIMIT 1);

SET @tag_heal = (SELECT id FROM tag WHERE name = '治愈' LIMIT 1);
SET @tag_scenery = (SELECT id FROM tag WHERE name = '风景' LIMIT 1);
SET @tag_role = (SELECT id FROM tag WHERE name = '角色' LIMIT 1);
SET @tag_light = (SELECT id FROM tag WHERE name = '光影' LIMIT 1);
SET @tag_city = (SELECT id FROM tag WHERE name = '城市' LIMIT 1);
SET @tag_poster = (SELECT id FROM tag WHERE name = '海报' LIMIT 1);
SET @tag_hand = (SELECT id FROM tag WHERE name = '手绘' LIMIT 1);
SET @tag_acg = (SELECT id FROM tag WHERE name = '二次元' LIMIT 1);

INSERT INTO artwork (
    title, description, type, cover_resource_id, visibility, author_id, category_id, status,
    hot_score, view_count, like_count, favorite_count, create_time, update_time, last_active_time, is_deleted
) VALUES
('演示作品: 夜色花园', '偏治愈风的夜景插画，用来填充首页最新和推荐。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_aurora'), @cat_illustration, 2, 0, 0, 0, 0, NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 9 DAY, 0),
('演示作品: 蓝雾车站', '带一点雾气和电影感的场景图。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_aurora'), @cat_illustration, 2, 0, 0, 0, 0, NOW() - INTERVAL 7 DAY, NOW() - INTERVAL 7 DAY, NOW() - INTERVAL 7 DAY, 0),
('演示作品: 清晨信号灯', '更偏城市摄影感的平面构图。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_aurora'), @cat_photo, 2, 0, 0, 0, 0, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, 0),

('演示作品: 林间午后', '绿色系手绘场景，用于测试关注流。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_mori'), @cat_illustration, 2, 0, 0, 0, 0, NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 8 DAY, 0),
('演示作品: 旅店门牌', '稍微偏日常生活感的插画。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_mori'), @cat_design, 2, 0, 0, 0, 0, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY, NOW() - INTERVAL 5 DAY, 0),
('演示作品: 风起之前', '角色和场景结合的概念图。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_mori'), @cat_concept, 2, 0, 0, 0, 0, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY, 0),

('演示作品: 地铁海报练习', '适合放在设计类和热门榜里观察排序。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_echo'), @cat_design, 2, 0, 0, 0, 0, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 10 DAY, 0),
('演示作品: 城市切片', '偏冷色城市光影练习。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_echo'), @cat_photo, 2, 0, 0, 0, 0, NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 6 DAY, 0),
('演示作品: 站台剪影', '作为热门页测试用的新作。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_echo'), @cat_photo, 2, 0, 0, 0, 0, NOW() - INTERVAL 12 HOUR, NOW() - INTERVAL 12 HOUR, NOW() - INTERVAL 12 HOUR, 0),

('演示作品: 云下公路', '摄影向作品，给推荐系统一点风景偏好。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_iris'), @cat_photo, 2, 0, 0, 0, 0, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY, 0),
('演示作品: 静水边界', '更适合热门和最新共存的中热度作品。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_iris'), @cat_photo, 2, 0, 0, 0, 0, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY, 0),
('演示作品: 角色设定 A', '给个性化推荐提供角色和二次元标签。', 0, NULL, 0, (SELECT id FROM user WHERE username = 'seed_orbit'), @cat_concept, 2, 0, 0, 0, 0, NOW() - INTERVAL 18 HOUR, NOW() - INTERVAL 18 HOUR, NOW() - INTERVAL 18 HOUR, 0);

INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '300.png', 0, create_time FROM artwork WHERE title = '演示作品: 夜色花园';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '301.png', 0, create_time FROM artwork WHERE title = '演示作品: 蓝雾车站';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '310.png', 0, create_time FROM artwork WHERE title = '演示作品: 清晨信号灯';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '311.png', 0, create_time FROM artwork WHERE title = '演示作品: 林间午后';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '320.png', 0, create_time FROM artwork WHERE title = '演示作品: 旅店门牌';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '321.png', 0, create_time FROM artwork WHERE title = '演示作品: 风起之前';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '322.png', 0, create_time FROM artwork WHERE title = '演示作品: 地铁海报练习';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '370.png', 0, create_time FROM artwork WHERE title = '演示作品: 城市切片';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '380.png', 0, create_time FROM artwork WHERE title = '演示作品: 站台剪影';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '390.png', 0, create_time FROM artwork WHERE title = '演示作品: 云下公路';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '400.png', 0, create_time FROM artwork WHERE title = '演示作品: 静水边界';
INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)
SELECT id, 0, '410.png', 0, create_time FROM artwork WHERE title = '演示作品: 角色设定 A';

UPDATE artwork a
SET cover_resource_id = (
    SELECT MIN(ar.id) FROM artwork_resource ar WHERE ar.artwork_id = a.id
)
WHERE a.title LIKE '演示作品:%';

INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_heal FROM artwork WHERE title = '演示作品: 夜色花园';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_light FROM artwork WHERE title = '演示作品: 夜色花园';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_scenery FROM artwork WHERE title = '演示作品: 蓝雾车站';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_light FROM artwork WHERE title = '演示作品: 蓝雾车站';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_city FROM artwork WHERE title = '演示作品: 清晨信号灯';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_scenery FROM artwork WHERE title = '演示作品: 清晨信号灯';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_heal FROM artwork WHERE title = '演示作品: 林间午后';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_hand FROM artwork WHERE title = '演示作品: 林间午后';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_hand FROM artwork WHERE title = '演示作品: 旅店门牌';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_city FROM artwork WHERE title = '演示作品: 旅店门牌';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_role FROM artwork WHERE title = '演示作品: 风起之前';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_acg FROM artwork WHERE title = '演示作品: 风起之前';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_poster FROM artwork WHERE title = '演示作品: 地铁海报练习';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_city FROM artwork WHERE title = '演示作品: 地铁海报练习';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_city FROM artwork WHERE title = '演示作品: 城市切片';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_light FROM artwork WHERE title = '演示作品: 城市切片';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_city FROM artwork WHERE title = '演示作品: 站台剪影';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_light FROM artwork WHERE title = '演示作品: 站台剪影';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_scenery FROM artwork WHERE title = '演示作品: 云下公路';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_light FROM artwork WHERE title = '演示作品: 云下公路';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_scenery FROM artwork WHERE title = '演示作品: 静水边界';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_heal FROM artwork WHERE title = '演示作品: 静水边界';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_role FROM artwork WHERE title = '演示作品: 角色设定 A';
INSERT INTO artwork_tag (artwork_id, tag_id)
SELECT id, @tag_acg FROM artwork WHERE title = '演示作品: 角色设定 A';

INSERT INTO user_follow (follower_id, followed_id, create_time)
SELECT (SELECT id FROM user WHERE username = 'seed_iris'), (SELECT id FROM user WHERE username = 'seed_aurora'), NOW() - INTERVAL 6 DAY UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_iris'), (SELECT id FROM user WHERE username = 'seed_mori'), NOW() - INTERVAL 5 DAY UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_orbit'), (SELECT id FROM user WHERE username = 'seed_mori'), NOW() - INTERVAL 4 DAY UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_orbit'), (SELECT id FROM user WHERE username = 'seed_echo'), NOW() - INTERVAL 4 DAY UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_echo'), (SELECT id FROM user WHERE username = 'seed_aurora'), NOW() - INTERVAL 3 DAY;

INSERT INTO artwork_like (user_id, artwork_id, create_time)
SELECT (SELECT id FROM user WHERE username = 'seed_iris'), id, NOW() - INTERVAL 2 DAY FROM artwork WHERE title IN ('演示作品: 夜色花园', '演示作品: 蓝雾车站', '演示作品: 林间午后') UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_orbit'), id, NOW() - INTERVAL 20 HOUR FROM artwork WHERE title IN ('演示作品: 风起之前', '演示作品: 站台剪影', '演示作品: 角色设定 A') UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_echo'), id, NOW() - INTERVAL 30 HOUR FROM artwork WHERE title IN ('演示作品: 夜色花园', '演示作品: 云下公路') UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_mori'), id, NOW() - INTERVAL 10 HOUR FROM artwork WHERE title IN ('演示作品: 站台剪影', '演示作品: 地铁海报练习');

INSERT INTO artwork_favorite (user_id, artwork_id, create_time)
SELECT (SELECT id FROM user WHERE username = 'seed_iris'), id, NOW() - INTERVAL 18 HOUR FROM artwork WHERE title IN ('演示作品: 夜色花园', '演示作品: 静水边界') UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_orbit'), id, NOW() - INTERVAL 16 HOUR FROM artwork WHERE title IN ('演示作品: 风起之前', '演示作品: 林间午后') UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_echo'), id, NOW() - INTERVAL 12 HOUR FROM artwork WHERE title IN ('演示作品: 云下公路');

INSERT INTO artwork_view (user_id, artwork_id, view_time, view_count)
SELECT (SELECT id FROM user WHERE username = 'seed_iris'), id, NOW() - INTERVAL 4 HOUR, 4 FROM artwork WHERE title = '演示作品: 站台剪影' UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_orbit'), id, NOW() - INTERVAL 3 HOUR, 3 FROM artwork WHERE title = '演示作品: 风起之前' UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_echo'), id, NOW() - INTERVAL 2 HOUR, 5 FROM artwork WHERE title = '演示作品: 静水边界' UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_mori'), id, NOW() - INTERVAL 6 HOUR, 2 FROM artwork WHERE title = '演示作品: 夜色花园' UNION ALL
SELECT (SELECT id FROM user WHERE username = 'seed_aurora'), id, NOW() - INTERVAL 5 HOUR, 2 FROM artwork WHERE title = '演示作品: 角色设定 A';

INSERT INTO comment (artwork_id, user_id, content, parent_id, root_id, like_count, status, create_time, reply_count, is_deleted)
SELECT id, (SELECT id FROM user WHERE username = 'seed_iris'), '这张的氛围很好，很适合挂在推荐页。', 0, 0, 0, 0, NOW() - INTERVAL 11 HOUR, 0, 0
FROM artwork WHERE title = '演示作品: 夜色花园';
INSERT INTO comment (artwork_id, user_id, content, parent_id, root_id, like_count, status, create_time, reply_count, is_deleted)
SELECT id, (SELECT id FROM user WHERE username = 'seed_orbit'), '这个角色方向可以继续展开。', 0, 0, 0, 0, NOW() - INTERVAL 8 HOUR, 0, 0
FROM artwork WHERE title = '演示作品: 风起之前';
INSERT INTO comment (artwork_id, user_id, content, parent_id, root_id, like_count, status, create_time, reply_count, is_deleted)
SELECT id, (SELECT id FROM user WHERE username = 'seed_echo'), '构图很利落，适合放热门榜。', 0, 0, 0, 0, NOW() - INTERVAL 4 HOUR, 0, 0
FROM artwork WHERE title = '演示作品: 站台剪影';

UPDATE artwork a
SET like_count = (
    SELECT COUNT(*) FROM artwork_like al WHERE al.artwork_id = a.id
),
favorite_count = (
    SELECT COUNT(*) FROM artwork_favorite af WHERE af.artwork_id = a.id
),
view_count = (
    SELECT COALESCE(SUM(av.view_count), 0) FROM artwork_view av WHERE av.artwork_id = a.id
),
last_active_time = GREATEST(
    a.create_time,
    COALESCE((SELECT MAX(al.create_time) FROM artwork_like al WHERE al.artwork_id = a.id), a.create_time),
    COALESCE((SELECT MAX(af.create_time) FROM artwork_favorite af WHERE af.artwork_id = a.id), a.create_time),
    COALESCE((SELECT MAX(av.view_time) FROM artwork_view av WHERE av.artwork_id = a.id), a.create_time),
    COALESCE((SELECT MAX(c.create_time) FROM comment c WHERE c.artwork_id = a.id), a.create_time)
),
hot_score = (
    COALESCE((SELECT COUNT(*) FROM artwork_like al WHERE al.artwork_id = a.id), 0) * 10
    + COALESCE((SELECT COUNT(*) FROM artwork_favorite af WHERE af.artwork_id = a.id), 0) * 12
    + COALESCE((SELECT SUM(av.view_count) FROM artwork_view av WHERE av.artwork_id = a.id), 0)
    + COALESCE((SELECT COUNT(*) FROM comment c WHERE c.artwork_id = a.id AND c.status = 0 AND c.is_deleted = 0), 0) * 8
    + 20
)
WHERE a.title LIKE '演示作品:%';

UPDATE user u
SET follow_count = (SELECT COUNT(*) FROM user_follow uf WHERE uf.follower_id = u.id),
fan_count = (SELECT COUNT(*) FROM user_follow uf WHERE uf.followed_id = u.id),
artwork_count = (SELECT COUNT(*) FROM artwork a WHERE a.author_id = u.id AND a.is_deleted = 0),
like_received_count = (
    SELECT COALESCE(SUM(a.like_count), 0) FROM artwork a WHERE a.author_id = u.id AND a.is_deleted = 0
),
favorite_count = (
    SELECT COALESCE(SUM(a.favorite_count), 0) FROM artwork a WHERE a.author_id = u.id AND a.is_deleted = 0
)
WHERE u.username LIKE 'seed\_%';

UPDATE tag t
SET use_count = (SELECT COUNT(*) FROM artwork_tag atg WHERE atg.tag_id = t.id)
WHERE t.id IN (@tag_heal, @tag_scenery, @tag_role, @tag_light, @tag_city, @tag_poster, @tag_hand, @tag_acg);

COMMIT;
