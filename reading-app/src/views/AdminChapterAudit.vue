<template>
  <div class="chapter-audit-container">
    <div class="page-header">
      <h2>章节审核</h2>
      <p>审核用户提交的图书章节内容</p>
    </div>

    <el-card class="table-card">
      <el-table
        v-loading="loading"
        :data="chapterList"
        border
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="图书信息" width="200">
          <template #default="{ row }">
            <div class="book-info">
              <span class="book-title">{{ row.book?.title || '未知图书' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="chapterTitle" label="章节标题" min-width="180" />
        <el-table-column prop="chapterIndex" label="章节序号" width="100" />
        <el-table-column prop="wordCount" label="字数" width="100" />
        <el-table-column label="作者" width="120">
          <template #default="{ row }">
            <span>{{ row.uploader?.nickname || row.uploader?.username || '未知' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 0" type="warning">待审核</el-tag>
            <el-tag v-else-if="row.status === 1" type="success">已通过</el-tag>
            <el-tag v-else-if="row.status === 2" type="danger">已驳回</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button
                v-if="row.status === 0"
                type="success"
                size="small"
                @click="handleAudit(row, 1)"
              >
                通过
              </el-button>
              <el-button
                v-if="row.status === 0"
                type="danger"
                size="small"
                @click="handleReject(row)"
              >
                驳回
              </el-button>
              <el-button
                type="primary"
                size="small"
                @click="viewChapterDetail(row)"
              >
                查看详情
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="pagination.total"
          @size-change="loadChapters"
          @current-change="loadChapters"
        />
      </div>
    </el-card>

    <!-- 章节详情对话框 -->
    <el-dialog
      v-model="detailVisible"
      title="章节详情"
      width="800px"
      :close-on-click-modal="false"
    >
      <div v-if="currentChapter" class="chapter-detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="章节标题">
            {{ currentChapter.chapterTitle }}
          </el-descriptions-item>
          <el-descriptions-item label="章节序号">
            第{{ currentChapter.chapterIndex + 1 }}章
          </el-descriptions-item>
          <el-descriptions-item label="图书名称">
            {{ currentChapter.book?.title || '未知' }}
          </el-descriptions-item>
          <el-descriptions-item label="字数">
            {{ currentChapter.wordCount || 0 }}字
          </el-descriptions-item>
          <el-descriptions-item label="作者">
            {{ currentChapter.uploader?.nickname || currentChapter.uploader?.username || '未知' }}
          </el-descriptions-item>
          <el-descriptions-item label="提交时间">
            {{ currentChapter.createTime }}
          </el-descriptions-item>
        </el-descriptions>

        <el-divider>章节内容</el-divider>
        <div class="chapter-content">
          {{ currentChapter.content || '无内容' }}
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">取消</el-button>
        <el-button v-if="currentChapter?.status === 0" type="success" @click="handleAudit(currentChapter, 1)">
          通过
        </el-button>
        <el-button v-if="currentChapter?.status === 0" type="danger" @click="handleReject(currentChapter)">
          驳回
        </el-button>
      </template>
    </el-dialog>

    <!-- 驳回原因对话框 -->
    <el-dialog
      v-model="rejectVisible"
      title="驳回原因"
      width="500px"
      :close-on-click-modal="false"
    >
      <el-input
        v-model="rejectReason"
        type="textarea"
        :rows="4"
        placeholder="请输入驳回原因（可选）"
      />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookContentApi } from '@/utils/api'

// 响应式数据
const loading = ref(false)
const chapterList = ref([])
const detailVisible = ref(false)
const rejectVisible = ref(false)
const currentChapter = ref(null)
const rejectReason = ref('')

const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 加载章节列表
const loadChapters = async () => {
  loading.value = true
  try {
    const response = await bookContentApi.getAuditChapterList({
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize
    })
    if (response.code === 200) {
      chapterList.value = response.data || []
      pagination.total = chapterList.value.length
    } else {
      ElMessage.error(response.message || '加载失败')
    }
  } catch (error) {
    console.error('加载章节列表失败:', error)
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

// 查看章节详情
const viewChapterDetail = (chapter) => {
  currentChapter.value = chapter
  detailVisible.value = true
}

// 处理审核通过
const handleAudit = async (chapter, status) => {
  try {
    await ElMessageBox.confirm(
      `确定要${status === 1 ? '通过' : '驳回'}章节"${chapter.chapterTitle}"吗？`,
      '确认审核',
      { type: 'warning' }
    )

    const response = await bookContentApi.auditChapter(chapter.id, status)
    if (response.code === 200) {
      ElMessage.success(status === 1 ? '审核通过' : '已驳回')
      loadChapters()
    } else {
      ElMessage.error(response.message || '操作失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('审核失败:', error)
      ElMessage.error('操作失败')
    }
  }
}

// 处理驳回
const handleReject = (chapter) => {
  currentChapter.value = chapter
  rejectReason.value = ''
  rejectVisible.value = true
}

// 确认驳回
const confirmReject = async () => {
  try {
    const response = await bookContentApi.auditChapter(
      currentChapter.value.id,
      2,
      rejectReason.value || '内容不符合规范'
    )
    if (response.code === 200) {
      ElMessage.success('已驳回')
      rejectVisible.value = false
      loadChapters()
    } else {
      ElMessage.error(response.message || '操作失败')
    }
  } catch (error) {
    console.error('驳回失败:', error)
    ElMessage.error('操作失败')
  }
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  if (isNaN(date.getTime())) return ''
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}`
}

onMounted(() => {
  loadChapters()
})
</script>

<style scoped>
.chapter-audit-container {
  padding: 20px;
}

.page-header {
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0 0 8px 0;
  font-size: 24px;
  color: #333;
}

.page-header p {
  margin: 0;
  color: #666;
  font-size: 14px;
}

.table-card {
  margin-bottom: 20px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.book-info {
  display: flex;
  align-items: center;
}

.book-title {
  font-weight: 500;
  color: #409eff;
}

.chapter-detail {
  max-height: 600px;
  overflow-y: auto;
}

.chapter-content {
  background-color: #f5f7fa;
  padding: 20px;
  border-radius: 4px;
  line-height: 1.8;
  white-space: pre-wrap;
  max-height: 400px;
  overflow-y: auto;
}

.action-buttons {
  display: flex;
  gap: 4px;
  flex-wrap: nowrap;
}

.action-buttons .el-button {
  flex: 0 0 auto;
  padding: 5px 10px;
  font-size: 12px;
}
</style>
