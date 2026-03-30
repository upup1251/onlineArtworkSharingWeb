## 一、用户基础服务模块

### 表名：user（用户表）


| 字段名        | 数据类型        | 约束              | 说明 |
|--------------|-----------------|-------------------|------|
| id           | BIGINT          | PK，自增          | 用户唯一标识 |
| username     | VARCHAR(50)     | NOT NULL, UNIQUE  | 用户名 |
| password     | VARCHAR(255)    | NOT NULL          | 加密后的用户密码 |
| email        | VARCHAR(100)    | UNIQUE            | 用户邮箱 |
| avatar       | VARCHAR(255)    | NULL              | 用户头像地址 |
| role         | TINYINT     | NOT NULL          | 用户角色（0USER / 1ADMIN / ...） |
| status       | TINYINT         | NOT NULL          | 用户状态（0正常 / 1封禁） |
| create_time  | DATETIME        | NOT NULL          | 用户注册时间 |
| last_login_time | DATETIME        | NULL              | 最近一次登录时间 |
| bio | VARCHAR(255) | NULL | 用户简介/座右铭 |
| birthday | DATE | NULL | 用户出生日期 |
| gender | TINYINT | NULL | 用户性别（0未知 / 1男 / 2女） |
| follow_count        | INT | DEFAULT 0 | 关注数量 |
| fan_count           | INT | DEFAULT 0 | 粉丝数量 |
| like_received_count | INT | DEFAULT 0 | 获赞数量 |
| favorite_count      | INT | DEFAULT 0 | 收藏作品数量 |
| artwork_count | INT | DEFAULT 0 | 发布作品数量 |
| is_deleted | TINYINT | DEFAULT 0 | 逻辑删除标记（0正常 / 1已删除）|


count：为提升系统性能，避免高频统计查询，系统在用户表中引入冗余统计字段，并在用户行为发生时进行同步更新，从而在保证数据一致性的同时提升查询效率。

## 二、内容管理模块

### 表名：artwork（作品表）

| 字段名        | 数据类型        | 约束      | 说明 |
|--------------|-----------------|-----------|------|
| id           | BIGINT          | PK，自增  | 作品唯一标识 |
| title        | VARCHAR(100)    | NOT NULL  | 作品标题 |
| description  | TEXT            | NULL      | 作品描述 |
| type | TINYINT | DEFAULT 0 | 作品类型（0单图 / 1画集 / 2视频） |
| cover_resource_id    | BIGINT    | NULL      | 作品资源ID，指向封面在作品明细表中的id |
| visibility | TINYINT | DEFAULT 0 | 可见性（0公开 / 1私密 / 2粉丝可见） |
| copyright_type | TINYINT | DEFAULT 0 | 版权声明（0原创 / 1二创或临摹 / 2授权转载 / 3禁止商用） |
| author_id    | BIGINT          | FK，NOT NULL | 作者用户ID |
| category_id  | BIGINT          | FK        | 作品分类ID |
| status       | TINYINT         | NOT NULL  | 审核状态（0待审 / 1通过 / 2驳回） |
| hot_score   | INT      | DEFAULT 0 | 作品综合热度值（用于热门排行与推荐） |
| view_count   | INT             | DEFAULT 0 | 浏览次数 |
| like_count   | INT             | DEFAULT 0 | 点赞数量（冗余字段） |
| create_time  | DATETIME        | NOT NULL  | 作品创建时间 |
| update_time  | DATETIME        | NOT NULL  | 作品更新时间 |
| last_active_time | DATETIME | NOT NULL | 最近一次交互时间 |
| is_deleted | TINYINT | DEFAULT 0 | 逻辑删除标记（0正常 / 1已删除）|

### 表名：artwork_resource（作品资源明细表）

> **用途**：支持“画集”功能（一个作品包含多张图）或高清资源多地址存储。

