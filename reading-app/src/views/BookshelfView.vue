<template>
  <div class="bookshelf-page">
    <div class="page-header">
      <h1>📚 我的书架</h1>
      <p>管理您的阅读收藏和阅读历史</p>
    </div>

    <div class="toolbar">
      <div class="filter-section">
        <el-select
          v-model="currentCategory"
          placeholder="全部分类"
          style="width: 150px"
          @change="filterByCategory"
        >
          <el-option label="全部分类" value=""></el-option>
          <el-option
            v-for="category in categories"
            :key="category.id"
            :label="category.name"
            :value="category.id"
          />
        </el-select>

        <el-select
          v-model="sortBy"
          placeholder="排序方式"
          style="width: 150px; margin-left: 15px"
          @change="sortBooks"
        >
          <el-option label="最近添加" value="addTime"></el-option>
          <el-option label="最近阅读" value="readTime"></el-option>
          <el-option label="书名排序" value="title"></el-option>
          <el-option label="作者排序" value="author"></el-option>
        </el-select>
      </div>

      <div class="action-buttons">
        <el-button type="primary" @click="showAddDialog = true">
          <el-icon><Plus /></el-icon>添加图书
        </el-button>
        <el-button @click="refreshBookshelf">
          <el-icon><Refresh /></el-icon>刷新
        </el-button>
      </div>
    </div>

    <div class="stats-section">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-number">{{ bookshelfStats.total }}</div>
            <div class="stat-label">总藏书</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-number">{{ bookshelfStats.reading }}</div>
            <div class="stat-label">正在阅读</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-number">{{ bookshelfStats.finished }}</div>
            <div class="stat-label">已读完</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-number">{{ bookshelfStats.favorites }}</div>
            <div class="stat-label">收藏夹</div>
          </div>
        </el-col>
      </el-row>
    </div>

    <div class="bookshelf-content" v-loading="loading">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="所有图书" name="all">
          <div class="book-grid">
            <div
              v-for="book in filteredBooks"
              :key="book.id"
              class="book-card"
              @click="openBook(book)"
            >
              <div class="book-cover-wrapper">
                <img
                  :src="book.coverImage || '/placeholder-book.jpg'"
                  :alt="book.title"
                  class="book-cover"
                >
                <div class="book-actions">
                  <el-button
                    circle
                    size="small"
                    :icon="book.isFavorite ? 'StarFilled' : 'Star'"
                    @click.stop="toggleFavorite(book)"
                  />
                  <el-button
                    circle
                    size="small"
                    icon="Delete"
                    @click.stop="removeFromBookshelf(book)"
                  />
                </div>
                <div class="reading-progress" v-if="book.progress > 0">
                  <div class="progress-bar">
                    <div class="progress-fill" :style="{ width: book.progress + '%' }"></div>
                  </div>
                  <span class="progress-text">{{ book.progress }}%</span>
                </div>
              </div>
              <div class="book-info">
                <h3 class="book-title">{{ book.title }}</h3>
                <p class="book-author">{{ book.author }}</p>
                <div class="book-meta">
                  <el-tag size="small">{{ book.categoryName || getCategoryName(book.categoryId) }}</el-tag>
                  <span class="last-read" v-if="book.lastReadTime">
                    最后阅读：{{ formatDate(book.lastReadTime) }}
                  </span>
                </div>
              </div>
            </div>
            <el-empty v-if="filteredBooks.length === 0" description="书架空空如也，快去添加图书吧~" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="正在阅读" name="reading">
          <div class="book-list">
            <div
              v-for="book in readingBooks"
              :key="book.id"
              class="book-list-item"
              @click="openBook(book)"
            >
              <div class="book-cover-small">
                <img :src="book.coverImage || '/placeholder-book.jpg'" :alt="book.title">
              </div>
              <div class="book-details">
                <h3>{{ book.title }}</h3>
                <p class="author">{{ book.author }}</p>
                <div class="reading-info">
                  <el-progress
                    :percentage="book.progress"
                    :stroke-width="8"
                    status="success"
                  />
                  <div class="progress-stats">
                    <span>已读 {{ book.progress }}%</span>
                    <span>上次阅读：{{ formatDate(book.lastReadTime) }}</span>
                  </div>
                </div>
              </div>
              <div class="book-actions-vertical">
                <el-button type="primary" size="small" @click.stop="continueReading(book)">
                  继续阅读
                </el-button>
              </div>
            </div>
            <el-empty v-if="readingBooks.length === 0" description="暂无正在阅读的图书" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="阅读历史" name="history">
          <div class="history-timeline">
            <div
              v-for="record in readingHistory"
              :key="record.id"
              class="history-item"
            >
              <div class="timeline-dot"></div>
              <div class="history-content">
                <div class="history-header">
                  <span class="book-title">{{ record.bookTitle }}</span>
                  <span class="read-time">{{ formatDate(record.readTime) }}</span>
                </div>
                <div class="history-details">
                  <p>阅读了 {{ record.pagesRead }} 页，累计阅读 {{ record.readDuration }} 分钟</p>
                  <div class="chapter-info" v-if="record.currentChapter">
                    当前章节：{{ record.currentChapter }}
                  </div>
                </div>
              </div>
            </div>
            <el-empty v-if="readingHistory.length === 0" description="暂无阅读历史" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog
      v-model="showAddDialog"
      title="添加图书到书架"
      width="600px"
    >
      <el-form :model="addForm" label-width="80px">
        <el-form-item label="选择图书">
          <el-select
            v-model="addForm.bookId"
            filterable
            remote
            reserve-keyword
            placeholder="请输入图书名称搜索"
            :remote-method="searchBooks"
            :loading="searchLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in searchResults"
              :key="item.id"
              :label="item.title + ' - ' + item.author"
              :value="item.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="分类">
          <el-select v-model="addForm.categoryId" placeholder="选择分类">
            <el-option
              v-for="category in categories"
              :key="category.id"
              :label="category.name"
              :value="category.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="备注">
          <el-input
            v-model="addForm.notes"
            type="textarea"
            placeholder="添加备注信息"
            :rows="3"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showAddDialog = false">取消</el-button>
          <el-button type="primary" @click="addToBookshelf">添加</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'
