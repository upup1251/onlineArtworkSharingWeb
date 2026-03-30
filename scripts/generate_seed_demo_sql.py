#!/usr/bin/env python3

PASSWORD_HASH = "$2y$10$SqRkfg49drUh3R6qs22HXOPF.19kXp/3o7ew.msUH8H1CsDEt8mAS"

USERS = [
    ("seed_aurora", "seed_aurora@example.com", "11.png", 2, "偏爱柔和色彩和夜景氛围。", "1999-08-16"),
    ("seed_mori", "seed_mori@example.com", "12.png", 1, "喜欢手绘场景与角色设定。", "1998-04-09"),
    ("seed_echo", "seed_echo@example.com", "11.png", 0, "做一点海报和城市视觉。", "2000-11-03"),
    ("seed_iris", "seed_iris@example.com", "12.png", 2, "更关注插画和摄影的质感。", "2001-06-21"),
    ("seed_orbit", "seed_orbit@example.com", "11.png", 1, "主要拿来测试推荐和热门流。", "1997-02-14"),
    ("seed_nova", "seed_nova@example.com", "12.png", 2, "偏好亮色海报和拼贴设计。", "1996-12-08"),
    ("seed_kite", "seed_kite@example.com", "11.png", 1, "喜欢风景和大场景构图。", "1995-09-17"),
    ("seed_lumen", "seed_lumen@example.com", "12.png", 0, "比较常做城市和街头主题。", "1999-03-25"),
    ("seed_yuki", "seed_yuki@example.com", "11.png", 2, "喜欢角色立绘和二次元色彩。", "2002-01-31"),
    ("seed_reed", "seed_reed@example.com", "12.png", 1, "拿来测试关注流和互动记录。", "1994-07-11"),
]

CATEGORIES = [
    "插画",
    "摄影",
    "设计",
    "概念艺术",
]

TAGS = [
    "治愈",
    "风景",
    "角色",
    "光影",
    "城市",
    "海报",
    "手绘",
    "二次元",
]

RESOURCE_FILES = [
    "260.png", "270.png", "280.png", "290.png", "291.png", "300.png", "301.png", "310.png",
    "311.png", "320.png", "321.png", "322.png", "370.png", "380.png", "390.png", "400.png",
    "410.png", "420.png", "430.png", "440.png", "441.png", "450.png", "460.png", "470.png",
    "480.png", "540.png", "550.png", "570.png", "580.png", "590.png", "600.png", "2510.png",
    "31.png", "33.png",
]

ARTWORK_BLUEPRINTS = [
    ("夜色花园", "偏治愈风的夜景插画，用来填充首页最新和推荐。", "插画", ("治愈", "光影")),
    ("蓝雾车站", "带一点雾气和电影感的场景图。", "插画", ("风景", "光影")),
    ("清晨信号灯", "更偏城市摄影感的平面构图。", "摄影", ("城市", "风景")),
    ("林间午后", "绿色系手绘场景，用于测试关注流。", "插画", ("治愈", "手绘")),
    ("旅店门牌", "稍微偏日常生活感的插画。", "设计", ("手绘", "城市")),
    ("风起之前", "角色和场景结合的概念图。", "概念艺术", ("角色", "二次元")),
    ("地铁海报练习", "适合放在设计类和热门榜里观察排序。", "设计", ("海报", "城市")),
    ("城市切片", "偏冷色城市光影练习。", "摄影", ("城市", "光影")),
    ("站台剪影", "作为热门页测试用的新作。", "摄影", ("城市", "光影")),
    ("云下公路", "摄影向作品，给推荐系统一点风景偏好。", "摄影", ("风景", "光影")),
    ("静水边界", "更适合热门和最新共存的中热度作品。", "摄影", ("风景", "治愈")),
    ("角色设定A", "给个性化推荐提供角色和二次元标签。", "概念艺术", ("角色", "二次元")),
    ("黄昏天台", "适合作为城市夜景类推荐候选。", "插画", ("城市", "治愈")),
    ("玻璃雨幕", "更强调光影和反射关系。", "摄影", ("光影", "城市")),
    ("海边路牌", "风景构图为主的轻量作品。", "摄影", ("风景", "治愈")),
    ("角色设定B", "第二组角色设定稿。", "概念艺术", ("角色", "二次元")),
    ("午后展板", "偏海报和平面设计的尝试。", "设计", ("海报", "城市")),
    ("雾中广告牌", "适合和城市主题形成标签聚类。", "设计", ("海报", "光影")),
    ("冬日河岸", "冷色系风景作品。", "摄影", ("风景", "治愈")),
    ("街角便利店", "生活化都市题材。", "插画", ("城市", "手绘")),
]

