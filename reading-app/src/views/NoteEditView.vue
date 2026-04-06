<template>
  <div class="note-edit">
    <div class="page-header">
      <h1>{{ isEditMode ? '编辑笔记' : '写笔记' }}</h1>
      <div class="header-actions">
        <el-button @click="saveDraft">保存草稿</el-button>
        <el-button type="primary" @click="submitNote">发布笔记</el-button>
      </div>
    </div>

    <div class="form-container">
      <el-form :model="noteForm" label-width="80px">
        <el-form-item label="标题">
          <el-input
            v-model="noteForm.title"
            placeholder="请输入笔记标题"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="标签">
          <el-input
            v-model="noteForm.tags"
            placeholder="请输入标签，多个标签用逗号分隔"
            maxlength="50"
          />
        </el-form-item>

        <el-form-item label="可见性">
          <el-radio-group v-model="noteForm.isPublic">
            <el-radio :label="1">公开</el-radio>
            <el-radio :label="0">私密</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="内容" required>
          <el-input
            v-model="noteForm.content"
            type="textarea"
            :rows="20"
            placeholder="写下你的心情笔记..."
            maxlength="10000"
            show-word-limit
          />
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { noteApi } from '@/utils/api'

const route = useRoute()
const router = useRouter()

const isEditMode = ref(false)
const noteId = ref(null)

const noteForm = reactive({
  title: '',
  content: '',
  tags: '',
  isPublic: 1,
  status: 1 // 1: 已发布，0: 草稿
})

// 加载笔记数据
const loadNote = async (id) => {
  try {
    const response = await noteApi.getDetail(id)
    if (response.code === 200 && response.data) {
      const note = response.data
      noteForm.title = note.title || ''
      noteForm.content = note.content || ''
      noteForm.tags = note.tags || ''
      noteForm.isPublic = note.isPublic !== undefined ? note.isPublic : 1
      noteForm.status = note.status !== undefined ? note.status : 1
    }
  } catch (error) {
    console.error('加载笔记失败:', error)
    ElMessage.error('加载笔记失败')
  }
}

// 保存草稿
const saveDraft = async () => {
  if (!noteForm.content.trim()) {
    ElMessage.warning('请输入笔记内容')
    return
  }

  try {
    const data = {
      title: noteForm.title,
      content: noteForm.content,
      tags: noteForm.tags,
      isPublic: noteForm.isPublic,
      status: 0 // 草稿状态
    }

    let response
    if (isEditMode.value) {
      response = await noteApi.update(noteId.value, data)
    } else {
      response = await noteApi.create(data)
    }

    if (response.code === 200) {
      ElMessage.success('草稿保存成功')
      if (!isEditMode.value && response.data?.id) {
        router.push(`/creation/notes/${response.data.id}/edit`)
      }
    }
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('保存失败')
  }
}

// 发布笔记
const submitNote = async () => {
  if (!noteForm.content.trim()) {
    ElMessage.warning('请输入笔记内容')
    return
  }

  try {
    const data = {
      title: noteForm.title,
      content: noteForm.content,
      tags: noteForm.tags,
      isPublic: noteForm.isPublic,
      status: 1 // 已发布状态
    }

    let response
    if (isEditMode.value) {
      response = await noteApi.update(noteId.value, data)
    } else {
      response = await noteApi.create(data)
    }

    if (response.code === 200) {
      ElMessage.success(isEditMode.value ? '更新成功' : '发布成功')
      router.push('/creation/notes')
    }
  } catch (error) {
    console.error('发布失败:', error)
    ElMessage.error('发布失败')
  }
}

onMounted(() => {
  // 检查是否是编辑模式
  if (route.params.id) {
    isEditMode.value = true
    noteId.value = route.params.id
    loadNote(noteId.value)
  }
})
</script>

<style scoped>
.note-edit {
  max-width: 900px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.page-header h1 {
  font-size: 24px;
  color: #333;
  margin: 0;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.form-container {
  background: white;
  padding: 30px;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

:deep(.el-form-item) {
  margin-bottom: 25px;
}

:deep(.el-textarea__inner) {
  font-size: 15px;
  line-height: 1.8;
}
</style>