import { bookshelfApi, bookApi, readingApi } from '@/utils/api'

const userStore = useUserStore()
const router = useRouter()

const activeTab = ref('all')
const currentCategory = ref('')
const sortBy = ref('addTime')
const showAddDialog = ref(false)
const searchLoading = ref(false)
const loading = ref(false)

const addForm = reactive({
  bookId: '',
  categoryId: '',
  notes: ''
})

const bookshelfData = ref([])

const categories = ref([])

const readingHistory = ref([])
const searchResults = ref([])

const loadBookshelf = async () => {
  try {
    loading.value = true
    const response = await bookshelfApi.getBookshelf()
    if (response.code === 200 && response.data) {
      // 先加载阅读历史，获取每本书的进度
      await loadReadingHistory()

      bookshelfData.value = response.data.map(item => {
        const book = item.book || {}
        // 从阅读历史中查找这本书的最新进度
        const readingRecord = readingHistory.value.find(r => r.bookId === (book.id || item.bookId))
        return {
          id: book.id || item.bookId,
          title: book.title || '未知图书',
          author: book.author || '未知作者',
          coverImage: book.coverImage ? `/api/uploads/${book.coverImage}` : '',
          categoryId: book.categoryId || 0,
          categoryName: book.categoryName || '',
          isFavorite: false,
          progress: readingRecord ? readingRecord.progress : (book.progress || 0),
          lastReadTime: readingRecord ? readingRecord.readTime : (book.lastReadTime || null),
          addTime: item.createdTime
        }
      })
    }
  } catch (error) {
    console.error('加载书架失败:', error)
    ElMessage.error('加载书架失败')
  } finally {
    loading.value = false
  }
}

