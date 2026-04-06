<template>
  <div class="book-detail" v-loading="loading">
    <!-- 书籍封面和基本信息 -->
    <div class="book-header" v-if="book">
      <div class="cover-container">
        <img
          v-if="book.coverImage"
          :src="book.coverImage"
          :alt="book.title"
          class="book-cover"
          @error="handleImageError"
        >
        <div v-else class="book-cover book-cover-placeholder">
          <el-icon :size="80"><Picture /></el-icon>
        </div>
      </div>
      <div class="book-info">
        <h1 class="book-title">{{ book.title }}</h1>
        <div class="book-meta">
          <span class="author">作者：{{ book.author }}</span>
          <span class="category">分类：{{ book.categoryName || categoryIdToName(book.categoryId) }}</span>
          <span class="word-count">字数：{{ formatWordCount(book.wordCount) }}</span>
        </div>
        <div class="rating-section">
          <el-rate
            v-model="displayRating"
            disabled
            show-score
            text-color="#ff9900"
            score-template="{value}分"
          />
          <span class="rating-count">({{ book.ratingCount || 0 }}人评价)</span>
        </div>
        <div class="description">
          <h3>简介</h3>
          <p>{{ book.description || '暂无简介' }}</p>
        </div>
        <div class="action-buttons">
          <el-button 
            type="primary" 
            size="large"
            @click="addToBookshelf"
            :loading="addingToShelf"
          >
            加入书架
          </el-button>
          <el-button 
            type="success" 
            size="large"
            @click="startReading"
          >
            开始阅读
          </el-button>
          <el-button 
            type="warning" 
            size="large"
            @click="tryReading"
            v-if="!isVip"
          >
            试读
          </el-button>
        </div>
      </div>
    </div>

    <!-- 详细信息和评论 -->
    <div class="book-content" v-if="book">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="详情信息" name="detail">
          <div class="detail-info">
            <el-descriptions :column="2" border>
              <el-descriptions-item label="书籍ID">{{ book.id }}</el-descriptions-item>
              <el-descriptions-item label="作者">{{ book.author }}</el-descriptions-item>
              <el-descriptions-item label="状态">{{ book.status === 1 ? '连载中' : '已完结' }}</el-descriptions-item>
              <el-descriptions-item label="字数">{{ formatWordCount(book.wordCount) }}</el-descriptions-item>
              <el-descriptions-item label="更新时间">{{ formatDate(book.updatedTime) }}</el-descriptions-item>
              <el-descriptions-item label="分类">
                {{ book.categoryName || categoryIdToName(book.categoryId) }}
              </el-descriptions-item>
              <el-descriptions-item label="平均评分">{{ book.rating?.toFixed(1) }}分</el-descriptions-item>
              <el-descriptions-item label="评价人数">{{ book.ratingCount }}人</el-descriptions-item>
            </el-descriptions>
          </div>
        </el-tab-pane>
        
        <el-tab-pane label="读者评论" name="comments">
          <div class="comments-section">
            <CommentList :key="bookId" :book-id="bookId" @comment-added="loadBookDetail" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Picture } from '@element-plus/icons-vue'
import CommentList from '@/components/CommentList.vue'
import { useUserStore } from '@/stores/user'
import { bookApi, bookshelfApi } from '@/utils/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const bookId = computed(() => route.params.id)
const book = ref(null)
const displayRating = ref(0)
const activeTab = ref('detail')
const addingToShelf = ref(false)
const loading = ref(false)

const isVip = computed(() => userStore.userInfo?.role === 'ADMIN')

const handleImageError = () => {
  // 图片加载失败时，显示占位符
  if (book.value) {
    book.value.coverImage = null
  }
}

const formatWordCount = (count) => {
  if (!count) return '0字'
  if (count >= 10000) {
    return `${(count / 10000).toFixed(1)}万字`
  }
  return `${count}字`
}

const formatDate = (date) => {
  if (!date) return ''
  return new Date(date).toLocaleDateString('zh-CN')
}

