<template>
  <div class="reader-container" :class="{ 'night-mode': isNightMode }">
    <!-- 顶部工具栏 -->
    <div class="reader-header">
      <div class="header-left">
        <el-button circle @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <div class="book-info">
          <h2 class="book-title">{{ currentBook?.title }}</h2>
          <p class="book-author">{{ currentBook?.author }}</p>
        </div>
      </div>
      
      <div class="header-right">
        <el-dropdown @command="handleMenuCommand">
          <el-button circle>
            <el-icon><More /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="bookmark">
                <el-icon><Star /></el-icon>书签管理
              </el-dropdown-item>
              <el-dropdown-item command="catalog">
                <el-icon><Menu /></el-icon>目录
              </el-dropdown-item>
              <el-dropdown-item command="settings">
                <el-icon><Setting /></el-icon>阅读设置
              </el-dropdown-item>
              <el-dropdown-item divided command="exit">
                <el-icon><Close /></el-icon>退出阅读
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>

    <!-- 阅读内容区域 -->
    <div class="reader-content">
      <!-- PDF 文件预览 -->
      <div v-if="currentBook?.fileType === 'pdf'" class="pdf-reader">
        <iframe
          :src="pdfUrl"
          width="100%"
          height="100%"
          frameborder="0"
        ></iframe>
      </div>

      <!-- 文本内容阅读（txt、epub 等其他格式） -->
      <div class="content-wrapper" v-else :style="contentStyle">
        <div class="chapter-title" v-if="currentChapter?.title">
          {{ currentChapter.title }}
        </div>
        <div
          class="chapter-content"
          ref="contentRef"
          @scroll="handleScroll"
        >
          <p
            v-for="(paragraph, index) in (currentChapter?.content || [])"
            :key="index"
            class="paragraph"
          >
            {{ paragraph }}
          </p>
        </div>
      </div>
    </div>

    <!-- 底部进度条和控制栏 -->
    <div class="reader-footer">
      <div class="progress-section">
        <span class="chapter-info">
          第 {{ currentChapterIndex + 1 }}/{{ chapters.length }} 章
        </span>
        <el-slider
          v-model="overallProgress"
          :min="0"
          :max="100"
          @change="handleProgressChange"
          class="progress-slider"
        />
        <span class="progress-percent">{{ overallProgress }}%</span>
      </div>

      <div class="navigation-buttons">
        <el-button
          type="primary"
          plain
          @click="prevChapter"
          :disabled="currentChapterIndex <= 0"
        >
          上一章
        </el-button>
        <el-button-group>
          <el-button @click="decreaseFontSize">A-</el-button>
          <el-button @click="increaseFontSize">A+</el-button>
        </el-button-group>
        <el-button
          type="primary"
          plain
          @click="nextChapter"
          :disabled="currentChapterIndex >= chapters.length - 1"
        >
          下一章
        </el-button>
      </div>
    </div>

    <!-- 右侧浮动工具栏 -->
    <div class="floating-toolbar">
      <div class="toolbar-buttons">
        <el-tooltip content="夜间模式" placement="left">
          <el-button 
            circle 
            :type="isNightMode ? 'primary' : 'default'"
            @click="toggleNightMode"
          >
            <el-icon><Moon /></el-icon>
          </el-button>
        </el-tooltip>
        
        <el-tooltip content="书签" placement="left">
          <el-button circle @click="toggleBookmark">
            <el-icon><Star /></el-icon>
          </el-button>
        </el-tooltip>
        
        <el-tooltip content="目录" placement="left">
          <el-button circle @click="showCatalog = true">
            <el-icon><Menu /></el-icon>
          </el-button>
        </el-tooltip>
        
        <el-tooltip content="设置" placement="left">
          <el-button circle @click="showSettings = true">
            <el-icon><Setting /></el-icon>
          </el-button>
        </el-tooltip>
      </div>
    </div>

    <!-- 目录对话框 -->
    <el-dialog
      v-model="showCatalog"
      title="图书目录"
      width="400px"
      class="catalog-dialog"
    >
      <div class="catalog-list">
        <div
          v-for="(chapter, index) in chapters"
          :key="index"
          class="catalog-item"
          :class="{ active: index === currentChapterIndex }"
          @click="jumpToChapter(index)"
        >
          <span class="chapter-title">{{ chapter.title }}</span>
        </div>
      </div>
    </el-dialog>

    <!-- 设置对话框 -->
    <el-dialog
      v-model="showSettings"
      title="阅读设置"
      width="500px"
      class="settings-dialog"
    >
      <div class="settings-content">
        <div class="setting-group">
          <h3>字体大小</h3>
          <div class="font-controls">
            <el-button @click="decreaseFontSize">减小</el-button>
            <span class="font-size-display">{{ fontSize }}px</span>
            <el-button @click="increaseFontSize">增大</el-button>
          </div>
        </div>
        
        <div class="setting-group">
          <h3>行间距</h3>
          <el-slider
            v-model="lineHeight"
            :min="1.2"
            :max="2.5"
            :step="0.1"
            @change="applySettings"
          />
        </div>
        
        <div class="setting-group">
          <h3>页面宽度</h3>
          <el-slider
            v-model="pageWidth"
            :min="60"
            :max="100"
            @change="applySettings"
          />
        </div>
        
        <div class="setting-group">
          <h3>主题颜色</h3>
          <div class="theme-options">
            <div 
              v-for="theme in themes" 
              :key="theme.name"
              class="theme-option"
              :class="{ active: currentTheme === theme.name }"
              @click="changeTheme(theme.name)"
              :style="{ backgroundColor: theme.bgColor }"
            >
              {{ theme.label }}
            </div>
          </div>
        </div>
        
        <div class="setting-group">
          <h3>翻页方式</h3>
          <el-radio-group v-model="flipMode" @change="applySettings">
            <el-radio label="click">点击翻页</el-radio>
            <el-radio label="scroll">滚动阅读</el-radio>
          </el-radio-group>
        </div>
      </div>
      
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="resetSettings">恢复默认</el-button>
          <el-button type="primary" @click="saveSettings">保存设置</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 书签管理对话框 -->
    <el-dialog
      v-model="showBookmarks"
      title="书签管理"
      width="500px"
    >
      <div class="bookmarks-list">
        <div 
          v-for="bookmark in bookmarks" 
          :key="bookmark.id"
          class="bookmark-item"
        >
          <div class="bookmark-info">
            <div class="bookmark-chapter">{{ bookmark.chapterTitle }}</div>
            <div class="bookmark-position">第 {{ bookmark.chapterIndex + 1 }} 章</div>
            <div class="bookmark-time">{{ formatTime(bookmark.createTime) }}</div>
          </div>
          <div class="bookmark-actions">
            <el-button 
              size="small" 
              type="primary"
              @click="jumpToBookmark(bookmark)"
            >
              跳转
            </el-button>
            <el-button 
              size="small" 
              type="danger"
              @click="removeBookmark(bookmark.id)"
            >
              删除
            </el-button>
          </div>
        </div>
        <div v-if="bookmarks.length === 0" class="empty-bookmarks">
          <el-empty description="暂无书签" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { bookApi, readingApi, bookmarkApi, bookContentApi } from '@/utils/api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 响应式数据
