<template>
  <div class="home-page">
    <!-- 轮播图区域 -->
    <div class="banner-section">
      <el-carousel height="300px" indicator-position="outside">
        <el-carousel-item v-for="item in banners" :key="item.id">
          <div class="banner-item" :class="{ 'with-image': item.image }" @click="goToBannerBook(item.bookId)" :style="item.image ? { backgroundImage: `url(${item.image})` } : {}">
            <div class="banner-content">
              <h2>{{ item.title }}</h2>
              <p>{{ item.description }}</p>
              <el-button type="primary" round>立即阅读</el-button>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>
    </div>

    <!-- 推荐图书区域 -->
    <div class="section">
      <div class="section-header">
        <h2>📚 精品推荐</h2>
        <el-button link type="primary" @click="goToSearch">查看更多 ></el-button>
      </div>
      <div class="book-grid">
        <div
          v-for="book in recommendedBooks"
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
        <div v-if="recommendedBooks.length === 0" class="empty-tip">
          <el-empty description="暂无推荐图书" />
        </div>
      </div>
    </div>

    <!-- 分类导航 -->
    <div class="section">
      <div class="section-header">
        <h2>🏷️ 图书分类</h2>
      </div>
      <div class="category-grid">
        <div
          v-for="category in categories"
          :key="category.id"
          class="category-card"
          @click="goToCategory(category.id)"
        >
          <el-icon size="32"><Collection /></el-icon>
          <h3>{{ category.name }}</h3>
          <p>{{ category.description || '精彩图书等你发现' }}</p>
        </div>
      </div>
    </div>

    <!-- 新书上架 -->
    <div class="section">
      <div class="section-header">
        <h2>🆕 新书上架</h2>
        <el-button link type="primary" @click="goToSearch">查看更多 ></el-button>
      </div>
      <div class="book-list">
        <div
          v-for="book in newBooks"
          :key="book.id"
          class="book-list-item"
          @click="goToBookDetail(book.id)"
        >
          <div class="book-list-cover">
            <img :src="getCoverImageUrl(book.coverImage)" :alt="book.title">
          </div>
          <div class="book-list-info">
            <h3>{{ book.title }}</h3>
            <p class="author">{{ book.author }}</p>
            <p class="description">{{ book.description || '暂无简介' }}</p>
            <div class="book-stats">
              <el-tag size="small">{{ book.categoryName || '未分类' }}</el-tag>
              <span class="rating">
                <el-rate
                  v-model="book.rating"
                  disabled
                  size="small"
                />
              </span>
            </div>
          </div>
        </div>
        <div v-if="newBooks.length === 0" class="empty-tip">
          <el-empty description="暂无新书" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { bookApi } from '@/utils/api'

const router = useRouter()

// 轮播图数据
const banners = ref([])
const recommendedBooks = ref([])
const categories = ref([])
const newBooks = ref([])

// 获取封面图片 URL
const getCoverImageUrl = (fileName) => {
  if (!fileName) return '/placeholder-book.jpg'
  return `/api/uploads/${fileName}`
}

// 点击轮播图跳转到对应图书
const goToBannerBook = (bookId) => {
  if (bookId) {
    router.push(`/book/${bookId}`)
  } else {
    router.push('/search')
  }
}

