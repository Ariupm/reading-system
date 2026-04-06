<template>
  <div class="creation-books">
    <div class="page-header">
      <h1>我的图书创作</h1>
      <el-button type="primary" @click="showUploadDialog = true">
        <el-icon><Plus /></el-icon> 新建图书
      </el-button>
    </div>

    <!-- 图书列表 -->
    <div class="books-list" v-loading="loading">
      <div
        v-for="book in books"
        :key="book.id"
        class="book-item"
        @click="goToEdit(book.id)"
      >
        <div class="book-cover">
          <img v-if="book.coverImage" :src="`/api/uploads/${book.coverImage}`" :alt="book.title">
          <div v-else class="cover-placeholder">
            <el-icon size="40"><Picture /></el-icon>
          </div>
        </div>
        <div class="book-info">
          <h3 class="book-title">{{ book.title }}</h3>
          <p class="book-author">{{ book.author }}</p>
          <div class="book-meta">
            <el-tag :type="getStatusType(book.status)" size="small">
              {{ getStatusText(book.status) }}
            </el-tag>
            <span class="chapter-count" v-if="book.chapterCount">{{ book.chapterCount }} 章</span>
            <span class="view-count">{{ book.viewCount || 0 }} 阅读</span>
          </div>
          <p class="book-description">{{ book.description || '暂无简介' }}</p>
          <p class="reject-reason" v-if="book.status === 2 && book.rejectReason">
            <el-icon><Warning /></el-icon> 驳回原因：{{ book.rejectReason }}
          </p>
        </div>
        <div class="book-actions">
          <el-button type="primary" size="small" @click.stop="goToEdit(book.id)">编辑</el-button>
          <el-button
            v-if="book.status === 0 || book.status === 2"
            type="success"
            size="small"
            @click.stop="submitForReview(book)"
          >
            提交审核
          </el-button>
        </div>
      </div>

      <el-empty v-if="!loading && books.length === 0" description="暂无创作图书，开始你的第一部作品吧！" />
    </div>

    <!-- 分页 -->
    <div class="pagination-wrapper" v-if="total > pageSize">
      <el-pagination
        v-model:current-page="currentPage"
        :page-size="pageSize"
        :total="total"
        layout="prev, pager, next"
        @current-change="loadBooks"
      />
    </div>

    <!-- 上传图书对话框 -->
    <el-dialog
      v-model="showUploadDialog"
      title="上传图书"
      width="600px"
      @closed="resetForm"
    >
      <el-form :model="uploadForm" label-width="100px" ref="formRef">
        <el-form-item label="书名" required>
          <el-input v-model="uploadForm.title" placeholder="请输入书名" />
        </el-form-item>
        <el-form-item label="作者" required>
          <el-input v-model="uploadForm.author" placeholder="请输入作者名" />
        </el-form-item>
        <el-form-item label="分类" required>
          <el-select v-model="uploadForm.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option
              v-for="category in categories"
              :key="category.id"
              :label="category.name"
              :value="category.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="简介">
          <el-input
            v-model="uploadForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入图书简介"
          />
        </el-form-item>
        <el-form-item label="封面图片">
          <el-upload
            ref="coverUploadRef"
            :auto-upload="false"
            :limit="1"
            :on-change="handleCoverChange"
            :on-remove="handleCoverRemove"
          >
            <el-button type="primary">选择封面</el-button>
            <template #tip>
              <div class="el-upload__tip">支持 jpg/png 格式，图片大小不超过 5MB</div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item label="图书文件" required>
          <el-upload
            ref="fileUploadRef"
            :auto-upload="false"
            :limit="1"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            accept=".txt,.doc,.docx"
          >
            <el-button type="primary">选择文件</el-button>
            <template #tip>
              <div class="el-upload__tip">支持 txt/doc/docx 格式，自动识别章节</div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showUploadDialog = false">取消</el-button>
        <el-button type="primary" @click="handleUpload" :loading="uploading">
          上传
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Picture, Warning } from '@element-plus/icons-vue'
import { bookApi } from '@/utils/api'

const router = useRouter()

const loading = ref(false)
const uploading = ref(false)
const books = ref([])
const categories = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const showUploadDialog = ref(false)
const formRef = ref(null)
const coverUploadRef = ref(null)
const fileUploadRef = ref(null)

const uploadForm = ref({
  title: '',
  author: '',
  categoryId: null,
  description: '',
  coverFile: null,
  bookFile: null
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
    case 1: return '已发布'
    case 2: return '已驳回'
    default: return '未知'
  }
}