const currentBook = ref(null)
const chapters = ref([])
const currentChapterIndex = ref(0)
const progress = ref(0)
const isNightMode = ref(false)
const showCatalog = ref(false)
const showSettings = ref(false)
const showBookmarks = ref(false)
const contentRef = ref(null)

// 阅读设置
const fontSize = ref(16)
const lineHeight = ref(1.8)
const pageWidth = ref(80)
const currentTheme = ref('default')
const flipMode = ref('scroll')

// 书签数据
const bookmarks = ref([])

// 主题配置
const themes = ref([
  { name: 'default', label: '默认', bgColor: '#ffffff', textColor: '#333333' },
  { name: 'paper', label: '纸质', bgColor: '#f7f3e9', textColor: '#444444' },
  { name: 'green', label: '护眼绿', bgColor: '#e9f7ef', textColor: '#333333' },
  { name: 'dark', label: '深色', bgColor: '#2d2d2d', textColor: '#e0e0e0' }
])

// 当前章节
const currentChapter = computed(() => {
  return chapters.value[currentChapterIndex.value]
})

// PDF 文件 URL
const pdfUrl = computed(() => {
  if (currentBook.value?.filePath) {
    return `/api/book/preview/${currentBook.value.id}`
  }
  return ''
})

// 内容样式
const contentStyle = computed(() => {
  const theme = themes.value.find(t => t.name === currentTheme.value) || themes.value[0]
  return {
    fontSize: fontSize.value + 'px',
    lineHeight: lineHeight.value,
    maxWidth: pageWidth.value + '%',
    backgroundColor: isNightMode.value ? '#1a1a1a' : theme.bgColor,
    color: isNightMode.value ? '#e0e0e0' : theme.textColor
  }
})

