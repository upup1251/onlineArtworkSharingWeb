# 在线艺术分享网站 API 文档

## 1 用户模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 用户注册✅ | POST | /users | 创建新用户 |
| 用户登录✅ | POST | /login | 用户登录获取JWT |
| 获取当前用户信息✅ | GET | /users/me | 获取当前登录用户 |
| 获取用户信息✅ | GET | /users/{id} | 获取指定用户信息 |
| 修改用户信息✅ | PATCH | /users/{id} | 修改用户资料 |
| 上传头像✅ | POST | /users/avatar | 上传用户头像 |
| 获取用户作品✅ | GET | /users/artworks | 获取用户发布的作品 |
| 获取用户收藏✅ | GET | /users/favorites | 获取用户收藏作品 |
| 获取用户点赞✅ | GET | /users/likes | 获取用户点赞作品 |

---

## 2 作品模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 发布作品✅ | POST | /artworks | 发布作品 |
| 上传作品资源✅ | POST | /artworks/{id}/resources | 上传图片或视频 |
| 获取作品详情✅ | GET | /artworks/{id} | 获取作品信息 |
| 获取作品列表✅ | GET | /artworks | 分页获取作品 |
| 删除作品✅ | DELETE | /artworks/{id} | 删除作品 |
| 修改作品✅ | PATCH | /artworks | 修改作品信息 |
| 获取作品资源✅ | GET | /artworks/{id}/resources | 获取作品资源 |
| 浏览作品✅ | POST | /artworks/{id}/view | 记录浏览 |


---

## 3 评论模块


| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 发表评论✅ | POST | /comments | 发布评论 |
| 获取评论列表✅ | GET | /comments/{id} | 获取作品评论 |
| 删除评论✅ | DELETE | /comments/{id} | 删除评论 |
| 评论点赞✅ | POST | /comments/like/{id} | 点赞评论 |
| 取消评论点赞✅ | DELETE | /comments/like/{id} | 取消点赞 |

---

## 4 作品点赞模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 点赞作品✅ | POST | /artworks/like/{id} | 点赞作品 |
| 取消点赞✅ | DELETE | /artworks/like/{id} | 取消点赞 |
| 查询点赞状态✅ | GET | /artworks/like/{id} | 是否已点赞 |

---

## 5 收藏模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 收藏作品✅ | POST | /artworks/{id}/favorite | 收藏作品 |
| 取消收藏✅ | DELETE | /artworks/{id}/favorite | 取消收藏 |
| 获取收藏列表✅ | GET | /users/{id}/favorites | 获取收藏作品 |

---

## 6 关注模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 关注用户✅ | POST | /users/follow/{id} | 关注用户 |
| 取消关注✅ | DELETE | /users/follow/{id} | 取消关注 |
| 获取关注列表✅ | GET | /users/followed | 用户关注的人 |
| 获取粉丝列表✅ | GET | /users/follower | 用户粉丝 |


---

## 7 标签模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 获取标签列表✅ | GET | /tags | 获取所有标签 |
| 搜索标签✅ | GET | /tags/{name} | 根据关键字搜索 |
| 添加标签✅ | POST | /tags | 创建新标签 |
| 通过标签获取作品✅ | GET | /artworks/tags/{id} | 获取标签作品列表 |


---

## 8 分类模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 获取分类树✅ | GET | /categories | 获取所有分类 |
| 获取分类作品✅ | GET | /artworks/categories/{id} | 分类作品列表 |

---

## 9 私信模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 获取会话列表✅ | GET | /conversations | 获取聊天列表 |
| 创建会话✅ | POST | /conversations/{id} | 创建与指定用户的聊天会话 |
| 获取聊天记录✅ | GET | /conversations/messages/{id} | 获取聊天消息 |
| 发送消息✅ | POST | /conversations/messages | 发送私信 |
| 标记已读✅ | PATCH | /conversations/read/{id} | 标记消息已读 |

---

## 10 通知模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 获取通知✅ | GET | /notifications | 获取通知列表 |
| 未读数量✅ | GET | /notifications/unread-count | 获取未读数 |
| 标记已读✅ | PATCH | /notifications/read/{id} | 标记通知已读 |

---

## 11 举报模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 举报内容✅ | POST | /reports | 举报作品/用户/评论 |
| 获取我的举报✅ | GET | /reports | 查询我的举报 |

---

## 12 管理员模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 举报列表 | GET | /admin/reports | 获取举报 |
| 处理举报 | PATCH | /admin/reports/{id} | 处理举报 |
| 待审核作品 | GET | /admin/artworks/pending | 获取待审核 |
| 审核作品 | PATCH | /admin/artworks/{id}/audit | 审核作品 |
| 封禁用户 | PATCH | /admin/users/{id}/ban | 封禁用户 |

---

## 13 推荐与排行

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 推荐作品 | GET | /recommend/artworks | 推荐算法 |
| 热门作品 | GET | /artworks/hot | 热门排行 |
| 浏览历史 | GET | /users/me/history | 浏览记录 |

---

## 14 搜索模块

| 接口 | Method | URL | 描述 |
|---|---|---|---|
| 搜索作品 | GET | /search/artworks | 搜索作品 |
| 搜索用户 | GET | /search/users | 搜索用户 |
| 搜索标签 | GET | /search/tags | 搜索标签 |


