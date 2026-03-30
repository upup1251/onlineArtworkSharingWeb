<template>
    <div class="comment-item" :data-comment-id="comment.commentId">
        <!-- 左侧头像 -->
        <div class="left">
            <el-avatar :src="avatar" class="avatar clickable" @click="$emit('viewUser', comment.userId)" />
        </div>

        <!-- 右侧内容 -->
        <div class="right">
            <div class="content">
                <div class="username clickable" @click="$emit('viewUser', comment.userId)">
                    {{ comment.username }}
                    <span v-if="comment.userId === artworkAuthorId" class="author-badge">作者</span>
                    <span v-if="comment.parentId !== 0" class="reply-to">
                        <el-icon>
                            <CaretRight />
                        </el-icon> {{ comment.parentName }}
                    </span>
                </div>
                <div class="time">{{ formatDate(comment.createTime) }}</div>
            </div>

            <!-- 评论内容 -->
            <div class="comment-content">{{ comment.content }}</div>

            <!-- 操作按钮 -->
            <div class="comment-actions">
                <!-- 点赞按钮 -->
                <span v-if="interactive" class="action-btn like-btn" :class="{ liked: liked }" @click="$emit('like', comment.commentId)">
                    <HeartFilled v-if="liked" />
                    <HeartNoFill v-else />
                    <span class="like-count">{{ likeCount }}</span>
                </span>
                <span v-else class="action-btn like-btn is-disabled" :class="{ liked: liked }">
                    <HeartFilled v-if="liked" />
                    <HeartNoFill v-else />
                    <span class="like-count">{{ likeCount }}</span>
                </span>

                <!-- 回复按钮 -->
                <span v-if="interactive" class="action-btn reply-btn" @click="$emit('reply', comment)">
                    <el-icon>
                        <ChatRound />
                    </el-icon>
                    回复
                </span>

                <el-dropdown
                    v-if="currentUserId && comment.userId !== currentUserId && canReport"
                    trigger="click"
                    @command="handleCommand"
                >
                    <span class="action-btn more-btn">
                        <el-icon>
                            <MoreFilled />
                        </el-icon>
                    </span>
                    <template #dropdown>
                        <el-dropdown-menu>
                            <el-dropdown-item command="report">举报</el-dropdown-item>
                        </el-dropdown-menu>
                    </template>
                </el-dropdown>

                <!-- 删除按钮 -->
                <span v-if="interactive && comment.userId === currentUserId" class="action-btn del-btn"
                    @click="$emit('delete', comment.commentId)">
                    <el-icon>
                        <Delete />
                    </el-icon>
                    删除
                </span>
            </div>

<!-- 回复输入框 -->
<div v-if="interactive && replyVisibleId === comment.commentId" class="reply-box">
  <input
    type="text"
  @input="$emit('update:replyContent', $event.target.value)" 

    placeholder="写下你的回复..."
    class="reply-input"
  />
  <button class="reply-submit-btn" @click="$emit('submitReply', comment)">
    发送
  </button>
</div>

        </div>
    </div>
</template>

<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { MoreFilled } from '@element-plus/icons-vue'
import HeartFilled from '@/icons/heartFilled.vue'
import HeartNoFill from '@/icons/heartNoFill.vue'
import { formatRelativeDateTime as formatDate } from '@/utils/date'

const props = defineProps({
    comment: Object,
    currentUserId: Number,
    artworkAuthorId: Number,
    interactive: {
        type: Boolean,
        default: true
    },
    canReport: {
        type: Boolean,
        default: true
    },
    avatar: String,
    liked: Boolean,
    likeCount: Number,
    replyVisibleId: Number,
    replyContent: String
})

const emit = defineEmits(['like', 'reply', 'delete', 'submitReply','update:replyContent', 'viewUser', 'report'])

/**
 * 作用：处理handleCommand相关逻辑。
 * 输入：command。
 * 输出：无返回值或对应处理结果。
 */
function handleCommand(command) {
  if (command === 'report') {
    emit('report', props.comment)
  }
}
</script>

<style scoped>
.comment-item {
    display: flex;
    gap: 10px;
    padding: 10px 0;
}

.left .avatar {
    width: 40px;
    height: 40px;
}

.clickable {
    cursor: pointer;
}

.right {
    display: flex;
    flex-direction: column;
    flex: 1;
}

.content {
    display: flex;
    gap: 8px;
    align-items: center;
    margin-bottom: 6px;
}

.username {
    font-weight: bold;
}

.username:hover {
    color: #2f80ff;
}

.reply-to {
    font-weight: normal;
    color: #666;
    font-size: 13px;
    margin-left: 4px;
}

.author-badge {
    display: inline-flex;
    align-items: center;
    margin-left: 6px;
    padding: 1px 6px;
    border-radius: 999px;
    background: #eef4ff;
    color: #2f80ff;
    font-size: 11px;
    font-weight: 600;
    vertical-align: middle;
}

.time {
    color: #999;
    font-size: 12px;
}

.comment-content {
    font-size: 15px;
    margin-bottom: 6px;
}

.comment-actions {
    display: flex;
    gap: 16px;
    font-size: 14px;
}

.action-btn {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    cursor: pointer;
    color: #999;
    transition: color 0.2s;
}

.action-btn:hover:not(.liked) {
    color: #333;
}

.action-btn.is-disabled {
    cursor: default;
    opacity: 0.65;
}

.like-btn.liked {
    color: red;
}

.more-btn {
    color: #8b93a1;
}

.more-btn:hover {
    color: #cc4b4b;
}
.reply-box {
  display: flex;
  gap: 8px;           /* 输入框和按钮间距 */
  margin-top: 8px;
  align-items: center;
}

.reply-input {
  flex: 1;             /* 占满剩余宽度 */
  padding: 8px 14px;
  border: 1px solid #dcdfe6;
  border-radius: 20px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.reply-input:focus {
  border-color: #409eff;                /* Element UI 蓝色 */
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

.reply-submit-btn {
  padding: 6px 18px;
  background-color: #409eff;
  color: #fff;
  border: none;
  border-radius: 20px;
  font-size: 14px;
  cursor: pointer;
  transition: background-color 0.2s, transform 0.1s;
}

.reply-submit-btn:hover {
  background-color: #66b1ff;
  transform: translateY(-1px);  /* 悬浮微动感 */
}
</style>