// 整体阅读进度（基于章节）
const overallProgress = computed(() => {
  if (chapters.value.length === 0) return 0
  return Math.round(((currentChapterIndex.value + 1) / chapters.value.length) * 100)
})

// 加载图书数据
const loadBookData = async () => {
  try {
    const bookId = route.params.id
    const response = await bookApi.getBookDetail(bookId)
    if (response.code === 200 && response.data) {
      const book = response.data
      currentBook.value = {
        id: book.id,
        title: book.title,
        author: book.author,
        coverImage: book.coverImage,
        description: book.description,
        fileType: book.fileType,
        filePath: book.filePath
      }

      // PDF 文件使用 iframe 预览，其他格式（包括 txt）加载章节列表
      if (book.fileType !== 'pdf') {
        // 加载章节列表
        await loadChapters(bookId)
        // 加载书签
        await loadBookmarks(bookId)
      }
    }
  } catch (error) {
    console.error('加载图书数据失败:', error)
    ElMessage.error('加载图书数据失败')
  }
}

// 加载章节列表
const loadChapters = async (bookId) => {
  try {
    const response = await bookContentApi.getChapters(bookId)
    if (response.code === 200 && response.data) {
      // 将后端返回的章节数据转换为前端所需格式
      chapters.value = response.data.map(chapter => ({
        id: chapter.id,
        title: chapter.chapterTitle,
        index: chapter.chapterIndex,
        content: [] // 初始为空，后续加载具体内容
      }))

      // 加载上次阅读进度
      await loadLastReadingProgress(bookId)

      // 加载当前章节内容
      await loadCurrentChapterContent(bookId)
    }
  } catch (error) {
    console.error('加载章节失败:', error)
    ElMessage.error('加载章节失败')
  }
}

// 加载当前章节内容
const loadCurrentChapterContent = async (bookId) => {
  try {
    // 使用当前章节实际的 chapterIndex（后端从 1 开始，不是数组索引）
    const currentChapter = chapters.value[currentChapterIndex.value]
    if (!currentChapter) return

    const response = await bookContentApi.getChapter(bookId, currentChapter.index)
    if (response.code === 200 && response.data) {
      const chapter = response.data
      // 更新当前章节的内容
      if (chapters.value[currentChapterIndex.value]) {
        chapters.value[currentChapterIndex.value].content = chapter.content ? chapter.content.split('\n') : []
      }
    }
  } catch (error) {
    console.error('加载章节内容失败:', error)
  }
}

// 加载上次阅读进度
const loadLastReadingProgress = async (bookId) => {
  try {
    const response = await readingApi.getLastReadingRecord(bookId)
    if (response.code === 200 && response.data) {
      const record = response.data
      if (record.chapterIndex !== undefined) {
        // 后端返回的 chapterIndex 是从 1 开始的，需要转换为数组索引（从 0 开始）
        // 先找到对应章节在数组中的位置
        const chapter = chapters.value.find(ch => ch.index === record.chapterIndex)
        if (chapter) {
          currentChapterIndex.value = chapters.value.indexOf(chapter)
          ElMessage.info(`已恢复到上次阅读位置：${record.chapterTitle || `第 ${record.chapterIndex + 1} 章`}`)
        }
      }
    }
  } catch (error) {
    console.log('未找到上次阅读记录')
  }
}

// 保存阅读进度
const saveReadingProgress = async () => {
  if (!userStore.userInfo?.id || !currentBook.value) {
    return
  }
  try {
    const currentChapter = chapters.value[currentChapterIndex.value]
    // 计算整体阅读进度（基于章节）
    const overallProgress = chapters.value.length > 0
      ? Math.round(((currentChapterIndex.value + 1) / chapters.value.length) * 100)
      : 0

    await readingApi.saveProgress({
      userId: userStore.userInfo.id,
      bookId: currentBook.value.id,
      currentPage: currentChapter?.index || (currentChapterIndex.value + 1),
      progress: overallProgress,
      lastReadTime: new Date().toISOString()
    })
    console.log('阅读进度保存成功')
  } catch (error) {
    console.error('保存阅读进度失败:', error)
  }
}