// 加载首页数据
const loadHomeData = async () => {
  try {
    // 加载推荐图书
    const recommendedResponse = await bookApi.getRecommendedBooks({ size: 8 })
    if (recommendedResponse.code === 200 && recommendedResponse.data) {
      recommendedBooks.value = recommendedResponse.data.map(book => ({
        ...book,
        rating: book.rating || 0,
        viewCount: book.viewCount || 0
      }))

      // 使用推荐图书的前 3 本作为轮播图背景
      banners.value = recommendedResponse.data.slice(0, 3).map((book, index) => ({
        id: book.id,
        image: book.coverImage ? `/api/uploads/${book.coverImage}` : '',
        title: book.title,
        description: book.description || `${book.author} 力作`,
        bookId: book.id
      }))

      // 如果推荐图书不足 3 本，补充默认轮播图
      if (banners.value.length < 2) {
        const defaultBanners = [
          {
            id: 'default-1',
            image: '',
            title: '经典文学推荐',
            description: '品味经典，感受文字的魅力',
            bookId: null
          },
          {
            id: 'default-2',
            image: '',
            title: '畅销小说精选',
            description: '热门好书，不容错过',
            bookId: null
          }
        ]
        banners.value = [...banners.value, ...defaultBanners.slice(banners.value.length)]
      }
    }

    // 加载分类
    const categoryResponse = await bookApi.getCategories()
    if (categoryResponse.code === 200 && categoryResponse.data) {
      categories.value = categoryResponse.data
    }

    // 加载新书（按创建时间排序）
    const newBooksResponse = await bookApi.getBookList({ pageNum: 1, pageSize: 6 })
    if (newBooksResponse.code === 200 && newBooksResponse.data) {
      newBooks.value = newBooksResponse.data.records.map(book => ({
        ...book,
        rating: book.rating || 0,
        categoryName: categories.value.find(c => c.id === book.categoryId)?.name || '未分类'
      }))
    }
  } catch (error) {
    console.error('加载首页数据失败:', error)
    // 加载失败时使用默认轮播图
    banners.value = [
      {
        id: 'default-1',
        image: '',
        title: '经典文学推荐',
        description: '品味经典，感受文字的魅力',
        bookId: null
      },
      {
        id: 'default-2',
        image: '',
        title: '畅销小说精选',
        description: '热门好书，不容错过',
        bookId: null
      }
    ]
  }
}

const goToBookDetail = (bookId) => {
  router.push(`/book/${bookId}`)
}

const goToCategory = (categoryId) => {
  router.push(`/category/${categoryId}`)
}

const goToSearch = () => {
  router.push('/search')
}

onMounted(() => {
  loadHomeData()
})
</script>

<style scoped>
.home-page {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.banner-section {
  margin-bottom: 30px;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
}

.banner-item {
  height: 300px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  background-size: cover;
  background-position: center;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: transform 0.3s ease;
}

.banner-item:hover {
  transform: scale(1.02);
}

/* 有图片时的遮罩效果 - 使用更淡的遮罩让封面更清晰 */
.banner-item.with-image::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(
    to bottom,
    rgba(0, 0, 0, 0.2) 0%,
    rgba(0, 0, 0, 0.1) 50%,
    rgba(0, 0, 0, 0.4) 100%
  );
}

/* 没有图片时的渐变背景 */
.banner-item:not(.with-image) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.banner-content {
  text-align: center;
  color: white;
  background: rgba(0, 0, 0, 0.5);
  padding: 25px 35px;
  border-radius: 12px;
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.15);
  z-index: 1;
}

.banner-content h2 {
  font-size: 24px;
  margin-bottom: 8px;
  font-weight: 600;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.banner-content p {
  font-size: 14px;
  margin-bottom: 15px;
  opacity: 0.9;
}

.banner-content h2 {
  font-size: 28px;
  margin-bottom: 10px;
}

.section {
  margin-bottom: 40px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.section-header h2 {
  color: #8b4513;
  font-size: 24px;
  margin: 0;
}

.book-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 20px;
}

.empty-tip {
  grid-column: 1 / -1;
  padding: 40px;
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

.category-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(250px, 1fr));
  gap: 20px;
}

.category-card {
  background: #f9f9f9;
  border: 1px solid #eee;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
  cursor: pointer;
  transition: all 0.3s ease;
}

.category-card:hover {
  background: #fff;
  border-color: #ffd700;
  transform: translateY(-3px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.category-card h3 {
  color: #8b4513;
  margin: 15px 0 10px 0;
  font-size: 18px;
}

.category-card p {
  color: #666;
  font-size: 14px;
  margin: 0;
}

.book-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.book-list-item {
  display: flex;
  background: white;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  transition: box-shadow 0.3s ease;
}

.book-list-item:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
}

.book-list-cover {
  width: 120px;
  height: 160px;
  flex-shrink: 0;
  background: #f5f5f5;
}

.book-list-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.book-list-info {
  flex: 1;
  padding: 15px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.book-list-info h3 {
  margin: 0 0 8px 0;
  color: #333;
  font-size: 18px;
}

.author {
  color: #666;
  font-size: 14px;
  margin: 0 0 10px 0;
}

.description {
  color: #888;
  font-size: 14px;
  line-height: 1.5;
  margin: 0 0 15px 0;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.book-stats {
  display: flex;
  align-items: center;
  gap: 15px;
}

.rating {
  display: flex;
  align-items: center;
}
</style>
