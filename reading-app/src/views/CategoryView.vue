<template>
  <div class="category-page">
    <div class="page-header">
      <h1>{{ categoryName }}</h1>
      <p>{{ categoryDescription || '探索精彩图书' }}</p>
    </div>

    <div class="book-grid" v-loading="loading">
      <div
        v-for="book in books"
        :key="book.id"
        class="book-card"
        @click="goToBookDetail(book.id)"
      >
        <div class="book-cover">
          <img :src="getCoverImageUrl(book.coverImage)" :alt="book.title">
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
      <el-empty v-if="!loading && books.length === 0" description="该分类下暂无图书" />
    </div>

    <div class="pagination" v-if="total > pageSize">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @change="handlePageChange"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { bookApi } from '@/utils/api'

const router = useRouter()
const route = useRoute()

const books = ref([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const categories = ref([])

// 根据路由参数获取分类 ID
const categoryId = computed(() => route.params.id)

const categoryName = computed(() => {
  const category = categories.value.find(c => c.id === parseInt(categoryId.value))
  return category ? category.name : '图书分类'
})

const categoryDescription = computed(() => {
  const category = categories.value.find(c => c.id === parseInt(categoryId.value))
  return category?.description || ''
})

const getCoverImageUrl = (fileName) => {
  if (!fileName) return '/placeholder-book.jpg'
  return `/api/uploads/${fileName}`
}

const loadBooks = async () => {
  loading.value = true
  try {
    const response = await bookApi.getBookList({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      categoryId: categoryId.value
    })
    if (response.code === 200 && response.data) {
      books.value = response.data.records.map(book => ({
        ...book,
        rating: book.rating || 0,
        viewCount: book.viewCount || 0
      }))
      total.value = response.data.total || 0
    }
  } catch (error) {
    console.error('加载图书失败:', error)
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    const response = await bookApi.getCategories()
    if (response.code === 200 && response.data) {
      categories.value = response.data
    }
  } catch (error) {
    console.error('加载分类失败:', error)
  }
}

const handlePageChange = (page) => {
  currentPage.value = page
  loadBooks()
  window.scrollTo(0, 0)
}

const goToBookDetail = (bookId) => {
  router.push(`/book/${bookId}`)
}

onMounted(() => {
  loadCategories()
  loadBooks()
})
</script>

<style scoped>
.category-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  margin-bottom: 30px;
  text-align: center;
}

.page-header h1 {
  color: #8b4513;
  font-size: 32px;
  margin: 0 0 10px 0;
}

.page-header p {
  color: #666;
  font-size: 16px;
  margin: 0;
}

.book-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
  padding: 20px 0;
}

.book-card {
  background: white;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
}

.book-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.15);
}

.book-cover {
  position: relative;
  height: 250px;
  overflow: hidden;
  background: #f5f5f5;
}

.book-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.book-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.book-card:hover .book-overlay {
  opacity: 1;
}

.book-info {
  padding: 15px;
}

.book-title {
  font-size: 16px;
  font-weight: bold;
  margin: 0 0 8px 0;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.book-author {
  color: #666;
  font-size: 14px;
  margin: 0 0 10px 0;
}

.book-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.view-count {
  font-size: 12px;
  color: #999;
}

.pagination {
  display: flex;
  justify-content: center;
  padding: 30px 0;
}
</style>