const loadReadingHistory = async () => {
  try {
    const response = await readingApi.getReadingRecords({ pageNum: 1, pageSize: 50 })
    if (response.code === 200 && response.data?.records) {
      readingHistory.value = response.data.records.map(record => ({
        id: record.id,
        bookId: record.bookId,
        bookTitle: record.book?.title || '未知图书',
        author: record.book?.author || '',
        coverImage: record.book?.coverImage ? `/api/uploads/${record.book.coverImage}` : '',
        readTime: record.lastReadTime || record.createdTime,
        pagesRead: record.currentPage || 0,
        readDuration: record.totalReadTime || 0,
        progress: record.progress ? Number(record.progress) : 0
      }))
    }
  } catch (error) {
    console.error('加载阅读历史失败:', error)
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

const refreshBookshelf = async () => {
  await loadBookshelf()
  ElMessage.success('刷新成功')
}

const bookshelfStats = computed(() => {
  // 统计正在阅读的书籍数量（与 readingBooks 逻辑一致）
  const readingBooksCount = readingHistory.value.filter(record => {
    const hasProgress = record.progress > 0 && record.progress < 100
    const hasReadPages = record.pagesRead > 0
    return hasProgress || hasReadPages
  }).length

  return {
    total: bookshelfData.value.length,
    reading: readingBooksCount,
    finished: bookshelfData.value.filter(book => book.progress === 100).length,
    favorites: bookshelfData.value.filter(book => book.isFavorite).length
  }
})

const filteredBooks = computed(() => {
  let books = [...bookshelfData.value]
  if (currentCategory.value) {
    books = books.filter(book => book.categoryId === currentCategory.value)
  }
  switch (sortBy.value) {
    case 'addTime':
      books.sort((a, b) => new Date(b.addTime) - new Date(a.addTime))
      break
    case 'readTime':
      books.sort((a, b) => new Date(b.lastReadTime) - new Date(a.lastReadTime))
      break
    case 'title':
      books.sort((a, b) => a.title.localeCompare(b.title))
      break
    case 'author':
      books.sort((a, b) => a.author.localeCompare(b.author))
      break
  }
  return books
})

const readingBooks = computed(() => {
  // 从阅读历史中获取正在阅读的书籍（有阅读进度且未完成）
  // 注意：progress 为 0 但 currentPage > 0 也算正在阅读
  const readingBooksMap = new Map()

  // 首先从阅读历史中获取所有正在阅读的书记录
  readingHistory.value.forEach(record => {
    // 条件：有阅读进度 (progress > 0 且 < 100) 或者有阅读页数 (pagesRead > 0)
    const hasProgress = record.progress > 0 && record.progress < 100
    const hasReadPages = record.pagesRead > 0

    if (hasProgress || hasReadPages) {
      if (!readingBooksMap.has(record.bookId)) {
        readingBooksMap.set(record.bookId, {
          id: record.bookId,
          title: record.bookTitle,
          author: record.author || '',
          coverImage: record.coverImage || '',
          progress: record.progress,
          lastReadTime: record.readTime
        })
      }
    }
  })

  // 如果书架上的书也在阅读历史中，用书架数据覆盖（包含更多信息）
  bookshelfData.value.forEach(book => {
    const hasProgress = book.progress > 0 && book.progress < 100
    if (hasProgress) {
      const existing = readingBooksMap.get(book.id)
      if (existing) {
        // 合并数据，优先使用书架数据
        readingBooksMap.set(book.id, {
          ...existing,
          ...book
        })
      } else {
        readingBooksMap.set(book.id, book)
      }
    }
  })

  // 按最后阅读时间排序
  return Array.from(readingBooksMap.values())
    .sort((a, b) => new Date(b.lastReadTime) - new Date(a.lastReadTime))
})

const getCategoryName = (categoryId) => {
  const category = categories.value.find(c => c.id === categoryId)
  return category ? category.name : '未知分类'
}

const formatDate = (dateString) => {
  if (!dateString) return ''
  const date = new Date(dateString)
  return date.toLocaleDateString('zh-CN') + ' ' + date.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const filterByCategory = () => {}
const sortBooks = () => {}
const handleTabChange = (tabName) => { activeTab.value = tabName }
const openBook = (book) => { router.push(`/book/${book.id}`) }
const continueReading = (book) => { router.push(`/reader/${book.id}`) }

const toggleFavorite = async (book) => {
  try {
    book.isFavorite = !book.isFavorite
    ElMessage.success(book.isFavorite ? '已添加到收藏' : '已取消收藏')
  } catch (error) {
    ElMessage.error('操作失败')
    book.isFavorite = !book.isFavorite
  }
}

const removeFromBookshelf = async (book) => {
  try {
    await ElMessageBox.confirm(
      `确定要将《${book.title}》从书架中移除吗？`,
      '确认移除',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    await bookshelfApi.removeFromBookshelf(book.id)
    await loadBookshelf()
    ElMessage.success('已从书架移除')
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('移除失败')
    }
  }
}

const searchBooks = async (query) => {
  if (!query) {
    searchResults.value = []
    return
  }
  searchLoading.value = true
  try {
    const response = await bookApi.searchBooks({ keyword: query })
    if (response.code === 200 && response.data) {
      searchResults.value = response.data
    }
  } catch (error) {
    console.error('搜索失败:', error)
  } finally {
    searchLoading.value = false
  }
}

const addToBookshelf = async () => {
  if (!addForm.bookId) {
    ElMessage.warning('请选择要添加的图书')
    return
  }
  try {
    await bookshelfApi.addToBookshelf(addForm.bookId)
    ElMessage.success('添加成功')
    showAddDialog.value = false
    addForm.bookId = ''
    addForm.categoryId = ''
    addForm.notes = ''
    await loadBookshelf()
  } catch (error) {
    ElMessage.error('添加失败')
  }
}

onMounted(() => {
  loadCategories()
  loadBookshelf()
})
</script>

<style scoped>
.bookshelf-page { padding: 20px; }
.page-header { margin-bottom: 30px; }
.page-header h1 { color: #8b4513; margin: 0 0 10px 0; font-size: 28px; }
.page-header p { color: #666; margin: 0; font-size: 16px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; padding: 20px; background: #f9f9f9; border-radius: 8px; }
.action-buttons { display: flex; gap: 10px; }
.stats-section { margin-bottom: 30px; }
.stat-card { text-align: center; padding: 20px; background: white; border-radius: 8px; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); }
.stat-number { font-size: 32px; font-weight: bold; color: #8b4513; margin-bottom: 5px; }
.stat-label { color: #666; font-size: 14px; }
.book-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 20px; }
.book-card { background: white; border-radius: 8px; overflow: hidden; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); transition: transform 0.3s ease, box-shadow 0.3s ease; cursor: pointer; }
.book-card:hover { transform: translateY(-5px); box-shadow: 0 6px 16px rgba(0, 0, 0, 0.15); }
.book-cover-wrapper { position: relative; height: 250px; overflow: hidden; }
.book-cover { width: 100%; height: 100%; object-fit: cover; }
.book-actions { position: absolute; top: 10px; right: 10px; display: flex; gap: 5px; opacity: 0; transition: opacity 0.3s ease; }
.book-card:hover .book-actions { opacity: 1; }
.reading-progress { position: absolute; bottom: 0; left: 0; right: 0; background: rgba(0, 0, 0, 0.7); padding: 8px; display: flex; align-items: center; gap: 10px; }
.progress-bar { flex: 1; height: 6px; background: #ddd; border-radius: 3px; overflow: hidden; }
.progress-fill { height: 100%; background: #4caf50; transition: width 0.3s ease; }
.progress-text { color: white; font-size: 12px; white-space: nowrap; }
.book-info { padding: 15px; }
.book-title { font-size: 16px; font-weight: bold; margin: 0 0 8px 0; color: #333; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.book-author { color: #666; font-size: 14px; margin: 0 0 10px 0; }
.book-meta { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 5px; }
.last-read { font-size: 12px; color: #999; }
.book-list { display: flex; flex-direction: column; gap: 15px; }
.book-list-item { display: flex; background: white; border-radius: 8px; overflow: hidden; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); cursor: pointer; transition: box-shadow 0.3s ease; padding: 15px; }
.book-list-item:hover { box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15); }
.book-cover-small { width: 80px; height: 100px; margin-right: 15px; flex-shrink: 0; }
.book-cover-small img { width: 100%; height: 100%; object-fit: cover; border-radius: 4px; }
.book-details { flex: 1; }
.book-details h3 { margin: 0 0 8px 0; color: #333; font-size: 18px; }
.author { color: #666; font-size: 14px; margin: 0 0 15px 0; }
.reading-info { margin-top: 15px; }
.progress-stats { display: flex; justify-content: space-between; margin-top: 10px; font-size: 12px; color: #666; }
.book-actions-vertical { display: flex; align-items: center; margin-left: 15px; }
.history-timeline { position: relative; padding-left: 30px; }
.history-timeline::before { content: ''; position: absolute; left: 15px; top: 0; bottom: 0; width: 2px; background: #e6e6e6; }
.history-item { position: relative; margin-bottom: 30px; display: flex; }
.timeline-dot { position: absolute; left: -36px; top: 8px; width: 12px; height: 12px; border-radius: 50%; background: #8b4513; border: 3px solid white; box-shadow: 0 0 0 2px #e6e6e6; }
.history-content { background: white; padding: 20px; border-radius: 8px; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1); flex: 1; }
.history-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.history-header .book-title { font-weight: bold; color: #333; font-size: 16px; }
.read-time { color: #999; font-size: 14px; }
.history-details p { color: #666; margin: 5px 0; font-size: 14px; }
.chapter-info { color: #8b4513; font-size: 13px; margin-top: 5px; }
:deep(.el-tabs__content) { padding: 20px 0; }
:deep(.el-progress-bar__outer) { background-color: #e6e6e6; }
:deep(.el-progress-bar__inner) { background-color: #8b4513; }
</style>