const formatFileSize = (bytes) => {
  if (!bytes) return '0 KB'
  if (bytes >= 1048576) {
    return `${(bytes / 1048576).toFixed(2)} MB`
  }
  if (bytes >= 1024) {
    return `${(bytes / 1024).toFixed(2)} KB`
  }
  return `${bytes} B`
}

const categoryIdToName = (categoryId) => {
  const categories = {
    1: '玄幻奇幻',
    2: '武侠仙侠',
    3: '都市言情',
    4: '历史军事',
    5: '科幻灵异',
    6: '网游竞技',
    7: '女生频道',
    8: '出版精品',
    9: '经典文学',
    10: '测试分类'
  }
  return categories[categoryId] || '未知分类'
}

const addToBookshelf = async () => {
  if (!userStore.isLogin) {
    ElMessageBox.confirm('请先登录后再加入书架', '提示', {
      confirmButtonText: '去登录',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      router.push('/login')
    })
    return
  }

  try {
    addingToShelf.value = true
    await bookshelfApi.addToBookshelf(bookId.value)
    ElMessage.success('已加入书架')
  } catch (error) {
    ElMessage.error(error.message || '加入书架失败')
  } finally {
    addingToShelf.value = false
  }
}

const startReading = () => {
  if (!userStore.isLogin) {
    ElMessageBox.confirm('请先登录后再开始阅读', '提示', {
      confirmButtonText: '去登录',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      router.push('/login')
    })
    return
  }
  router.push(`/reader/${bookId.value}`)
}

const tryReading = () => {
  if (!userStore.isLogin) {
    router.push('/login')
    return
  }
  // 实现试读逻辑
  ElMessage.info('试读功能开发中...')
}

const loadBookDetail = async () => {
  loading.value = true
  try {
    const response = await bookApi.getBookDetail(bookId.value)
    book.value = response.data || {}
    // 构建完整的封面图片 URL
    if (book.value.coverImage) {
      book.value.coverImage = `/api/uploads/${book.value.coverImage}`
    }
    // 更新评分显示（后端返回的字段是 rating）
    displayRating.value = book.value?.rating || 0
  } catch (error) {
    ElMessage.error('获取书籍详情失败')
    console.error('Load book detail error:', error)
  } finally {
    loading.value = false
  }
}

// 监听路由变化，重新加载书籍详情
watch(() => route.params.id, () => {
  book.value = null
  loadBookDetail()
})

onMounted(() => {
  loadBookDetail()
})
</script>

<style scoped>
.book-detail {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.book-header {
  display: flex;
  gap: 30px;
  margin-bottom: 30px;
  padding: 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.cover-container {
  flex-shrink: 0;
}

.book-cover {
  width: 200px;
  height: 280px;
  object-fit: cover;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.book-cover-placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f5f5;
  color: #999;
}

.book-info {
  flex: 1;
}

.book-title {
  font-size: 28px;
  font-weight: bold;
  margin: 0 0 15px 0;
  color: #333;
}

.book-meta {
  display: flex;
  gap: 20px;
  margin-bottom: 15px;
  flex-wrap: wrap;
}

.book-meta span {
  font-size: 14px;
  color: #666;
}

.rating-section {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 20px;
}

.rating-count {
  font-size: 14px;
  color: #666;
}

.description h3 {
  margin: 0 0 10px 0;
  color: #333;
}

.description p {
  font-size: 14px;
  line-height: 1.6;
  color: #666;
  white-space: pre-wrap;
}

.action-buttons {
  display: flex;
  gap: 15px;
  margin-top: 20px;
}

.book-content {
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.detail-info {
  padding: 20px;
}

.comments-section {
  padding: 20px;
}

@media (max-width: 768px) {
  .book-header {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }
  
  .book-meta {
    justify-content: center;
  }
  
  .action-buttons {
    justify-content: center;
  }
  
  .book-cover {
    width: 150px;
    height: 210px;
  }
}
</style>