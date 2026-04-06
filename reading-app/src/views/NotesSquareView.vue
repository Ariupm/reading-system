<template>
  <div class="notes-square">
    <!-- 顶部搜索栏 -->
    <div class="search-header">
      <div class="search-box">
        <el-input
          v-model="keyword"
          placeholder="搜索笔记内容..."
          size="large"
          clearable
          @keyup.enter="searchNotes"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
          <template #append>
            <el-button type="primary" @click="searchNotes">搜索</el-button>
          </template>
        </el-input>
      </div>
      <div class="sort-options">
        <el-radio-group v-model="sortBy" @change="loadNotes">
          <el-radio-button label="newest">最新</el-radio-button>
          <el-radio-button label="hot">最热</el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <!-- 笔记列表 -->
    <div class="notes-list" v-loading="loading">
      <div
        v-for="note in notes"
        :key="note.id"
        class="note-card"
        @click="goToNoteDetail(note.id)"
      >
        <div class="note-header">
          <div class="note-title">{{ note.title || '无题' }}</div>
          <div class="note-meta">
            <span class="note-tags" v-if="note.tags">
              <el-tag size="small" v-for="tag in note.tags.split(',')" :key="tag" @click.stop>
                {{ tag.trim() }}
              </el-tag>
            </span>
            <span class="note-time">{{ formatDate(note.createdTime) }}</span>
          </div>
        </div>
        <div class="note-content" v-html="truncateContent(note.content)"></div>
        <div class="note-footer">
          <div class="note-stats">
            <span><el-icon><View /></el-icon> {{ note.viewCount }}</span>
            <span><HeartIcon :filled="false" className="heart-icon" /> {{ note.likeCount }}</span>
            <span><el-icon><ChatSquare /></el-icon> {{ note.commentCount || 0 }}</span>
          </div>
          <div class="note-author">
            <el-avatar :size="24">{{ note.authorName?.charAt(0) || 'U' }}</el-avatar>
            <span>{{ note.authorName || '匿名' }}</span>
          </div>
        </div>
      </div>

      <!-- 空状态 -->
      <el-empty v-if="!loading && notes.length === 0" description="暂无笔记" />
    </div>

    <!-- 分页 -->
    <div class="pagination-wrapper" v-if="total > pageSize">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next, jumper"
        @current-change="loadNotes"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, View, ChatSquare } from '@element-plus/icons-vue'
import HeartIcon from '@/components/HeartIcon.vue'
import { ElMessage } from 'element-plus'
import { notesSquareApi } from '@/utils/api'

const router = useRouter()

const loading = ref(false)
const notes = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const keyword = ref('')
const sortBy = ref('newest')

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

const truncateContent = (content) => {
  if (!content) return ''
  // 去除 HTML 标签
  const text = content.replace(/<[^>]*>/g, '')
  if (text.length > 200) {
    return text.substring(0, 200) + '...'
  }
  return text
}

const loadNotes = async () => {
  loading.value = true
  try {
    const response = await notesSquareApi.getSquare({
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      keyword: keyword.value.trim() || undefined,
      sortBy: sortBy.value
    })

    if (response.code === 200 && response.data) {
      // 处理返回的数据，可能是 records 或 data.data
      const rawData = response.data.records || response.data.data || []
      notes.value = rawData.map(item => {
        // 如果是 Map 格式，直接返回
        if (item.authorName !== undefined) {
          return item
        }
        // 如果是 Note 实体，添加默认作者信息
        return {
          ...item,
          authorName: item.authorName || '匿名',
          authorAvatar: item.authorAvatar || null
        }
      })
      total.value = response.data.total || 0
    }
  } catch (error) {
    console.error('加载笔记失败:', error)
    ElMessage.error('加载笔记失败')
  } finally {
    loading.value = false
  }
}

const searchNotes = () => {
  currentPage.value = 1
  loadNotes()
}

const goToNoteDetail = (noteId) => {
  router.push(`/notes/${noteId}`)
}

onMounted(() => {
  loadNotes()
})
</script>

<style scoped>
.notes-square {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.search-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding: 20px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.search-box {
  flex: 1;
  max-width: 500px;
}

.sort-options {
  margin-left: 20px;
}

.notes-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.note-card {
  background: white;
  border-radius: 12px;
  padding: 25px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  transition: all 0.3s ease;
}

.note-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.note-header {
  margin-bottom: 15px;
}

.note-title {
  font-size: 20px;
  font-weight: bold;
  color: #333;
  margin-bottom: 10px;
}

.note-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.note-tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.note-time {
  font-size: 14px;
  color: #999;
}

.note-content {
  font-size: 15px;
  line-height: 1.8;
  color: #666;
  margin-bottom: 20px;
}

.note-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 15px;
  border-top: 1px solid #eee;
}

.note-stats {
  display: flex;
  gap: 20px;
  color: #666;
  font-size: 14px;
}

.note-stats span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.note-author {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #666;
  font-size: 14px;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 30px;
  padding: 20px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}
</style>
