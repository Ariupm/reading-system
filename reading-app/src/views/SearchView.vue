<template>
  <div class="search-page">
    <!-- 搜索区域 -->
    <div class="search-header">
      <div class="search-box">
        <el-input
          v-model="searchKeyword"
          placeholder="请输入书名、作者或关键词搜索..."
          size="large"
          clearable
          @keyup.enter="performSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
          <template #append>
            <el-button type="primary" @click="performSearch">
              搜索
            </el-button>
          </template>
        </el-input>
      </div>

      <!-- 高级搜索选项 -->
      <div class="advanced-search" v-if="showAdvanced">
        <el-row :gutter="20">
          <el-col :span="6">
            <el-select
              v-model="searchFilters.categoryId"
              placeholder="选择分类"
              clearable
              style="width: 100%"
            >
              <el-option label="全部分类" value=""></el-option>
              <el-option
                v-for="category in categories"
                :key="category.id"
                :label="category.name"
                :value="category.id"
              />
            </el-select>
          </el-col>

          <el-col :span="6">
            <el-select
              v-model="searchFilters.sortBy"
              placeholder="排序方式"
              style="width: 100%"
            >
              <el-option label="最新发布" value="newest"></el-option>
              <el-option label="最多阅读" value="popular"></el-option>
              <el-option label="最高评分" value="rating"></el-option>
              <el-option label="下载最多" value="downloads"></el-option>
            </el-select>
          </el-col>

          <el-col :span="6">
            <el-button @click="resetFilters">重置筛选</el-button>
          </el-col>
        </el-row>
      </div>

      <div class="search-toggle">
        <el-button link @click="showAdvanced = !showAdvanced">
          {{ showAdvanced ? '收起筛选' : '展开筛选' }}
          <el-icon>
            <ArrowUp v-if="showAdvanced" />
            <ArrowDown v-else />
          </el-icon>
        </el-button>
      </div>
    </div>

    <!-- 搜索结果区域 -->
    <div class="search-results" v-if="hasSearched">
      <!-- 结果统计 -->
      <div class="results-header">
        <div class="results-info">
          找到 <span class="result-count">{{ searchResults.length }}</span> 本相关图书
          <span v-if="searchKeyword"> 关键词："{{ searchKeyword }}"</span>
        </div>
        <div class="view-options">
          <el-button-group>
            <el-button
              :type="viewMode === 'grid' ? 'primary' : 'default'"
              @click="viewMode = 'grid'"
            >
              <el-icon><Grid /></el-icon>
            </el-button>
            <el-button
              :type="viewMode === 'list' ? 'primary' : 'default'"
              @click="viewMode = 'list'"
            >
              <el-icon><List /></el-icon>
            </el-button>
          </el-button-group>
        </div>
      </div>

      <!-- 热门搜索词 -->
      <div class="hot-searches" v-if="!searchKeyword && searchResults.length === 0">
        <h3>热门搜索</h3>
        <div class="hot-tags">
          <el-tag
            v-for="tag in hotSearchTags"
            :key="tag"
            class="hot-tag"
            @click="searchByTag(tag)"
          >
            {{ tag }}
          </el-tag>
        </div>
      </div>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-state">
        <el-empty description="正在搜索..." />
      </div>

      <!-- 搜索结果列表 -->
      <div v-else-if="searchResults.length > 0">
        <!-- 网格视图 -->
        <div v-if="viewMode === 'grid'" class="results-grid">
          <div
            v-for="book in paginatedResults"
            :key="book.id"
            class="book-card"
            @click="goToBookDetail(book.id)"
          >
            <div class="book-cover">
              <img :src="processCoverImage(book.coverImage)" :alt="book.title">
              <div class="book-overlay">
                <el-button circle icon="View" @click.stop="previewBook(book)" />
              </div>
            </div>
            <div class="book-info">
              <h3 class="book-title">{{ book.title }}</h3>
              <p class="book-author">{{ book.author }}</p>
              <div class="book-meta">
                <el-rate
                  v-model="book.rating"
                  disabled
                  show-score
                  score-template="{value}"
                  size="small"
                />
                <span class="view-count">{{ book.viewCount }}人阅读</span>
              </div>
              <div class="book-description">
                {{ book.description }}
              </div>
            </div>
          </div>
        </div>

        <!-- 列表视图 -->
        <div v-else class="results-list">
          <div
            v-for="book in paginatedResults"
            :key="book.id"
            class="book-list-item"
            @click="goToBookDetail(book.id)"
          >
            <div class="book-cover-small">
              <img :src="processCoverImage(book.coverImage)" :alt="book.title">
            </div>
            <div class="book-details">
              <div class="book-header">
                <h3>{{ book.title }}</h3>
                <el-tag type="success" size="small">已发布</el-tag>
              </div>
              <p class="author">{{ book.author }}</p>
              <p class="description">{{ book.description }}</p>
              <div class="book-stats">
                <el-rate
                  v-model="book.rating"
                  disabled
                  size="small"
                />
                <span class="stats-item">
                  <el-icon><User /></el-icon> {{ book.viewCount }}人阅读
                </span>
                <span class="stats-item">
                  <el-icon><Download /></el-icon> {{ book.downloadCount }}次下载
                </span>
              </div>
            </div>
            <div class="book-actions">
              <el-button type="primary" size="small" @click.stop="addToBookshelf(book)">
                加入书架
              </el-button>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <div class="pagination-wrapper" v-if="searchResults.length > pageSize">
          <el-pagination
            v-model:current-page="currentPage"
            :page-size="pageSize"
            :total="searchResults.length"
            layout="prev, pager, next, jumper, ->, total"
            @current-change="handlePageChange"
          />
        </div>
      </div>

      <!-- 无结果提示 -->
      <div v-else class="no-results">
        <el-empty description="没有找到相关图书">
          <el-button type="primary" @click="showAdvanced = true">尝试其他筛选条件</el-button>
        </el-empty>
      </div>
    </div>

    <!-- 默认推荐 -->
    <div class="recommend-section" v-else>
      <div class="section-header">
        <h2>📚 精品推荐</h2>
      </div>
      <div class="recommend-grid">
        <div
          v-for="book in recommendedBooks"
          :key="book.id"
          class="book-card"
          @click="goToBookDetail(book.id)"
        >
          <div class="book-cover">
            <img :src="processCoverImage(book.coverImage)" :alt="book.title">
            <div class="book-overlay">
              <el-icon><View /></el-icon>
              <span>查看详情</span>
            </div>
          </div>
          <div class="book-info">
            <h3 class="book-title">{{ book.title }}</h3>
            <p class="book-author">{{ book.author }}</p>
            <div class="book-meta">
              <el-rate
                v-model="book.rating"
                disabled
                show-score
                score-template="{value}"
                size="small"
              />
              <span class="view-count">{{ book.viewCount }}人阅读</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { bookApi } from '@/utils/api'

