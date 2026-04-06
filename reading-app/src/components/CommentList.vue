<template>
  <div class="comment-list">
    <!-- 发表评论区域 -->
    <div class="comment-form" v-if="isLogin">
      <el-input
        v-model="newComment.content"
        type="textarea"
        :rows="3"
        placeholder="写下你的书评..."
        maxlength="500"
        show-word-limit
      />
      <div class="form-actions">
        <div class="rating-input">
          <span>评分：</span>
          <el-rate v-model="newComment.rating" />
        </div>
        <el-button type="primary" @click="submitComment" :loading="submitting">
          发表评论
        </el-button>
      </div>
    </div>
    <div class="login-tip" v-else>
      <el-button type="primary" @click="$router.push('/login')">登录后发表评论</el-button>
    </div>

    <!-- 评论列表 -->
    <div class="comments-container">
      <div class="comments-header">
        <h3>读者评论 ({{ total }})</h3>
        <el-select v-model="sortBy" size="default" @change="loadComments">
          <el-option label="最新评论" value="latest" />
          <el-option label="最热评论" value="hot" />
          <el-option label="评分最高" value="highest" />
        </el-select>
      </div>

      <div v-loading="loading">
        <div v-if="comments.length === 0" class="empty-comments">
          <el-empty description="暂无评论，快来抢沙发吧~" />
        </div>

        <div v-else class="comments-wrapper">
          <div
            v-for="comment in comments"
            :key="comment.id"
            class="comment-item"
          >
            <div class="comment-header">
              <el-avatar :size="40" :src="comment.userAvatar">
                {{ comment.userNickname?.charAt(0) || 'U' }}
              </el-avatar>
              <div class="comment-user-info">
                <span class="username">{{ comment.userNickname || '匿名用户' }}</span>
                <div class="comment-meta">
                  <el-rate v-model="comment.rating" disabled size="small" />
                  <span class="comment-time">{{ formatTime(comment.createdTime) }}</span>
                </div>
              </div>
            </div>
            <div class="comment-content">
              {{ comment.content }}
            </div>
            <div class="comment-actions">
              <el-button
                text
                size="small"
                @click="handleLike(comment)"
                :class="{ 'liked': comment.hasLiked }"
              >
                <HeartIcon :filled="comment.hasLiked" :className="comment.hasLiked ? 'heart-icon liked' : 'heart-icon'" />
                {{ comment.likeCount || 0 }}
              </el-button>
              <el-button text size="small" @click="showReplyForm(comment)">
                <el-icon><ChatLineRound /></el-icon>
                回复
              </el-button>
              <el-button text size="small" @click="handleReport(comment)">
                <el-icon><WarningFilled /></el-icon>
                举报
              </el-button>
              <el-button
                v-if="canDelete(comment)"
                text
                size="small"
                type="danger"
                @click="handleDelete(comment)"
              >
                <el-icon><Delete /></el-icon>
                删除
              </el-button>
            </div>

            <!-- 回复输入框 -->
            <div v-if="replyForm.commentId === comment.id" class="reply-form-container">
              <el-input
                v-model="replyForm.content"
                type="textarea"
                :rows="2"
                :placeholder="`回复 @${replyForm.parentNickname}...`"
                maxlength="200"
                show-word-limit
                class="reply-input"
              />
              <div class="reply-form-actions">
                <el-button size="small" @click="cancelReply">取消</el-button>
                <el-button type="primary" size="small" @click="submitReply" :loading="replySubmitting">
                  提交回复
                </el-button>
              </div>
            </div>

            <!-- 回复列表 -->
            <div v-if="comment.replies && comment.replies.length > 0" class="replies-section">
              <div
                v-for="reply in comment.replies"
                :key="reply.id"
                class="reply-item"
              >
                <el-avatar :size="32" :src="reply.userAvatar">
                  {{ reply.userNickname?.charAt(0) || 'U' }}
                </el-avatar>
                <div class="reply-content">
                  <span class="reply-username">{{ reply.userNickname }}</span>
                  <span v-if="reply.replyToNickname" class="reply-to">回复 <span class="reply-target">@{{ reply.replyToNickname }}</span>：</span>
                  <span class="reply-text">{{ reply.content }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 分页 -->
      <div class="pagination-wrapper" v-if="total > pageSize">
        <el-pagination
          v-model:current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          layout="prev, pager, next"
          @current-change="loadComments"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ChatLineRound, WarningFilled, Delete } from '@element-plus/icons-vue'