| 字段名 | 数据类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| id | BIGINT | PK，自增 | 资源唯一标识 |
| artwork_id | BIGINT | FK，NOT NULL | 所属作品ID |
| type | TINYINT | DEFAULT 0 | 作品类型（0图片 / 1视频） |
| resource_url | VARCHAR(255) | NOT NULL | 图片或视频的具体存储地址 |
| file_hash | CHAR(64) | NULL | 资源文件 SHA-256 摘要，用于版权留证和侵权比对 |
| media_width | INT | NULL | 资源原始宽度，用于列表占位比例和瀑布流预布局 |
| media_height | INT | NULL | 资源原始高度，用于列表占位比例和瀑布流预布局 |
| sort_order | INT | DEFAULT 0 | 排序序号（多图时的展示顺序） |
| create_time | DATETIME | NOT NULL | 上传时间 |

> 历史资源补全 `file_hash` 时，可执行脚本：
> `bash /Users/upupup/project/java/scripts/backfill_artwork_resource_hashes.sh`


### 表名：category（作品分类表）


| 字段名      | 数据类型     | 约束      | 说明 |
|------------|--------------|-----------|------|
| id         | BIGINT       | PK，自增  | 分类唯一标识 |
| name       | VARCHAR(50)  | NOT NULL  | 分类名称 |
| parent_id | BIGINT       | DEFAULT 0 | 父级分类ID（支持多级分类，0表示顶级分类） |
| icon_url | VARCHAR(255) | NULL      | 分类图标地址 |


### 表名：tag（标签表）


| 字段名        | 数据类型        | 约束           | 说明 |
|--------------|-----------------|----------------|------|
| id           | BIGINT          | PK，自增       | 标签唯一标识 |
| name         | VARCHAR(50)     | NOT NULL, UNIQUE | 标签名称，如“水彩”“风景”“二次元”等 |
| create_time  | DATETIME        | NOT NULL       | 标签创建时间 |
| use_count    | INT             | DEFAULT 0      | 标签被使用次数（冗余字段） |


### 表名：artwork_tag（作品标签关联表）

| 字段名        | 数据类型   | 约束                     | 说明 |
|--------------|------------|--------------------------|------|
| id           | BIGINT     | PK，自增                 | 关联记录唯一标识 |
| artwork_id  | BIGINT     | FK，NOT NULL             | 作品ID，关联 artwork 表 |
| tag_id      | BIGINT     | FK，NOT NULL             | 标签ID，关联 tag 表 |

补充约束（逻辑层或数据库层）：
- (artwork_id, tag_id) 设置联合唯一约束，防止同一作品重复绑定相同标签。

## 三、社区互动模块

### 表名：artwork_like（作品点赞表）

| 字段名        | 数据类型 | 约束          | 说明 |
|--------------|----------|---------------|------|
| id           | BIGINT   | PK，自增      | 点赞记录唯一标识 |
| user_id      | BIGINT   | FK，NOT NULL  | 点赞用户ID |
| artwork_id  | BIGINT   | FK，NOT NULL  | 被点赞作品ID |
| create_time | DATETIME | NOT NULL      | 点赞时间 |


同一用户对同一作品只能点赞一次，可以在数据库层面设置 (user_id, artwork_id) 的联合唯一约束，确保数据一致性。

### 表名：artwork_favorite（作品收藏表）

| 字段名        | 数据类型 | 约束          | 说明 |
|--------------|----------|---------------|------|
| id           | BIGINT   | PK，自增      | 收藏记录唯一标识 |
| user_id      | BIGINT   | FK，NOT NULL  | 收藏用户ID |
| artwork_id  | BIGINT   | FK，NOT NULL  | 被收藏作品ID |
| create_time | DATETIME | NOT NULL      | 收藏时间 |


同一用户对同一作品只能收藏一次，可以在数据库层面设置 (user_id, artwork_id) 的联合唯一约束，确保数据一致性。

### 表名：comment（评论表）