const route = useRoute()
const router = useRouter()

// 响应式数据
const searchKeyword = ref('')
const showAdvanced = ref(false)
const viewMode = ref('grid')
const currentPage = ref(1)
const pageSize = ref(12)
const hasSearched = ref(false)
const loading = ref(false)

// 搜索过滤条件
const searchFilters = reactive({
  categoryId: '',
  sortBy: 'newest'
})

// 分类列表
const categories = ref([])

// 热门搜索标签
const hotSearchTags = ref(['红楼梦', '西游记', '活着', '百年孤独', '三体', 'Java 编程'])

// 搜索结果列表
const searchResults = ref([])

// 推荐图书列表
const recommendedBooks = ref([])

// 处理封面图片路径
const processCoverImage = (coverImage) => {
  if (!coverImage) return '/placeholder-book.jpg'
  // 如果已经是完整路径，直接返回
  if (coverImage.startsWith('http://') || coverImage.startsWith('https://') || coverImage.startsWith('/')) {
    return coverImage
  }
  // 否则添加 /api/uploads/ 前缀
  return `/api/uploads/${coverImage}`
}

// 计算属性
const paginatedResults = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return searchResults.value.slice(start, end)
})

// 方法
const loadCategories = async () => {
  try {
    const res = await bookApi.getCategories()
    if (res.code === 200) {
      categories.value = res.data || []
    }
  } catch (error) {
    console.error('加载分类失败:', error)
  }
}

const loadRecommendedBooks = async () => {
  try {
    const res = await bookApi.getRecommendedBooks()
    if (res.code === 200 && res.data) {
      recommendedBooks.value = res.data.map(book => ({
        ...book,
        coverImage: book.coverImage ? `/api/uploads/${book.coverImage}` : null
      }))
    }
  } catch (error) {
    console.error('加载推荐图书失败:', error)
  }
}