COMMENT_TEXTS = [
    "这张的氛围很稳，放在首页很抓眼。",
    "配色舒服，适合出现在推荐流里。",
    "这个题材我会继续点进来看。",
    "构图很利落，适合在热门里往上走。",
    "这张我会收藏，标签也比较准。",
    "角色方向挺完整，继续展开会更强。",
    "画面层次不错，封面辨识度也高。",
    "如果做成系列，关注流会更有感觉。",
]


def esc(value: str) -> str:
    return value.replace("\\", "\\\\").replace("'", "''")


def q(value: str) -> str:
    return "'" + esc(value) + "'"


def emit(lines, text=""):
    lines.append(text)


def build_artworks():
    artworks = []
    for user_index, (username, *_rest) in enumerate(USERS):
        for art_index in range(4):
            blueprint = ARTWORK_BLUEPRINTS[(user_index * 4 + art_index) % len(ARTWORK_BLUEPRINTS)]
            title, description, category, tags = blueprint
            artworks.append({
                "username": username,
                "title": f"演示作品: {title}-{user_index + 1}-{art_index + 1}",
                "description": description,
                "category": category,
                "tags": tags,
                "resource": RESOURCE_FILES[(user_index * 4 + art_index) % len(RESOURCE_FILES)],
                "days_ago": 18 - user_index - art_index,
                "hours_offset": (user_index * 5 + art_index * 7) % 24,
            })
    return artworks