const loadBooks = async () => {
  loading.value = true
  try {
    const response = await bookApi.getMyBooks({
      pageNum: currentPage.value,
      pageSize: pageSize.value
    })
    if (response.code === 200 && response.data) {
      books.value = response.data.records || []
      total.value = response.data.total || 0
    }
  } catch (error) {
    console.error('加载图书列表失败:', error)
    ElMessage.error('加载图书列表失败')
  } finally {
    loading.value = false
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

const handleCoverChange = (file) => {
  uploadForm.value.coverFile = file.raw
}

const handleCoverRemove = () => {
  uploadForm.value.coverFile = null
}

const handleFileChange = (file) => {
  uploadForm.value.bookFile = file.raw
}

const handleFileRemove = () => {
  uploadForm.value.bookFile = null
}

const handleUpload = async () => {
  if (!uploadForm.value.title || !uploadForm.value.author) {
    ElMessage.warning('请填写书名和作者')
    return
  }
  if (!uploadForm.value.categoryId) {
    ElMessage.warning('请选择分类')
    return
  }
  if (!uploadForm.value.bookFile) {
    ElMessage.warning('请选择图书文件')
    return
  }

  uploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', uploadForm.value.bookFile)
    formData.append('title', uploadForm.value.title)
    formData.append('author', uploadForm.value.author)
    formData.append('categoryId', uploadForm.value.categoryId)
    if (uploadForm.value.description) {
      formData.append('description', uploadForm.value.description)
    }
    if (uploadForm.value.coverFile) {
      formData.append('coverFile', uploadForm.value.coverFile)
    }

    const response = await bookApi.uploadBook(formData)
    if (response.code === 200) {
      ElMessage.success('上传成功，等待审核')
      showUploadDialog.value = false
      loadBooks()
    } else {
      ElMessage.error(response.message || '上传失败')
    }
  } catch (error) {
    console.error('上传失败:', error)
    ElMessage.error('上传失败：' + (error.response?.data?.message || error.message))
  } finally {
    uploading.value = false
  }
}

const resetForm = () => {
  uploadForm.value = {
    title: '',
    author: '',
    categoryId: null,
    description: '',
    coverFile: null,
    bookFile: null
  }
  if (coverUploadRef.value) {
    coverUploadRef.value.clearFiles()
  }
  if (fileUploadRef.value) {
    fileUploadRef.value.clearFiles()
  }
}

const submitForReview = async (book) => {
  try {
    const confirmResult = await ElMessageBox.confirm(
      `确认提交《${book.title}》进行审核吗？提交后管理员将审核您的作品。`,
      '提交审核',
      {
        confirmButtonText: '确认提交',
        cancelButtonText: '取消',
        type: 'info'
      }
    )

    if (confirmResult === 'confirm') {
      const response = await bookApi.submitAudit(book.id)
      if (response.code === 200) {
        ElMessage.success(response.message || '提交成功，等待管理员审核')
        loadBooks()
      } else {
        ElMessage.error(response.message || '提交失败')
      }
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('提交审核失败:', error)
      ElMessage.error('提交失败：' + (error.response?.data?.message || error.message))
    }
  }
}

const goToEdit = (bookId) => {
  router.push(`/creation/books/${bookId}/edit`)
}

onMounted(() => {
  loadBooks()
  loadCategories()
})
</script>

<style scoped>
.creation-books {
  max-width: 1200px;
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

.books-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.book-item {
  display: flex;
  background: white;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  transition: all 0.3s ease;
  padding: 20px;
}

.book-item:hover {
  transform: translateX(5px);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.15);
}

.book-cover {
  width: 100px;
  height: 140px;
  flex-shrink: 0;
  background: #f5f5f5;
  border-radius: 8px;
  overflow: hidden;
}

.book-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
}

.book-info {
  flex: 1;
  margin-left: 20px;
}

.book-title {
  font-size: 20px;
  color: #333;
  margin: 0 0 8px 0;
}

.book-author {
  font-size: 14px;
  color: #666;
  margin: 0 0 10px 0;
}

.book-meta {
  display: flex;
  gap: 15px;
  margin-bottom: 10px;
  align-items: center;
}

.chapter-count, .view-count {
  font-size: 13px;
  color: #999;
}

.book-description {
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.reject-reason {
  font-size: 13px;
  color: #f56c6c;
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 5px;
}

.book-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  justify-content: center;
}

.pagination-wrapper {
  display: flex;
  justify-content: center;
  margin-top: 30px;
}
</style>