import HeartIcon from '@/components/HeartIcon.vue'
import { useUserStore } from '@/stores/user'
import { bookApi, commentApi } from '@/utils/api'

const props = defineProps({
  bookId: {
    type: [String, Number],
    required: true
  }
})

const emit = defineEmits(['comment-added'])

const userStore = useUserStore()

const comments = ref([])
const loading = ref(false)
const submitting = ref(false)
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const sortBy = ref('latest')

const newComment = ref({
  content: '',
  rating: 5
})

// 回复相关的状态
const replyForm = ref({
  commentId: null,
  content: '',
  parentNickname: ''
})
const replySubmitting = ref(false)

const isLogin = computed(() => userStore.isLogin)
const userInfo = computed(() => userStore.userInfo)

// 加载评论
const loadComments = async () => {
  loading.value = true
  try {
    const response = await bookApi.getBookComments(props.bookId)
    if (response.code === 200) {
      comments.value = response.data || []
      total.value = comments.value.length
      // 加载每个评论的点赞状态
      for (const comment of comments.value) {
        if (isLogin.value) {
          try {
            const likeStatus = await commentApi.checkLike(comment.id)
            if (likeStatus.code === 200) {
              comment.hasLiked = likeStatus.data.hasLiked
            }
          } catch (e) {
            comment.hasLiked = false
          }
        } else {
          comment.hasLiked = false
        }
      }
    }
  } catch (error) {
    ElMessage.error('加载评论失败')
    console.error('Load comments error:', error)
  } finally {
    loading.value = false
  }
}

