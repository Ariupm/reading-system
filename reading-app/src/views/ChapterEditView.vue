<template>
  <div class="chapter-edit" v-loading="loading">
    <div class="page-header">
      <div class="header-left">
        <el-button circle @click="goBack">
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <h1>{{ book?.title || '图书编辑' }}</h1>
      </div>
      <div class="header-right">
        <el-button type="primary" @click="addNewChapterQuick">
          <el-icon><Plus /></el-icon> 添加章节
        </el-button>
        <el-button type="success" @click="submitForReview" :disabled="!canSubmit">
          提交审核
        </el-button>
      </div>
    </div>

    <div class="edit-content">
      <!-- 左侧章节列表 -->
      <div class="chapter-list-panel">
        <h3>章节列表</h3>
        <el-input
          v-model="chapterSearch"
          placeholder="搜索章节..."
          clearable
          size="small"
          class="mb-3"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="chapter-list">
          <div
            v-for="chapter in filteredChapters"
            :key="chapter.id"
            class="chapter-item"
            :class="{ active: currentChapter?.id === chapter.id }"
            @click="loadChapterContent(chapter)"
          >
            <div class="chapter-title">{{ chapter.chapterTitle || `第${chapter.chapterIndex + 1}章` }}</div>
            <div class="chapter-meta">
              <span class="word-count">{{ chapter.wordCount || 0 }} 字</span>
              <el-tag :type="getStatusType(chapter.status)" size="small">
                {{ getStatusText(chapter.status) }}
              </el-tag>
            </div>
          </div>
          <el-empty v-if="chapters.length === 0" description="暂无章节" />
        </div>
      </div>

      <!-- 右侧编辑区域 -->
      <div class="editor-panel">
        <div v-if="currentChapter" class="editor-wrapper">
          <div class="editor-header">
            <el-input
              v-model="currentChapter.chapterTitle"
              placeholder="章节标题"
              class="chapter-title-input"
            />
            <div class="editor-actions">
              <el-button @click="resetContent">重置</el-button>
              <el-button type="primary" @click="saveChapter" :loading="saving">保存</el-button>
            </div>
          </div>
          <el-input
            v-model="currentChapter.content"
            type="textarea"
            :rows="30"
            placeholder="请输入章节内容..."
            class="chapter-editor"
          />
          <div class="editor-footer">
            <span class="char-count">{{ currentChapter.content?.length || 0 }} 字</span>
            <el-button type="danger" @click="deleteChapter" :loading="deleting">删除章节</el-button>
          </div>
        </div>
        <el-empty v-else description="请选择章节进行编辑" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, Plus, Search } from '@element-plus/icons-vue'
import { bookApi, bookContentApi } from '@/utils/api'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const saving = ref(false)
const deleting = ref(false)
const book = ref(null)
const chapters = ref([])
const currentChapter = ref(null)
const chapterSearch = ref('')

const filteredChapters = computed(() => {
  if (!chapterSearch.value) return chapters.value
  return chapters.value.filter(ch =>
    ch.chapterTitle?.toLowerCase().includes(chapterSearch.value.toLowerCase())
  )
})

const canSubmit = computed(() => {
  return chapters.value.some(ch => ch.status === 0 || ch.status === 2)
})

const getStatusType = (status) => {
  switch(status) {
    case 0: return 'warning'
    case 1: return 'success'
    case 2: return 'danger'
    default: return 'info'
  }
}

const getStatusText = (status) => {
  switch(status) {
    case 0: return '待审核'
    case 1: return '已通过'
    case 2: return '已驳回'
    default: return '未知'
  }
}

const loadBookInfo = async () => {
  const bookId = route.params.id
  try {
    const response = await bookApi.getBookDetail(bookId)
    if (response.code === 200 && response.data) {
      book.value = response.data
    }
  } catch (error) {
    console.error('加载图书信息失败:', error)
  }
}

const loadChapters = async () => {
  loading.value = true
  const bookId = route.params.id
  try {
    const response = await bookContentApi.getChapters(bookId)
    if (response.code === 200 && response.data) {
      chapters.value = response.data
      // 默认选中第一章
      if (response.data.length > 0 && !currentChapter.value) {
        loadChapterContent(response.data[0])
      }
    }
  } catch (error) {
    console.error('加载章节列表失败:', error)
  } finally {
    loading.value = false
  }
}

const loadChapterContent = async (chapter) => {
  const bookId = route.params.id
  try {
    const response = await bookContentApi.getChapter(bookId, chapter.chapterIndex)
    if (response.code === 200 && response.data) {
      currentChapter.value = { ...response.data }
    }
  } catch (error) {
    console.error('加载章节内容失败:', error)
    ElMessage.error('加载章节内容失败')
  }
}