const performSearch = async () => {
  if (!searchKeyword.value.trim() && !searchFilters.categoryId) {
    ElMessage.warning('请输入搜索关键词或选择分类')
    return
  }

  hasSearched.value = true
  currentPage.value = 1
  loading.value = true
  searchResults.value = []

  try {
    const params = new URLSearchParams()
    if (searchKeyword.value.trim()) {
      params.append('keyword', searchKeyword.value.trim())
    }
    if (searchFilters.categoryId) {
      params.append('categoryId', searchFilters.categoryId)
    }
    params.append('sortBy', searchFilters.sortBy || 'newest')

    const res = await fetch(`/api/book/search?${params.toString()}`, {
      headers: {
        'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
      }
    })

    const data = await res.json()
    if (data.code === 200) {
      searchResults.value = (data.data || []).map(book => ({
        ...book,
        coverImage: book.coverImage ? `/api/uploads/${book.coverImage}` : null
      }))
      if (searchResults.value.length === 0) {
        ElMessage.info('未找到相关图书')
      } else {
        ElMessage.success(`找到 ${searchResults.value.length} 本相关图书`)
      }
    } else {
      ElMessage.error(data.message || '搜索失败')
    }
  } catch (error) {
    console.error('搜索失败:', error)
    ElMessage.error('搜索失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

const resetFilters = () => {
  searchFilters.categoryId = ''
  searchFilters.sortBy = 'newest'
  searchKeyword.value = ''
  hasSearched.value = false
  currentPage.value = 1
  searchResults.value = []
}

const searchByTag = (tag) => {
  searchKeyword.value = tag
  performSearch()
}

const handlePageChange = (page) => {
  currentPage.value = page
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const goToBookDetail = (bookId) => {
  router.push(`/book/${bookId}`)
}

const previewBook = (book) => {
  ElMessage.info(`预览《${book.title}》`)
}

const addToBookshelf = async (book) => {
  try {
    const res = await fetch('/api/bookshelf/add', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${localStorage.getItem('token') || ''}`
      },
      body: JSON.stringify({ bookId: book.id })
    })
    const data = await res.json()
    if (data.code === 200) {
      ElMessage.success(`已将《${book.title}》加入书架`)
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch (error) {
    console.error('加入书架失败:', error)
    ElMessage.error('加入书架失败')
  }
}

onMounted(() => {
  loadCategories()
  loadRecommendedBooks()

  // 检查 URL 中是否有关键词参数
  if (route.query.keyword) {
    searchKeyword.value = route.query.keyword
    performSearch()
  }
})

// 监听 URL 参数变化
watch(() => route.query.keyword, (newKeyword) => {
  if (newKeyword) {
    searchKeyword.value = newKeyword
    performSearch()
  }
})
</script>

<style scoped>
.search-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.search-header {
  background: white;
  padding: 30px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  margin-bottom: 30px;
}

.search-box {
  margin-bottom: 20px;
}

.advanced-search {
  margin-bottom: 15px;
}

.search-toggle {
  text-align: center;
}

.results-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 15px 20px;
  background: #f9f9f9;
  border-radius: 8px;
}

.result-count {
  color: #8b4513;
  font-weight: bold;
  font-size: 18px;
}

.hot-searches {
  background: white;
  padding: 30px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  margin-bottom: 30px;
}

.hot-searches h3 {
  color: #8b4513;
  margin-top: 0;
  margin-bottom: 20px;
}

.hot-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hot-tag {
  cursor: pointer;
  transition: all 0.3s ease;
}

.hot-tag:hover {
  transform: scale(1.05);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.loading-state {
  background: white;
  padding: 60px 30px;
  border-radius: 12px;
  text-align: center;
}

.results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 25px;
  margin-bottom: 30px;
}

.book-card {
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  cursor: pointer;
}

.book-card:hover {
  transform: translateY(-8px);
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.15);
}

.book-cover {
  position: relative;
  height: 280px;
  overflow: hidden;
}

.book-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.book-card:hover .book-cover img {
  transform: scale(1.05);
}

.book-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.3s ease;
  color: white;
  gap: 10px;
}

.book-card:hover .book-overlay {
  opacity: 1;
}

.book-info {
  padding: 20px;
}

.book-title {
  font-size: 18px;
  font-weight: bold;
  margin: 0 0 10px 0;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.book-author {
  color: #666;
  font-size: 14px;
  margin: 0 0 15px 0;
}

.book-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.view-count {
  font-size: 12px;
  color: #999;
}

.book-description {
  color: #666;
  font-size: 13px;
  line-height: 1.5;
  margin-bottom: 15px;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.results-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
  margin-bottom: 30px;
}

.book-list-item {
  display: flex;
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  transition: all 0.3s ease;
  padding: 20px;
}

.book-list-item:hover {
  transform: translateX(5px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.15);
}

.book-cover-small {
  width: 100px;
  height: 130px;
  margin-right: 20px;
  flex-shrink: 0;
}

.book-cover-small img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 8px;
}

.book-details {
  flex: 1;
}

.book-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.book-header h3 {
  margin: 0;
  color: #333;
  font-size: 20px;
}

.author {
  color: #666;
  font-size: 15px;
  margin: 0 0 15px 0;
}

.description {
  color: #888;
  font-size: 14px;
  line-height: 1.6;
  margin: 0 0 20px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.book-stats {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.stats-item {
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: #666;
}

.book-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-left: 20px;
  justify-content: center;
}

.recommend-section {
  margin-top: 30px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 25px;
}

.section-header h2 {
  color: #8b4513;
  font-size: 26px;
  margin: 0;
}

.recommend-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 30px;
  padding: 20px;
  background: white;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.no-results {
  background: white;
  padding: 60px 30px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  text-align: center;
}

:deep(.el-input__wrapper) {
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

:deep(.el-button) {
  border-radius: 8px;
}

:deep(.el-select .el-input__wrapper) {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

:deep(.el-pagination) {
  display: flex;
  justify-content: center;
  align-items: center;
}

:deep(.el-rate__icon) {
  font-size: 14px;
}
</style>