// 累加阅读时间（30 秒）
const addReadingTime = async () => {
  if (!userStore.userInfo?.id || !currentBook.value) {
    return
  }
  try {
    await readingApi.addReadingTime(userStore.userInfo.id, currentBook.value.id, 30)
  } catch (error) {
    console.error('累加阅读时间失败:', error)
  }
}

// 定期保存阅读进度和累加阅读时间
let saveProgressTimer = null
const startAutoSaveProgress = () => {
  saveProgressTimer = setInterval(() => {
    saveReadingProgress()
    addReadingTime()  // 每 30 秒累加 30 秒阅读时长
  }, 30000) // 每 30 秒保存一次
}

// 加载书签
const loadBookmarks = async (bookId) => {
  try {
    const response = await bookmarkApi.getBookBookmarks(bookId)
    if (response.code === 200 && response.data) {
      bookmarks.value = response.data.map(bm => ({
        id: bm.id,
        chapterIndex: bm.chapterIndex || 0,
        chapterTitle: bm.chapterTitle || '',
        createTime: bm.createdTime || bm.createTime
      }))
    }
  } catch (error) {
    console.error('加载书签失败:', error)
  }
}

// 方法
const goBack = () => {
  router.back()
}

const handleMenuCommand = (command) => {
  switch(command) {
    case 'bookmark':
      showBookmarks.value = true
      break
    case 'catalog':
      showCatalog.value = true
      break
    case 'settings':
      showSettings.value = true
      break
    case 'exit':
      goBack()
      break
  }
}

const prevChapter = () => {
  if (currentChapterIndex.value > 0) {
    currentChapterIndex.value--
    progress.value = 0
    scrollToTop()
    loadCurrentChapterContent(currentBook.value.id) // 加载新章节内容
    saveReadingProgress() // 保存进度
  }
}

const nextChapter = () => {
  if (currentChapterIndex.value < chapters.value.length - 1) {
    currentChapterIndex.value++
    progress.value = 0
    scrollToTop()
    loadCurrentChapterContent(currentBook.value.id) // 加载新章节内容
    saveReadingProgress() // 保存进度
  } else {
    ElMessage.info('已经是最后一章了')
  }
}

const jumpToChapter = (index) => {
  currentChapterIndex.value = index
  progress.value = 0
  showCatalog.value = false
  scrollToTop()
  loadCurrentChapterContent(currentBook.value.id) // 加载新章节内容
  saveReadingProgress() // 保存进度
}

const handleProgressChange = (value) => {
  // 根据整体进度跳转到相应的章节
  if (chapters.value.length > 0) {
    const targetIndex = Math.floor((value / 100) * chapters.value.length)
    if (targetIndex !== currentChapterIndex.value) {
      jumpToChapter(targetIndex)
    }
  }
}

const handleScroll = (event) => {
  const { scrollTop, scrollHeight, clientHeight } = event.target
  const newProgress = (scrollTop / (scrollHeight - clientHeight)) * 100
  progress.value = Math.min(100, Math.max(0, newProgress))
}

const scrollToTop = () => {
  nextTick(() => {
    if (contentRef.value) {
      contentRef.value.scrollTop = 0
    }
  })
}

const increaseFontSize = () => {
  if (fontSize.value < 24) {
    fontSize.value += 1
    applySettings()
  }
}

const decreaseFontSize = () => {
  if (fontSize.value > 12) {
    fontSize.value -= 1
    applySettings()
  }
}

const toggleNightMode = () => {
  isNightMode.value = !isNightMode.value
  applySettings()
}

const toggleBookmark = () => {
  const existingBookmark = bookmarks.value.find(
    b => b.chapterIndex === currentChapterIndex.value
  )
  
  if (existingBookmark) {
    // 移除书签
    removeBookmark(existingBookmark.id)
  } else {
    // 添加书签
    addBookmark()
  }
}

const addBookmark = async () => {
  try {
    const chapter = currentChapter.value
    if (!chapter) {
      ElMessage.error('无法获取当前章节信息')
      return
    }

    const response = await bookmarkApi.add({
      bookId: currentBook.value.id,
      chapterTitle: chapter.title,
      pageNumber: Math.floor(progress.value * 100),
      position: Math.floor(progress.value * 10000)
    })

    if (response.code === 200) {
      // 本地也添加书签用于显示
      const newBookmark = {
        id: Date.now(),
        chapterIndex: currentChapterIndex.value,
        chapterTitle: chapter.title,
        createTime: new Date().toISOString()
      }
      bookmarks.value.push(newBookmark)
      ElMessage.success('书签添加成功')
    } else {
      ElMessage.error(response.message || '书签添加失败')
    }
  } catch (error) {
    console.error('添加书签失败:', error)
    ElMessage.error('添加失败：' + (error.message || '未知错误'))
  }
}