// 发表评论
const submitComment = async () => {
  if (!newComment.value.content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  submitting.value = true
  try {
    const response = await bookApi.addBookComment(props.bookId, {
      content: newComment.value.content,
      rating: newComment.value.rating
    })
    if (response.code === 200) {
      ElMessage.success('评论成功')
      newComment.value.content = ''
      newComment.value.rating = 5
      loadComments()
      // 触发父组件重新加载图书详情，更新评分
      emit('comment-added')
    } else {
      ElMessage.error(response.message || '评论失败')
    }
  } catch (error) {
    ElMessage.error('评论失败')
    console.error('Submit comment error:', error)
  } finally {
    submitting.value = false
  }
}

// 点赞评论
const handleLike = async (comment) => {
  if (!isLogin.value) {
    ElMessage.warning('请先登录后再点赞')
    return
  }
  try {
    if (comment.hasLiked) {
      // 取消点赞
      const response = await commentApi.unlike(comment.id)
      if (response.code === 200) {
        ElMessage.success('已取消点赞')
        comment.likeCount = (comment.likeCount || 0) - 1
        comment.hasLiked = false
      } else {
        ElMessage.error('取消失败')
      }
    } else {
      // 点赞
      const response = await commentApi.like(comment.id)
      if (response.code === 200) {
        ElMessage.success('点赞成功')
        comment.likeCount = (comment.likeCount || 0) + 1
        comment.hasLiked = true
      } else {
        ElMessage.warning(response.message || '您已点赞过')
      }
    }
  } catch (error) {
    ElMessage.error('操作失败')
    console.error('Like comment error:', error)
  }
}

// 显示回复输入框
const showReplyForm = (comment) => {
  if (!isLogin.value) {
    ElMessage.warning('请先登录后再回复')
    return
  }
  replyForm.value.commentId = comment.id
  replyForm.value.content = ''
  replyForm.value.parentNickname = comment.userNickname || '匿名用户'
}

// 取消回复
const cancelReply = () => {
  replyForm.value.commentId = null
  replyForm.value.content = ''
  replyForm.value.parentNickname = ''
}

// 提交回复
const submitReply = async () => {
  if (!replyForm.value.content.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  replySubmitting.value = true
  try {
    const response = await commentApi.replyComment(replyForm.value.commentId, {
      content: replyForm.value.content
    })
    if (response.code === 200) {
      ElMessage.success('回复成功')
      replyForm.value.commentId = null
      replyForm.value.content = ''
      replyForm.value.parentNickname = ''
      loadComments()
    } else {
      ElMessage.error(response.message || '回复失败')
    }
  } catch (error) {
    ElMessage.error('回复失败')
    console.error('Submit reply error:', error)
  } finally {
    replySubmitting.value = false
  }
}

// 回复评论
const handleReply = (comment) => {
  showReplyForm(comment)
}

// 举报评论
const handleReport = (comment) => {
  ElMessageBox.prompt('请输入举报原因', '提示', {
    confirmButtonText: '提交',
    cancelButtonText: '取消',
    type: 'warning',
    inputPattern: /.+/,
    inputErrorMessage: '请输入原因'
  }).then(async ({ value }) => {
    try {
      const response = await commentApi.report(comment.id, value)
      if (response.code === 200) {
        ElMessage.success('举报已提交，感谢你的反馈')
      } else {
        ElMessage.warning(response.message || '您已举报过该评论')
      }
    } catch (error) {
      ElMessage.error('举报失败')
      console.error('Report comment error:', error)
    }
  }).catch(() => {})
}

// 删除评论
const handleDelete = (comment) => {
  ElMessageBox.confirm('确定要删除这条评论吗？', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    // TODO: 实现删除 API
    ElMessage.success('删除成功')
    loadComments()
  }).catch(() => {})
}

// 判断是否可以删除（管理员或作者本人）
const canDelete = (comment) => {
  return userInfo.value?.role === 'ADMIN' || comment.userId === userInfo.value?.id
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`

  return date.toLocaleDateString('zh-CN')
}

onMounted(() => {
  loadComments()
})
</script>

<style scoped>
.comment-list {
  padding: 10px;
}

.comment-form {
  margin-bottom: 20px;
  padding: 20px;
  background: #fafafa;
  border-radius: 8px;
}

.form-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.rating-input {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: #666;
}

.login-tip {
  padding: 20px;
  text-align: center;
  background: #fafafa;
  border-radius: 8px;
  margin-bottom: 20px;
}

.comments-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.comments-header h3 {
  margin: 0;
  font-size: 16px;
  color: #333;
}

.empty-comments {
  padding: 40px 0;
}

.comment-item {
  padding: 15px 0;
  border-bottom: 1px solid #eee;
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-header {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}

.comment-user-info {
  flex: 1;
}

.username {
  display: block;
  font-size: 14px;
  font-weight: 500;
  color: #333;
  margin-bottom: 4px;
}

.comment-meta {
  display: flex;
  align-items: center;
  gap: 10px;
}

.comment-time {
  font-size: 12px;
  color: #999;
}

.comment-content {
  font-size: 14px;
  line-height: 1.6;
  color: #333;
  margin-bottom: 12px;
}

.comment-actions {
  display: flex;
  gap: 10px;
}

.comment-actions .el-button {
  color: #666;
}

.comment-actions .el-button:hover {
  color: #409eff;
}

/* 点赞按钮已点赞状态 */
.comment-actions .el-button.liked {
  color: #f56c6c;
}

.comment-actions .el-button.liked:hover {
  color: #f78989;
}

/* 点赞图标动画 */
.comment-actions .el-button.liked .el-icon {
  animation: likeAnimation 0.3s ease-in-out;
}

@keyframes likeAnimation {
  0% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.3);
  }
  100% {
    transform: scale(1);
  }
}

/* 回复输入框样式 */
.reply-form-container {
  margin-top: 12px;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 8px;
}

.reply-input {
  margin-bottom: 10px;
}

.reply-form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.replies-section {
  margin-top: 12px;
  padding: 12px;
  background: #f9f9f9;
  border-radius: 8px;
}

.reply-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 8px 0;
}

.reply-item:not(:last-child) {
  border-bottom: 1px solid #eee;
}

.reply-content {
  flex: 1;
  font-size: 13px;
  line-height: 1.5;
}

.reply-username {
  font-weight: 500;
  color: #666;
}

.reply-to {
  color: #999;
  font-size: 12px;
}

.reply-target {
  color: #409eff;
  font-weight: 500;
}

.reply-text {
  color: #333;
}

.pagination-wrapper {
  margin-top: 20px;
  text-align: center;
}
</style>