def main():
    artworks = build_artworks()
    lines = []

    emit(lines, "START TRANSACTION;")
    emit(lines)
    emit(lines, f"SET @seed_password = {q(PASSWORD_HASH)};")
    emit(lines)

    for category in CATEGORIES:
        emit(lines, f"INSERT INTO category (name, parent_id, icon_url)")
        emit(lines, f"SELECT {q(category)}, 0, NULL FROM dual WHERE NOT EXISTS (SELECT 1 FROM category WHERE name = {q(category)});")
    emit(lines)

    for tag in TAGS:
        emit(lines, "INSERT INTO tag (name, create_time, use_count)")
        emit(lines, f"SELECT {q(tag)}, NOW(), 0 FROM dual WHERE NOT EXISTS (SELECT 1 FROM tag WHERE name = {q(tag)});")
    emit(lines)

    emit(lines, "DELETE FROM comment_like")
    emit(lines, "WHERE comment_id IN (")
    emit(lines, "    SELECT id FROM comment WHERE artwork_id IN (")
    emit(lines, "        SELECT id FROM artwork WHERE title LIKE '演示作品:%'")
    emit(lines, "    )")
    emit(lines, ")")
    emit(lines, "OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%');")
    emit(lines)
    for table, condition in [
        ("comment", "artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%') OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%')"),
        ("artwork_like", "artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%') OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%')"),
        ("artwork_favorite", "artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%') OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%')"),
        ("artwork_view", "artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%') OR user_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%')"),
        ("artwork_tag", "artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')"),
        ("audit_log", "artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')"),
        ("report", "(target_type = 1 AND target_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')) OR (target_type = 2 AND target_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%')) OR reporter_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%')"),
        ("notification", "receiver_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%') OR sender_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%') OR (target_type = 1 AND target_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')) OR (target_type = 3 AND target_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%'))"),
        ("user_follow", "follower_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%') OR followed_id IN (SELECT id FROM user WHERE username LIKE 'seed\\_%')"),
        ("artwork_resource", "artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')"),
        ("artwork", "title LIKE '演示作品:%'"),
        ("user", "username LIKE 'seed\\_%'"),
    ]:
        emit(lines, f"DELETE FROM {table}")
        emit(lines, f"WHERE {condition};")
        emit(lines)

    emit(lines, "INSERT INTO user (")
    emit(lines, "    username, password, email, avatar, role, status, create_time, last_login_time, bio, birthday, gender,")
    emit(lines, "    follow_count, fan_count, like_received_count, favorite_count, artwork_count, is_deleted")
    emit(lines, ") VALUES")
    user_rows = []
    for index, (username, email, avatar, gender, bio, birthday) in enumerate(USERS):
        row = "(" + ", ".join([
            q(username),
            "@seed_password",
            q(email),
            q(avatar),
            "0",
            "0",
            f"NOW() - INTERVAL {28 - index} DAY",
            f"NOW() - INTERVAL {index + 1} HOUR",
            q(bio),
            q(birthday),
            str(gender),
            "0", "0", "0", "0", "0", "0",
        ]) + ")"
        user_rows.append(row)
    emit(lines, ",\n".join(user_rows) + ";")
    emit(lines)

    for category in CATEGORIES:
        variable = "@cat_" + {
            "插画": "illustration",
            "摄影": "photo",
            "设计": "design",
            "概念艺术": "concept",
        }[category]
        emit(lines, f"SET {variable} = (SELECT id FROM category WHERE name = {q(category)} LIMIT 1);")
    emit(lines)

    for tag in TAGS:
        variable = "@tag_" + {
            "治愈": "heal",
            "风景": "scenery",
            "角色": "role",
            "光影": "light",
            "城市": "city",
            "海报": "poster",
            "手绘": "hand",
            "二次元": "acg",
        }[tag]
        emit(lines, f"SET {variable} = (SELECT id FROM tag WHERE name = {q(tag)} LIMIT 1);")
    emit(lines)

    category_var = {
        "插画": "@cat_illustration",
        "摄影": "@cat_photo",
        "设计": "@cat_design",
        "概念艺术": "@cat_concept",
    }
    tag_var = {
        "治愈": "@tag_heal",
        "风景": "@tag_scenery",
        "角色": "@tag_role",
        "光影": "@tag_light",
        "城市": "@tag_city",
        "海报": "@tag_poster",
        "手绘": "@tag_hand",
        "二次元": "@tag_acg",
    }

    emit(lines, "INSERT INTO artwork (")
    emit(lines, "    title, description, type, cover_resource_id, visibility, author_id, category_id, status,")
    emit(lines, "    hot_score, view_count, like_count, favorite_count, create_time, update_time, last_active_time, is_deleted")
    emit(lines, ") VALUES")
    art_rows = []
    for art in artworks:
        created = f"NOW() - INTERVAL {art['days_ago']} DAY - INTERVAL {art['hours_offset']} HOUR"
        row = "(" + ", ".join([
            q(art["title"]),
            q(art["description"]),
            "0",
            "NULL",
            "0",
            f"(SELECT id FROM user WHERE username = {q(art['username'])})",
            category_var[art["category"]],
            "2",
            "0", "0", "0", "0",
            created,
            created,
            created,
            "0",
        ]) + ")"
        art_rows.append(row)
    emit(lines, ",\n".join(art_rows) + ";")
    emit(lines)

    for art in artworks:
        emit(lines, "INSERT INTO artwork_resource (artwork_id, type, resource_url, sort_order, create_time)")
        emit(lines, f"SELECT id, 0, {q(art['resource'])}, 0, create_time FROM artwork WHERE title = {q(art['title'])};")
    emit(lines)

    emit(lines, "UPDATE artwork a")
    emit(lines, "SET cover_resource_id = (SELECT MIN(ar.id) FROM artwork_resource ar WHERE ar.artwork_id = a.id)")
    emit(lines, "WHERE a.title LIKE '演示作品:%';")
    emit(lines)

    for art in artworks:
        for tag in art["tags"]:
            emit(lines, "INSERT INTO artwork_tag (artwork_id, tag_id)")
            emit(lines, f"SELECT id, {tag_var[tag]} FROM artwork WHERE title = {q(art['title'])};")
    emit(lines)

    follow_rows = []
    user_names = [u[0] for u in USERS]
    for idx, follower in enumerate(user_names):
        for offset in (1, 3):
            followed = user_names[(idx + offset) % len(user_names)]
            if follower != followed:
                follow_rows.append(
                    f"SELECT (SELECT id FROM user WHERE username = {q(follower)}), "
                    f"(SELECT id FROM user WHERE username = {q(followed)}), "
                    f"NOW() - INTERVAL {idx + offset + 2} DAY"
                )
    emit(lines, "INSERT INTO user_follow (follower_id, followed_id, create_time)")
    emit(lines, "\nUNION ALL\n".join(follow_rows) + ";")
    emit(lines)

    like_rows = []
    favorite_rows = []
    view_rows = []
    comment_rows = []

    for art_index, art in enumerate(artworks):
        owner = art["username"]
        available_users = [name for name in user_names if name != owner]
        likers = available_users[:2] + available_users[(art_index % len(available_users)):(art_index % len(available_users)) + 1]
        favorites = available_users[1:3]
        viewers = available_users[:4]
        commenters = available_users[:2]

        for like_offset, liker in enumerate(dict.fromkeys(likers)):
            like_rows.append(
                f"SELECT (SELECT id FROM user WHERE username = {q(liker)}), id, NOW() - INTERVAL {art_index + like_offset + 2} HOUR "
                f"FROM artwork WHERE title = {q(art['title'])}"
            )
        for fav_offset, user in enumerate(dict.fromkeys(favorites)):
            favorite_rows.append(
                f"SELECT (SELECT id FROM user WHERE username = {q(user)}), id, NOW() - INTERVAL {art_index + fav_offset + 4} HOUR "
                f"FROM artwork WHERE title = {q(art['title'])}"
            )
        for view_offset, viewer in enumerate(viewers):
            view_rows.append(
                f"SELECT (SELECT id FROM user WHERE username = {q(viewer)}), id, NOW() - INTERVAL {art_index + view_offset + 1} HOUR, {2 + ((art_index + view_offset) % 4)} "
                f"FROM artwork WHERE title = {q(art['title'])}"
            )
        for comment_offset, commenter in enumerate(commenters):
            comment_text = COMMENT_TEXTS[(art_index + comment_offset) % len(COMMENT_TEXTS)]
            comment_rows.append(
                f"SELECT id, (SELECT id FROM user WHERE username = {q(commenter)}), {q(comment_text)}, 0, 0, 0, "
                f"NOW() - INTERVAL {art_index + comment_offset + 3} HOUR, 0, 0 FROM artwork WHERE title = {q(art['title'])}"
            )

    emit(lines, "INSERT INTO artwork_like (user_id, artwork_id, create_time)")
    emit(lines, "\nUNION ALL\n".join(like_rows) + ";")
    emit(lines)

    emit(lines, "INSERT INTO artwork_favorite (user_id, artwork_id, create_time)")
    emit(lines, "\nUNION ALL\n".join(favorite_rows) + ";")
    emit(lines)

    emit(lines, "INSERT INTO artwork_view (user_id, artwork_id, view_time, view_count)")
    emit(lines, "\nUNION ALL\n".join(view_rows) + ";")
    emit(lines)

    emit(lines, "INSERT INTO comment (artwork_id, user_id, content, parent_id, root_id, like_count, create_time, reply_count, is_deleted)")
    emit(lines, "\nUNION ALL\n".join(comment_rows) + ";")
    emit(lines)

    emit(lines, "INSERT INTO comment_like (user_id, comment_id, create_time)")
    emit(lines, "SELECT")
    emit(lines, "    (SELECT id FROM user WHERE username = 'seed_aurora'),")
    emit(lines, "    c.id,")
    emit(lines, "    c.create_time + INTERVAL 10 MINUTE")
    emit(lines, "FROM comment c")
    emit(lines, "WHERE c.artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')")
    emit(lines, "AND c.user_id <> (SELECT id FROM user WHERE username = 'seed_aurora')")
    emit(lines, "AND MOD(c.id, 2) = 0;")
    emit(lines)
    emit(lines, "INSERT INTO comment_like (user_id, comment_id, create_time)")
    emit(lines, "SELECT")
    emit(lines, "    (SELECT id FROM user WHERE username = 'seed_mori'),")
    emit(lines, "    c.id,")
    emit(lines, "    c.create_time + INTERVAL 15 MINUTE")
    emit(lines, "FROM comment c")
    emit(lines, "WHERE c.artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%')")
    emit(lines, "AND c.user_id <> (SELECT id FROM user WHERE username = 'seed_mori')")
    emit(lines, "AND MOD(c.id, 3) = 0;")
    emit(lines)

    emit(lines, "UPDATE comment c")
    emit(lines, "SET like_count = (SELECT COUNT(*) FROM comment_like cl WHERE cl.comment_id = c.id)")
    emit(lines, "WHERE c.artwork_id IN (SELECT id FROM artwork WHERE title LIKE '演示作品:%');")
    emit(lines)

    emit(lines, "UPDATE artwork a")
    emit(lines, "SET like_count = (SELECT COUNT(*) FROM artwork_like al WHERE al.artwork_id = a.id),")
    emit(lines, "favorite_count = (SELECT COUNT(*) FROM artwork_favorite af WHERE af.artwork_id = a.id),")
    emit(lines, "view_count = (SELECT COALESCE(SUM(av.view_count), 0) FROM artwork_view av WHERE av.artwork_id = a.id),")
    emit(lines, "last_active_time = GREATEST(")
    emit(lines, "    a.create_time,")
    emit(lines, "    COALESCE((SELECT MAX(al.create_time) FROM artwork_like al WHERE al.artwork_id = a.id), a.create_time),")
    emit(lines, "    COALESCE((SELECT MAX(af.create_time) FROM artwork_favorite af WHERE af.artwork_id = a.id), a.create_time),")
    emit(lines, "    COALESCE((SELECT MAX(av.view_time) FROM artwork_view av WHERE av.artwork_id = a.id), a.create_time),")
    emit(lines, "    COALESCE((SELECT MAX(c.create_time) FROM comment c WHERE c.artwork_id = a.id), a.create_time)")
    emit(lines, "),")
    emit(lines, "hot_score = (")
    emit(lines, "    COALESCE((SELECT COUNT(*) FROM artwork_like al WHERE al.artwork_id = a.id), 0) * 10")
    emit(lines, "    + COALESCE((SELECT COUNT(*) FROM artwork_favorite af WHERE af.artwork_id = a.id), 0) * 12")
    emit(lines, "    + COALESCE((SELECT SUM(av.view_count) FROM artwork_view av WHERE av.artwork_id = a.id), 0)")
    emit(lines, "    + COALESCE((SELECT COUNT(*) FROM comment c WHERE c.artwork_id = a.id AND c.is_deleted = 0), 0) * 8")
    emit(lines, "    + COALESCE((SELECT COUNT(*) FROM comment_like cl WHERE cl.comment_id IN (SELECT id FROM comment c2 WHERE c2.artwork_id = a.id AND c2.is_deleted = 0)), 0) * 3")
    emit(lines, "    + 20")
    emit(lines, ")")
    emit(lines, "WHERE a.title LIKE '演示作品:%';")
    emit(lines)

    emit(lines, "UPDATE user u")
    emit(lines, "SET follow_count = (SELECT COUNT(*) FROM user_follow uf WHERE uf.follower_id = u.id),")
    emit(lines, "fan_count = (SELECT COUNT(*) FROM user_follow uf WHERE uf.followed_id = u.id),")
    emit(lines, "artwork_count = (SELECT COUNT(*) FROM artwork a WHERE a.author_id = u.id AND a.is_deleted = 0),")
    emit(lines, "like_received_count = (SELECT COALESCE(SUM(a.like_count), 0) FROM artwork a WHERE a.author_id = u.id AND a.is_deleted = 0),")
    emit(lines, "favorite_count = (SELECT COALESCE(SUM(a.favorite_count), 0) FROM artwork a WHERE a.author_id = u.id AND a.is_deleted = 0)")
    emit(lines, "WHERE u.username LIKE 'seed\\_%';")
    emit(lines)

    emit(lines, "UPDATE tag t")
    emit(lines, "SET use_count = (SELECT COUNT(*) FROM artwork_tag atg WHERE atg.tag_id = t.id)")
    emit(lines, "WHERE t.name IN ('治愈', '风景', '角色', '光影', '城市', '海报', '手绘', '二次元');")
    emit(lines)

    emit(lines, "COMMIT;")
    print("\n".join(lines))


if __name__ == "__main__":
    main()
