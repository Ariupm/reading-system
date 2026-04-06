<template>
  <div class="creation-notes">
    <div class="page-header">
      <h1>我的心情笔记</h1>
      <el-button type="primary" @click="goToCreate">
        <el-icon><Plus /></el-icon> 写笔记
      </el-button>
    </div>

    <!-- 笔记列表 -->
    <div class="notes-list" v-loading="loading">
      <div
        v-for="note in notes"
        :key="note.id"
        class="note-item"
        @click="goToDetail(note.id)"
      >
        <div class="note-header">
          <h3 class="note-title">{{ note.title || '无题' }}</h3>
          <div class="note-meta">
            <el-tag :type="note.isPublic === 1 ? 'success' : 'info'" size="small">
              {{ note.isPublic === 1 ? '公开' : '私密' }}
            </el-tag>
            <el-tag :type="note.status === 1 ? '' : 'warning'" size="small">
              {{ note.status === 1 ? '已发布' : '草稿' }}
            </el-tag>
            <span class="note-time">{{ formatDate(note.createdTime) }}</span>
          </div>
        </div>
        <div class="note-content" v-html="truncateContent(note.content)"></div>
        <div class="note-footer">
          <div class="note-stats">
            <span><el-icon><View /></el-icon> {{ note.viewCount }}</span>
            <span><HeartIcon :filled="false" className="heart-icon" /> {{ note.likeCount }}</span>
          </div>
          <div class="note-actions">
            <el-button size="small" @click.stop="editNote(note.id)">编辑</el-button>
            <el-button size="small" type="danger" @click.stop="deleteNote(note.id)">删除</el-button>
          </div>
        </div>
      </div>

      <el-empty v-if="!loading && notes.length === 0" description="暂无笔记，记录你的第一缕思绪吧！" />
    </div>

    <!-- 分页 -->
    <div class="pagination-wrapper" v-if="total > pageSize">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="loadNotes"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, View } from '@element-plus/icons-vue'
import HeartIcon from '@/components/HeartIcon.vue'
import { noteApi } from '@/utils/api'

const router = useRouter()

const loading = ref(false)
const notes = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleDateString('zh-CN')
}

const truncateContent = (content) => {
  if (!content) return ''
  const text = content.replace(/<[^>]*>/g, '')
  if (text.length > 150) {
    return text.substring(0, 150) + '...'
  }
  return text
}

const loadNotes = async () => {
  loading.value = true
  try {
    const response = await noteApi.getMyNotes({
      pageNum: currentPage.value,
      pageSize: pageSize.value
    })
    if (response.code === 200 && response.data) {
      notes.value = response.data.records || response.data.data || []
      total.value = response.data.total || 0
    }
  } catch (error) {
    console.error('加载笔记列表失败:', error)
    ElMessage.error('加载笔记列表失败')
  } finally {
    loading.value = false
  }
}

const goToCreate = () => {
  router.push('/creation/notes/new')
}

const editNote = (id) => {
  router.push(`/creation/notes/${id}/edit`)
}

const goToDetail = (id) => {
  router.push(`/notes/${id}`)
}

const deleteNote = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇笔记吗？', '确认删除', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await noteApi.delete(id)
    ElMessage.success('删除成功')
    loadNotes()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadNotes()
})
</script>

<style scoped>
.creation-notes {
  max-width: 1000px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
}

.page-header h1 {
  font-size: 28px;
  color: #333;
}

.notes-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.note-item {
  background: white;
  border-radius: 12px;
  padding: 25px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  transition: all 0.3s ease;
}

.note-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
}

.note-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.note-title {
  font-size: 20px;
  color: #333;
  margin: 0;
}

.note-meta {
  display: flex;
  gap: 10px;
  align-items: center;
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

.note-actions {
  display: flex;
  gap: 10px;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}
</style>
