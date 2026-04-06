<template>
  <div class="note-detail" v-loading="loading">
    <div class="note-container" v-if="note">
      <!-- 笔记头部 -->
      <div class="note-header">
        <h1 class="note-title">{{ note.title || '无题' }}</h1>
        <div class="note-meta">
          <div class="author-info">
            <el-avatar :size="40">{{ authorName?.charAt(0) || 'U' }}</el-avatar>
            <div class="author-details">
              <span class="author-name">{{ authorName || '匿名' }}</span>
              <span class="publish-time">{{ formatDate(note.createdTime) }}</span>
            </div>
          </div>
          <div class="note-tags" v-if="note.tags">
            <el-tag
              v-for="tag in note.tags.split(',')"
              :key="tag"
              size="small"
            >
              {{ tag.trim() }}
            </el-tag>
          </div>
        </div>
      </div>

      <!-- 笔记内容 -->
      <div class="note-content" v-html="note.content"></div>

      <!-- 笔记统计 -->
      <div class="note-stats-bar">
        <span><el-icon><View /></el-icon> {{ note.viewCount }} 阅读</span>
        <span><HeartIcon :filled="false" className="heart-icon" /> {{ likeCount }} 点赞</span>
        <span><el-icon><ChatSquare /></el-icon> {{ comments.length }} 评论</span>
      </div>

      <!-- 操作按钮 -->
      <div class="note-actions">
        <el-button
          :type="isLiked ? 'primary' : 'default'"
          @click="toggleLike"
          :class="{ liked: isLiked }"
        >
          <HeartIcon :filled="isLiked" :className="isLiked ? 'heart-icon liked' : 'heart-icon'" />
          {{ isLiked ? '已点赞' : '点赞' }}
        </el-button>
        <el-button @click="goBack">返回</el-button>
      </div>

      <!-- 评论区 -->
      <div class="comments-section">
        <h3>评论</h3>
        <!-- 发表评论 -->
        <div class="comment-form">
          <el-input
            v-model="commentContent"
            type="textarea"
            :rows="3"
            placeholder="写下你的评论..."
            maxlength="500"
            show-word-limit
          />
          <el-button type="primary" @click="submitComment" :loading="submitting">
            发表评论
          </el-button>
        </div>

        <!-- 评论列表 -->
        <div class="comments-list">
          <div
            v-for="comment in comments"
            :key="comment.id"
            class="comment-item"
          >
            <div class="comment-header">
              <el-avatar :size="32">{{ comment.authorName?.charAt(0) || 'U' }}</el-avatar>
              <span class="comment-author">{{ comment.authorName || '匿名' }}</span>
              <span class="comment-time">{{ formatDate(comment.createdTime) }}</span>
            </div>
            <div class="comment-content">{{ comment.content }}</div>
          </div>
          <el-empty v-if="comments.length === 0" description="暂无评论" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { View, ChatSquare } from '@element-plus/icons-vue'
import HeartIcon from '@/components/HeartIcon.vue'
import { notesSquareApi, noteApi } from '@/utils/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const note = ref(null)
const likeCount = ref(0)
const isLiked = ref(false)
const comments = ref([])
const commentContent = ref('')
const authorName = ref('')

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`

  return date.toLocaleDateString('zh-CN')
}

const loadNoteDetail = async () => {
  loading.value = true
  try {
    const response = await notesSquareApi.getDetail(route.params.id)
    if (response.code === 200 && response.data) {
      note.value = response.data.note
      likeCount.value = response.data.likeCount || 0
      isLiked.value = response.data.isLiked || false
      comments.value = response.data.comments || []
      authorName.value = response.data.authorName || '匿名'
    }
  } catch (error) {
    console.error('加载笔记失败:', error)
    ElMessage.error('加载笔记失败')
  } finally {
    loading.value = false
  }
}

const toggleLike = async () => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }

  try {
    if (isLiked.value) {
      await noteApi.unlike(note.value.id)
      isLiked.value = false
      likeCount.value--
      ElMessage.success('已取消点赞')
    } else {
      await noteApi.like(note.value.id)
      isLiked.value = true
      likeCount.value++
      ElMessage.success('点赞成功')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

const submitComment = async () => {
  if (!commentContent.value.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }

  submitting.value = true
  try {
    await noteApi.addComment(note.value.id, { content: commentContent.value })
    commentContent.value = ''
    ElMessage.success('评论成功')
    loadNoteDetail()
  } catch (error) {
    ElMessage.error('评论失败')
  } finally {
    submitting.value = false
  }
}

const goBack = () => {
  router.back()
}

onMounted(() => {
  loadNoteDetail()
})
</script>

<style scoped>
.note-detail {
  max-width: 900px;
  margin: 0 auto;
  padding: 20px;
}

.note-container {
  background: white;
  border-radius: 12px;
  padding: 40px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.note-header {
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.note-title {
  font-size: 28px;
  font-weight: bold;
  color: #333;
  margin-bottom: 15px;
}

.note-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.author-details {
  display: flex;
  flex-direction: column;
}

.author-name {
  font-weight: bold;
  color: #333;
}

.publish-time {
  font-size: 14px;
  color: #999;
}

.note-tags {
  display: flex;
  gap: 8px;
}

.note-content {
  font-size: 16px;
  line-height: 1.8;
  color: #333;
  margin-bottom: 30px;
  min-height: 200px;
}

.note-content :deep(img) {
  max-width: 100%;
  border-radius: 8px;
  margin: 10px 0;
}

.note-stats-bar {
  display: flex;
  gap: 30px;
  padding: 20px 0;
  border-top: 1px solid #eee;
  border-bottom: 1px solid #eee;
  margin-bottom: 20px;
  color: #666;
  font-size: 14px;
}

.note-stats-bar span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.note-actions {
  display: flex;
  gap: 15px;
  margin-bottom: 30px;
}

/* 点赞按钮已点赞状态 */
.note-actions .el-button.liked {
  color: #f56c6c;
  border-color: #f56c6c;
  background-color: #fef0f0;
}

.note-actions .el-button.liked:hover {
  background-color: #fde2e2;
}

.comments-section {
  margin-top: 40px;
}

.comments-section h3 {
  margin-bottom: 20px;
  color: #333;
}

.comment-form {
  margin-bottom: 30px;
}

.comment-form .el-button {
  margin-top: 10px;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.comment-item {
  padding: 15px;
  background: #f9f9f9;
  border-radius: 8px;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.comment-author {
  font-weight: bold;
  color: #333;
}

.comment-time {
  font-size: 14px;
  color: #999;
}

.comment-content {
  color: #666;
  line-height: 1.6;
}
</style>