| 字段名        | 数据类型 | 约束          | 说明 |
|--------------|----------|---------------|------|
| id           | BIGINT   | PK，自增      | 评论唯一标识 |
| artwork_id  | BIGINT   | FK，NOT NULL  | 所属作品ID |
| user_id     | BIGINT   | FK，NOT NULL  | 评论用户ID |
| content     | TEXT     | NOT NULL      | 评论内容 |
| parent_id   | BIGINT   | DEFAULT 0     | 父评论ID（0表示一级评论） |
| root_id | BIGINT | 根评论ID（用于楼中楼展示，同一棵评论树的 root_id 相同） |
| like_count | INT | 该条评论的点赞统计（冗余字段） |
| status      | TINYINT  | NOT NULL      | 评论状态（0正常 / 1删除） |
| create_time | DATETIME | NOT NULL      | 评论时间 |
| reply_count | INT | DEFAULT 0 | 回复数量（冗余字段） |
| is_deleted | TINYINT | DEFAULT 0 | 逻辑删除标记（0正常 / 1已删除）|


### 表名：comment_like（评论点赞表）


| 字段名        | 数据类型 | 约束              | 说明             |
|---------------|----------|-------------------|------------------|
| id            | BIGINT   | PK，自增          | 记录唯一标识     |
| user_id       | BIGINT   | FK，NOT NULL      | 点赞用户ID       |
| comment_id    | BIGINT   | FK，NOT NULL      | 被点赞评论ID     |
| create_time   | DATETIME | NOT NULL          | 点赞时间         |

### 表名：user_follow（用户关注表）

| 字段名        | 数据类型 | 约束          | 说明 |
|--------------|----------|---------------|------|
| id           | BIGINT   | PK，自增      | 关注记录唯一标识 |
| follower_id | BIGINT   | FK，NOT NULL  | 关注者用户ID |
| followed_id | BIGINT   | FK，NOT NULL  | 被关注用户ID |
| create_time | DATETIME | NOT NULL      | 关注时间 |


### 表名：chat_conversation（私信会话表）

| 字段名 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK | 会话ID |
| user1_id | BIGINT | NOT NULL | 用户A |
| user2_id | BIGINT | NOT NULL | 用户B |
| last_message | VARCHAR(255) | NULL | 最近一条消息摘要 |
| last_message_time | DATETIME | NULL | 最近消息时间 |
| user1_unread | INT | DEFAULT 0 | 用户A未读数 |
| user2_unread | INT | DEFAULT 0 | 用户B未读数 |
| create_time | DATETIME | NOT NULL | 创建时间 |


这里要求 user1_id < user2_id，确保同一对用户的会话只有一条记录，避免重复会话。


### 表名：chat_message（私信消息表）

| 字段名 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK | 消息ID |
| conversation_id | BIGINT | FK | 所属会话 |
| sender_id | BIGINT | NOT NULL | 发送者 |
| content | TEXT | NOT NULL | 消息内容 |
| is_read | TINYINT | DEFAULT 0 | 是否已读 |
| send_time | DATETIME | NOT NULL | 发送时间 |
| is_deleted | TINYINT | DEFAULT 0 | 逻辑删除标记（0正常 / 1已删除）|


### 表名：artwork_view（作品浏览记录表）


| 字段名 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK | 主键 |
| user_id | BIGINT | NOT NULL | 浏览用户 |
| artwork_id | BIGINT | NOT NULL | 被浏览作品 |
| view_time | DATETIME | NOT NULL | 最近浏览时间 |
| view_count | INT | DEFAULT 1 | 浏览次数（权重核心） |

### 表名：notification（系统通知表）

> **用途**：聚合所有交互提醒，避免用户错过点赞、评论和系统消息。