const removeBookmark = async (bookmarkId) => {
  try {
    const response = await bookmarkApi.delete(bookmarkId)
    if (response.code === 200) {
      // 本地移除书签
      const index = bookmarks.value.findIndex(b => b.id === bookmarkId)
      if (index > -1) {
        bookmarks.value.splice(index, 1)
        ElMessage.success('书签已删除')
      }
    } else {
      ElMessage.error(response.message || '删除失败')
    }
  } catch (error) {
    console.error('删除书签失败:', error)
    ElMessage.error('删除失败：' + (error.message || '未知错误'))
  }
}

const jumpToBookmark = (bookmark) => {
  currentChapterIndex.value = bookmark.chapterIndex
  progress.value = 0
  showBookmarks.value = false
  scrollToTop()
}

const changeTheme = (themeName) => {
  currentTheme.value = themeName
  applySettings()
}

const applySettings = () => {
  // 应用设置到阅读器
  console.log('应用设置:', {
    fontSize: fontSize.value,
    lineHeight: lineHeight.value,
    pageWidth: pageWidth.value,
    theme: currentTheme.value,
    nightMode: isNightMode.value
  })
}

const resetSettings = () => {
  fontSize.value = 16
  lineHeight.value = 1.8
  pageWidth.value = 80
  currentTheme.value = 'default'
  isNightMode.value = false
  flipMode.value = 'scroll'
  applySettings()
  ElMessage.success('已恢复默认设置')
}

const saveSettings = () => {
  // 保存设置到本地存储
  const settings = {
    fontSize: fontSize.value,
    lineHeight: lineHeight.value,
    pageWidth: pageWidth.value,
    theme: currentTheme.value,
    nightMode: isNightMode.value,
    flipMode: flipMode.value
  }
  localStorage.setItem('readerSettings', JSON.stringify(settings))
  showSettings.value = false
  ElMessage.success('设置已保存')
}

const formatTime = (timeString) => {
  return new Date(timeString).toLocaleString('zh-CN')
}

// 键盘事件处理
const handleKeyPress = (event) => {
  switch(event.key) {
    case 'ArrowLeft':
      prevChapter()
      break
    case 'ArrowRight':
      nextChapter()
      break
    case ' ':
      event.preventDefault()
      // 空格键滚动页面
      if (contentRef.value) {
        contentRef.value.scrollBy({ top: contentRef.value.clientHeight * 0.8 })
      }
      break
  }
}

onMounted(() => {
  loadBookData()

  // 加载保存的设置
  const savedSettings = localStorage.getItem('readerSettings')
  if (savedSettings) {
    try {
      const settings = JSON.parse(savedSettings)
      fontSize.value = settings.fontSize || 16
      lineHeight.value = settings.lineHeight || 1.8
      pageWidth.value = settings.pageWidth || 80
      currentTheme.value = settings.theme || 'default'
      isNightMode.value = settings.nightMode || false
      flipMode.value = settings.flipMode || 'scroll'
    } catch (e) {
      console.error('加载设置失败:', e)
    }
  }

  // 添加键盘事件监听
  window.addEventListener('keydown', handleKeyPress)

  // 启动自动保存阅读进度
  startAutoSaveProgress()
})

onUnmounted(() => {
  // 移除键盘事件监听
  window.removeEventListener('keydown', handleKeyPress)

  // 清理定时器
  if (saveProgressTimer) {
    clearInterval(saveProgressTimer)
  }

  // 离开前保存最后进度
  saveReadingProgress()
})
</script>

<style scoped>
.reader-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: #f5f5f5;
  transition: background-color 0.3s ease;
}

.reader-container.night-mode {
  background-color: #1a1a1a;
}

.reader-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 30px;
  background: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  z-index: 100;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.book-info {
  display: flex;
  flex-direction: column;
}

.book-title {
  margin: 0;
  font-size: 18px;
  font-weight: bold;
  color: #333;
}

.book-author {
  margin: 3px 0 0 0;
  font-size: 14px;
  color: #666;
}