const saveChapter = async () => {
  if (!currentChapter.value) return
  if (!currentChapter.value.chapterTitle?.trim()) {
    ElMessage.warning('请输入章节标题')
    return
  }
  if (!currentChapter.value.content?.trim()) {
    ElMessage.warning('请输入章节内容')
    return
  }

  saving.value = true
  try {
    // 更新字数
    currentChapter.value.wordCount = currentChapter.value.content.length
    // 调用保存接口
    const response = await bookContentApi.saveChapter(currentChapter.value)
    if (response.code === 200) {
      ElMessage.success('保存成功')
      // 更新章节列表
      await loadChapters()
    } else {
      ElMessage.error(response.message || '保存失败')
    }
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败')
  } finally {
    saving.value = false
  }
}

const resetContent = () => {
  if (currentChapter.value) {
    loadChapterContent(currentChapter.value)
  }
}

const deleteChapter = async () => {
  if (!currentChapter.value) return

  try {
    await ElMessageBox.confirm('确定要删除这个章节吗？', '确认删除', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    deleting.value = true
    // 调用删除接口
    const bookId = route.params.id
    const response = await bookContentApi.deleteChapter(bookId, currentChapter.value.id)
    if (response.code === 200) {
      ElMessage.success('删除成功')
      currentChapter.value = null
      await loadChapters()
    } else {
      ElMessage.error(response.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  } finally {
    deleting.value = false
  }
}

const addNewChapterQuick = async () => {
  const bookId = route.params.id
  saving.value = true
  try {
    // 计算下一章的索引
    const maxIndex = chapters.value.reduce((max, ch) => Math.max(max, ch.chapterIndex || 0), -1)
    const newChapterIndex = maxIndex + 1
    const newChapterData = {
      bookId,
      chapterIndex: newChapterIndex,
      chapterTitle: `第${newChapterIndex + 1}章`,
      content: '',
      wordCount: 0,
      status: 0 // 待审核
    }

    const response = await bookContentApi.addChapter(newChapterData)
    if (response.code === 200) {
      ElMessage.success('添加成功')
      // 重新加载章节列表
      await loadChapters()
      // 自动选中新添加的章节进行编辑
      const newChapter = chapters.value.find(ch => ch.chapterIndex === newChapterIndex)
      if (newChapter) {
        await loadChapterContent(newChapter)
      }
    } else {
      ElMessage.error(response.message || '添加失败')
    }
  } catch (error) {
    console.error('添加失败:', error)
    ElMessage.error('添加失败')
  } finally {
    saving.value = false
  }
}

const submitForReview = async () => {
  try {
    await ElMessageBox.confirm('确定要提交审核吗？', '提交审核', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'info'
    })

    const bookId = route.params.id
    // 调用提交审核接口
    const response = await bookApi.submitAudit(bookId)
    if (response.code === 200) {
      ElMessage.success(response.data || '提交成功')
      await loadChapters()
    } else {
      ElMessage.error(response.message || '提交失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('提交失败:', error)
      ElMessage.error('提交失败')
    }
  }
}

const goBack = () => {
  router.push('/creation/books')
}

onMounted(() => {
  loadBookInfo()
  loadChapters()
})
</script>

<style scoped>
.chapter-edit {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #f5f5f5;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 30px;
  background: white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 15px;
}

.header-left h1 {
  font-size: 20px;
  color: #333;
  margin: 0;
}

.header-right {
  display: flex;
  gap: 10px;
}

.edit-content {
  flex: 1;
  display: flex;
  gap: 20px;
  padding: 20px;
  overflow: hidden;
}

.chapter-list-panel {
  width: 300px;
  background: white;
  border-radius: 12px;
  padding: 20px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.chapter-list-panel h3 {
  margin: 0 0 15px 0;
  font-size: 16px;
  color: #333;
}

.mb-3 {
  margin-bottom: 15px;
}

.chapter-list {
  flex: 1;
  overflow-y: auto;
}

.chapter-item {
  padding: 12px 15px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.3s ease;
  margin-bottom: 10px;
  border: 1px solid #eee;
}

.chapter-item:hover {
  background: #f5f5f5;
}

.chapter-item.active {
  background: #e6f7ff;
  border-color: #1890ff;
}

.chapter-title {
  font-weight: bold;
  color: #333;
  margin-bottom: 8px;
  font-size: 14px;
}

.chapter-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.word-count {
  font-size: 12px;
  color: #999;
}

.editor-panel {
  flex: 1;
  background: white;
  border-radius: 12px;
  padding: 20px;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.editor-wrapper {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.editor-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  gap: 15px;
}

.chapter-title-input {
  flex: 1;
}

.chapter-editor {
  flex: 1;
  font-size: 16px;
  line-height: 1.8;
}

.editor-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 15px;
  border-top: 1px solid #eee;
  margin-top: 15px;
}

.char-count {
  font-size: 14px;
  color: #999;
}
</style>