| 字段名 | 数据类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| id | BIGINT | PK，自增 | 通知唯一标识 |
| receiver_id | BIGINT | FK，NOT NULL | 接收者用户ID |
| sender_id | BIGINT | DEFAULT 0 | 发送者ID（0表示系统通知） |
| action_type | TINYINT | NOT NULL | 类型（1点赞 / 2收藏 / 3评论 / 4关注 / 5公告） |
| target_type | TINYINT | NOT NULL | 关联对象类型（1作品 / 2评论 / 3用户） |
| title | VARCHAR(100) | NULL | 通知标题 |
| content | TEXT | NOT NULL | 通知正文内容 |
| target_id | BIGINT | NULL | 关联对象ID（如关联的作品ID或评论ID） |
| is_read | TINYINT | DEFAULT 0 | 是否已读（0未读 / 1已读） |
| create_time | DATETIME | NOT NULL | 通知生成时间 |



## 四、系统运维模块

### 表名：audit_log（作品审核记录表）


| 字段名       | 数据类型 | 约束          | 说明 |
|--------------|----------|---------------|------|
| id           | BIGINT   | PK，自增      | 审核记录唯一标识 |
| artwork_id  | BIGINT   | FK，NOT NULL  | 被审核作品ID |
| admin_id    | BIGINT   | FK，NOT NULL  | 审核管理员ID |
| status | TINYINT | NOT NULL | 审核状态（0处理中 / 1通过 / 2 驳回） |
| reason      | VARCHAR(255) | NULL      | 驳回原因说明 |
| audit_time  | DATETIME | NOT NULL      | 审核时间 |


### 表名：report（举报记录表）

> **用途**：社区内容合规性管理。

| 字段名 | 数据类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| id | BIGINT | PK，自增 | 举报记录唯一标识 |
| reporter_id | BIGINT | FK，NOT NULL | 举报人用户ID |
| target_id | BIGINT | NOT NULL | 被举报对象ID（作品/用户/评论） |
| target_type | TINYINT | NOT NULL | 对象类型（1作品 / 2用户 / 3评论） |
| reason_type | TINYINT | NOT NULL | 举报理由分类（1色情/2广告/3侵权/4谩骂等） |
| content | VARCHAR(500) | NULL | 补充说明 |
| evidence_info | VARCHAR(500) | NULL | 侵权举报时的权属说明、原始链接、发布时间或授权线索 |
| status | TINYINT | DEFAULT 0 | 处理状态（0待处理 / 1已处理 / 2忽略） |
| admin_id | BIGINT | NULL | 处理人ID |
| process_remark | VARCHAR(255) | NULL | 管理员处理备注 |
| processed_time | DATETIME | NULL | 举报处理时间 |
| create_time | DATETIME | NOT NULL | 举报时间 |


### 表名：user_login_log（用户登录日志表）

| 字段名           | 数据类型      | 约束       | 说明                     |
|------------------|---------------|------------|--------------------------|
| id               | BIGINT        | PK         | 记录唯一标识             |
| user_id          | BIGINT        | NOT NULL   | 用户ID                   |
| login_ip         | VARCHAR(45)   | NOT NULL   | 登录IP地址               |
| login_location   | VARCHAR(100)  | NULL       | 登录地理位置（省市）     |
| device_info      | VARCHAR(255)  | NULL       | 设备及浏览器信息         |
| login_time       | DATETIME      | NOT NULL   | 登录时间                 |

## 五、性能索引建议

针对当前项目的高频查询，建议补充以下索引：

- `notification(receiver_id, action_type, create_time)`：通知列表与通知概览
- `notification(receiver_id, is_read)`：未读数量统计
- `audit_log(artwork_id, audit_time)`：作品最新审核记录与驳回原因查询
- `artwork_like(user_id, artwork_id)`：点赞状态、批量点赞状态
- `artwork_view(user_id, view_time)`：个人浏览记录
- `comment(artwork_id, create_time)`：作品评论列表
- `chat_conversation(user1_id, last_message_time)` 与 `chat_conversation(user2_id, last_message_time)`：会话列表
- `chat_message(conversation_id, send_time)`：会话消息列表
- `artwork(status, create_time)` 与 `artwork(status, hot_score, last_active_time)`：最新作品、热门作品、审核列表

可直接执行：

```bash
mysql -uroot -ptianqi985 art < /Users/upupup/project/java/scripts/add_performance_indexes.sql
```