.reader-content {
  flex: 1;
  overflow: hidden;
  display: flex;
  justify-content: center;
  padding: 0;
}

/* PDF 阅读器样式 */
.pdf-reader {
  width: 100%;
  height: 100%;
  background: #f5f5f5;
}

.pdf-reader iframe {
  width: 100%;
  height: 100%;
  border: none;
}

.content-wrapper {
  width: 100%;
  max-width: 800px;
  background: white;
  border-radius: 8px;
  padding: 40px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  overflow-y: auto;
  height: 100%;
}

.chapter-title {
  text-align: center;
  font-size: 24px;
  font-weight: bold;
  margin-bottom: 30px;
  color: #333;
  padding-bottom: 15px;
  border-bottom: 2px solid #8b4513;
}

.chapter-content {
  line-height: v-bind('lineHeight');
}

.paragraph {
  margin: 0 0 20px 0;
  text-indent: 2em;
  line-height: inherit;
}

.reader-footer {
  background: white;
  padding: 15px 30px;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
}

.progress-section {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 15px;
}

.chapter-info {
  font-size: 14px;
  color: #666;
  white-space: nowrap;
}

.progress-slider {
  flex: 1;
}

.progress-percent {
  font-size: 14px;
  color: #8b4513;
  font-weight: bold;
  min-width: 40px;
  text-align: right;
}

.navigation-buttons {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.floating-toolbar {
  position: fixed;
  right: 30px;
  top: 50%;
  transform: translateY(-50%);
  z-index: 1000;
}

.toolbar-buttons {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.catalog-dialog :deep(.el-dialog__body) {
  padding: 10px 20px;
  max-height: 400px;
  overflow-y: auto;
}

.catalog-list {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.catalog-item {
  padding: 12px 15px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  gap: 10px;
}

.catalog-item:hover {
  background-color: #f0f9ff;
}

.catalog-item.active {
  background-color: #e6f7ff;
  color: #1890ff;
  font-weight: bold;
}

.chapter-number {
  font-weight: bold;
  color: #8b4513;
  min-width: 60px;
}

.settings-dialog :deep(.el-dialog__body) {
  padding: 20px;
}

.settings-content {
  display: flex;
  flex-direction: column;
  gap: 25px;
}

.setting-group h3 {
  margin: 0 0 15px 0;
  color: #333;
  font-size: 16px;
}

.font-controls {
  display: flex;
  align-items: center;
  gap: 15px;
}

.font-size-display {
  min-width: 50px;
  text-align: center;
  font-weight: bold;
  color: #8b4513;
}

.theme-options {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.theme-option {
  padding: 10px 20px;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.3s ease;
  border: 2px solid transparent;
  text-align: center;
  min-width: 80px;
}

.theme-option:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 8px rgba(0, 0, 0, 0.1);
}

.theme-option.active {
  border-color: #8b4513;
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(139, 69, 19, 0.3);
}

.bookmarks-list {
  max-height: 400px;
  overflow-y: auto;
}

.bookmark-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px;
  border-bottom: 1px solid #eee;
}

.bookmark-info {
  flex: 1;
}

.bookmark-chapter {
  font-weight: bold;
  margin-bottom: 5px;
}

.bookmark-position {
  font-size: 14px;
  color: #666;
  margin-bottom: 3px;
}

.bookmark-time {
  font-size: 12px;
  color: #999;
}

.empty-bookmarks {
  text-align: center;
  padding: 40px 20px;
}

:deep(.el-slider__bar) {
  background-color: #8b4513;
}

:deep(.el-slider__button) {
  border-color: #8b4513;
}

:deep(.el-button--primary) {
  background-color: #8b4513;
  border-color: #8b4513;
}

:deep(.el-button--primary:hover) {
  background-color: #a0522d;
  border-color: #a0522d;
}

/* 夜间模式样式 */
.reader-container.night-mode .reader-header,
.reader-container.night-mode .reader-footer {
  background: #2d2d2d;
  color: #e0e0e0;
}

.reader-container.night-mode .content-wrapper {
  background: #1a1a1a;
  color: #e0e0e0;
}

.reader-container.night-mode .book-title,
.reader-container.night-mode .chapter-title {
  color: #e0e0e0;
}

.reader-container.night-mode .catalog-item:hover {
  background-color: #3d3d3d;
}

.reader-container.night-mode .catalog-item.active {
  background-color: #3d3d3d;
  color: #409eff;
}
</style>