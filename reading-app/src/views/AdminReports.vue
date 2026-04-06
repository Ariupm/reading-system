<template>
  <div class="admin-reports">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1>📋 举报处理</h1>
      <p>处理用户举报的评论</p>
    </div>

    <!-- 举报列表 -->
    <div class="reports-container">
      <el-card v-if="reports.length === 0" class="empty-card">
        <el-empty description="暂无待处理的举报" />
      </el-card>

      <el-card v-else v-for="report in reports" :key="report.id" class="report-card">
        <div class="report-header">
          <el-tag :type="report.status === 0 ? 'warning' : report.status === 1 ? 'success' : 'info'" size="small">
            {{ report.status === 0 ? '待处理' : report.status === 1 ? '已处理' : '已忽略' }}
          </el-tag>
          <span class="report-time">{{ formatTime(report.createdTime) }}</span>
        </div>

        <div class="report-body">
          <div class="report-info">
            <div class="info-row">
              <span class="label">举报 ID：</span>
              <span class="value">{{ report.id }}</span>
            </div>
            <div class="info-row">
              <span class="label">举报用户：</span>
              <span class="value">{{ report.username || '未知用户' }}</span>
            </div>
            <div class="info-row">
              <span class="label">评论内容：</span>
              <span class="value">{{ report.commentContent || '评论已删除' }}</span>
            </div>
          </div>

          <div class="report-reason">
            <div class="reason-label">举报原因：</div>
            <div class="reason-content">{{ report.reason }}</div>
          </div>

          <div v-if="report.handleResult" class="report-result">
            <div class="result-label">处理结果：</div>
            <div class="result-content">{{ report.handleResult }}</div>
          </div>
        </div>

        <div v-if="report.status === 0" class="report-actions">
          <el-button type="success" size="small" @click="handleReport(report, 1)">
            通过举报（删除评论）
          </el-button>
          <el-button type="info" size="small" @click="handleReport(report, 2)">
            忽略举报
          </el-button>
        </div>
      </el-card>
    </div>

    <!-- 处理举报对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogType === 1 ? '通过举报' : '忽略举报'"
      width="500px"
    >
      <el-form :model="reportForm" label-width="80px">
        <el-form-item label="处理备注">
          <el-input
            v-model="reportForm.handleResult"
            type="textarea"
            :rows="4"
            placeholder="请输入处理备注..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmHandle" :loading="handling">
          确认
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/utils/api'

// 响应式数据
const reports = ref([])
const dialogVisible = ref(false)
const dialogType = ref(1) // 1-通过举报，2-忽略举报
const handling = ref(false)
const currentReportId = ref(null)

const reportForm = ref({
  handleResult: ''
})

// 加载举报列表
const loadReports = async () => {
  try {
    const response = await adminApi.getReportList()
    if (response.code === 200 && response.data) {
      reports.value = response.data
    }
  } catch (error) {
    console.error('加载举报列表失败:', error)
    ElMessage.error('加载举报列表失败')
  }
}

// 处理举报
const handleReport = (report, type) => {
  currentReportId.value = report.id
  dialogType.value = type
  reportForm.value.handleResult = type === 1 ? '举报属实，已删除评论' : '经核查，该评论无违规'
  dialogVisible.value = true
}

// 确认处理
const confirmHandle = async () => {
  handling.value = true
  try {
    const response = await adminApi.handleReport(
      currentReportId.value,
      dialogType.value,
      reportForm.value.handleResult
    )
    if (response.code === 200) {
      ElMessage.success('处理成功')
      dialogVisible.value = false
      await loadReports()
    } else {
      ElMessage.error(response.message || '处理失败')
    }
  } catch (error) {
    console.error('处理举报失败:', error)
    ElMessage.error('处理失败')
  } finally {
    handling.value = false
  }
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(() => {
  loadReports()
})
</script>

<style scoped>
.admin-reports {
  padding: 20px;
}

.page-header {
  margin-bottom: 20px;
}

.page-header h1 {
  font-size: 24px;
  margin-bottom: 8px;
}

.page-header p {
  color: #666;
  margin: 0;
}

.reports-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.empty-card {
  text-align: center;
  padding: 60px 0;
}

.report-card {
  margin-bottom: 16px;
}

.report-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.report-time {
  color: #999;
  font-size: 13px;
}

.report-body {
  margin-bottom: 16px;
}

.report-info {
  display: flex;
  gap: 24px;
  margin-bottom: 12px;
  font-size: 14px;
}

.info-row {
  display: flex;
  align-items: center;
}

.info-row .label {
  color: #666;
  margin-right: 4px;
}

.info-row .value {
  color: #333;
}

.report-reason {
  background-color: #f5f7fa;
  padding: 12px;
  border-radius: 4px;
  margin-bottom: 12px;
}

.reason-label {
  font-weight: 500;
  margin-bottom: 4px;
  color: #666;
}

.reason-content {
  color: #333;
  line-height: 1.5;
}

.report-result {
  background-color: #f0f9eb;
  padding: 12px;
  border-radius: 4px;
}

.result-label {
  font-weight: 500;
  margin-bottom: 4px;
  color: #666;
}

.result-content {
  color: #333;
  line-height: 1.5;
}

.report-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  border-top: 1px solid #ebeef5;
  padding-top: 16px;
}
</style>
