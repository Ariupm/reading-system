<template>
  <div class="announcements-page">
    <!-- 页面标题 -->
    <div class="page-header">
      <h2>📢 系统通知</h2>
      <p>向平台用户发送系统通知</p>
    </div>

    <!-- 发送通知表单 -->
    <el-card class="form-card">
      <template #header>
        <div class="card-header">
          <span>发送新通知</span>
        </div>
      </template>

      <el-form
        :model="notificationForm"
        :rules="formRules"
        ref="formRef"
        label-width="100px"
      >
        <el-form-item label="通知标题" prop="title">
          <el-input
            v-model="notificationForm.title"
            placeholder="请输入通知标题"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="通知内容" prop="message">
          <el-input
            v-model="notificationForm.message"
            type="textarea"
            :rows="6"
            placeholder="请输入通知内容"
            maxlength="1000"
            show-word-limit
          />
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            @click="sendNotification"
            :loading="sending"
            :disabled="!canSend"
          >
            {{ sending ? '发送中...' : '发送通知' }}
          </el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 发送记录 -->
    <el-card class="history-card">
      <template #header>
        <div class="card-header">
          <span>发送记录</span>
        </div>
      </template>

      <el-table :data="sendHistory" style="width: 100%">
        <el-table-column prop="title" label="标题" min-width="200" />
        <el-table-column prop="message" label="内容" min-width="300" show-overflow-tooltip />
        <el-table-column prop="userCount" label="发送人数" width="100" />
        <el-table-column prop="sendTime" label="发送时间" width="180" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'success' ? 'success' : 'info'">
              {{ row.status === 'success' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="sendHistory.length === 0" class="empty-history">
        <el-empty description="暂无发送记录" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/utils/api'

const formRef = ref(null)
const sending = ref(false)
const canSend = ref(true)

// 表单数据
const notificationForm = reactive({
  title: '',
  message: ''
})

// 表单验证规则
const formRules = {
  title: [
    { required: true, message: '请输入通知标题', trigger: 'blur' },
    { min: 1, max: 200, message: '标题长度在 1 到 200 个字符之间', trigger: 'blur' }
  ],
  message: [
    { required: true, message: '请输入通知内容', trigger: 'blur' },
    { min: 1, max: 1000, message: '内容长度在 1 到 1000 个字符之间', trigger: 'blur' }
  ]
}

// 发送记录
const sendHistory = ref([])

// 发送通知
const sendNotification = async () => {
  if (!formRef.value) return

  await formRef.value.validate(async (valid) => {
    if (!valid) return

    try {
      await ElMessageBox.confirm(
        '确定要向所有用户发送此通知吗？',
        '确认发送',
        {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }
      )

      sending.value = true
      canSend.value = false

      const response = await adminApi.broadcastNotification({
        title: notificationForm.title,
        message: notificationForm.message
      })

      if (response.code === 200) {
        ElMessage.success('通知已发送，共发送到 ' + response.data.totalUsers + ' 位用户')

        // 添加到发送记录
        sendHistory.value.unshift({
          title: notificationForm.title,
          message: notificationForm.message,
          userCount: response.data.totalUsers,
          sendTime: new Date().toLocaleString('zh-CN'),
          status: 'success'
        })

        // 重置表单
        resetForm()
      } else {
        ElMessage.error(response.message || '发送失败')
        canSend.value = true
      }
    } catch (error) {
      if (error !== 'cancel') {
        ElMessage.error('发送失败：' + (error.message || '未知错误'))
      }
      canSend.value = true
    } finally {
      sending.value = false
    }
  })
}

// 重置表单
const resetForm = () => {
  notificationForm.title = ''
  notificationForm.message = ''
  if (formRef.value) {
    formRef.value.clearValidate()
  }
  canSend.value = true
}

// 加载发送记录（本地存储）
const loadHistory = () => {
  const saved = localStorage.getItem('notificationHistory')
  if (saved) {
    try {
      sendHistory.value = JSON.parse(saved)
    } catch (e) {
      sendHistory.value = []
    }
  }
}

// 保存发送记录到本地存储
const saveHistory = () => {
  localStorage.setItem('notificationHistory', JSON.stringify(sendHistory.value))
}

onMounted(() => {
  loadHistory()
})

// 监听发送记录变化，自动保存
watch(sendHistory, () => {
  saveHistory()
}, { deep: true })
</script>

<style scoped>
.announcements-page {
  padding: 20px;
}

.page-header {
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0 0 8px 0;
  color: #333;
  font-size: 24px;
}

.page-header p {
  margin: 0;
  color: #666;
  font-size: 14px;
}

.form-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 500;
}

.history-card {
  background: #fff;
}

.empty-history {
  padding: 40px 0;
  text-align: center;
}

:deep(.el-form-item__label) {
  font-weight: 500;
}

:deep(.el-button--primary) {
  background-color: #8b4513;
  border-color: #8b4513;
}

:deep(.el-button--primary:hover) {
  background-color: #a0522d;
  border-color: #a0522d;
}
</style>
