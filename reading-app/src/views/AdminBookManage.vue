<template>
  <div class="book-manage">
    <div class="page-header">
      <h1>📚 图书资源管理</h1>
      <el-button type="primary" @click="showUploadDialog = true">
        <el-icon><Upload /></el-icon> 上传新书
      </el-button>
    </div>

    <!-- 搜索和筛选 -->
    <div class="search-bar">
      <el-input
        v-model="searchForm.keyword"
        placeholder="搜索书名或作者"
        style="width: 300px"
        clearable
        @keyup.enter="handleSearch"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <el-select v-model="searchForm.categoryId" placeholder="选择分类" clearable style="width: 150px">
        <el-option
          v-for="cat in categories"
          :key="cat.id"
          :label="cat.name"
          :value="cat.id"
        />
      </el-select>

      <el-select v-model="searchForm.status" placeholder="审核状态" clearable style="width: 120px">
        <el-option label="待审核" :value="0" />
        <el-option label="已发布" :value="1" />
        <el-option label="已下架" :value="2" />
      </el-select>

      <el-button type="primary" @click="handleSearch">搜索</el-button>
      <el-button @click="resetSearch">重置</el-button>
    </div>

    <!-- 图书列表 -->
    <div class="book-table">
      <el-table :data="bookList" v-loading="loading" border>
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="coverImage" label="封面" width="100">
          <template #default="{ row }">
            <el-image
              v-if="row.coverImage"
              :src="getCoverImageUrl(row.coverImage)"
              :preview-src-list="[getCoverImageUrl(row.coverImage)]"
              style="width: 60px; height: 80px; object-fit: cover"
              fit="cover"
            />
            <div v-else style="width: 60px; height: 80px; background: #f0f0f0; display: flex; align-items: center; justify-content: center; color: #999">
              无封面
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="书名" min-width="200" show-overflow-tooltip />
        <el-table-column prop="author" label="作者" width="120" />
        <el-table-column prop="categoryName" label="分类" width="120" />
        <el-table-column prop="fileType" label="格式" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.fileType === 'pdf' ? 'danger' : (row.fileType === 'epub' ? 'primary' : 'success')">
              {{ row.fileType?.toUpperCase() }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fileSize" label="文件大小" width="100">
          <template #default="{ row }">
            {{ formatFileSize(row.fileSize) }}
          </template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览" width="80" sortable />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : (row.status === 0 ? 'warning' : 'info')">
              {{ row.status === 1 ? '已发布' : (row.status === 0 ? '待审核' : '已下架') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rejectReason" label="驳回原因" min-width="150" show-overflow-tooltip />
        <el-table-column prop="createdTime" label="上传时间" width="180" />
        <el-table-column label="操作" width="350" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="viewBookDetail(row)">查看</el-button>
            <el-button link type="primary" @click="editBook(row)">编辑</el-button>
            <el-button
              v-if="row.status === 0"
              link
              type="success"
              @click="auditBook(row, 1)"
            >
              通过
            </el-button>
            <el-button
              v-if="row.status === 0"
              link
              type="danger"
              @click="showRejectDialog(row)"
            >
              驳回
            </el-button>
            <el-button
              link
              :type="row.status === 1 ? 'warning' : 'success'"
              @click="updateBookStatus(row, row.status === 1 ? 2 : 1)"
            >
              {{ row.status === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button link type="danger" @click="deleteBook(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 上传图书对话框 -->
    <el-dialog
      v-model="showUploadDialog"
      title="📤 上传新书"
      width="600px"
      @close="resetUploadForm"
    >
      <el-form :model="uploadForm" :rules="uploadRules" ref="uploadFormRef" label-width="100px">
        <el-form-item label="书名" prop="title">
          <el-input v-model="uploadForm.title" placeholder="请输入书名" />
        </el-form-item>

        <el-form-item label="作者" prop="author">
          <el-input v-model="uploadForm.author" placeholder="请输入作者" />
        </el-form-item>

        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="uploadForm.categoryId" placeholder="请选择分类" style="width: 100%">
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="简介" prop="description">
          <el-input
            v-model="uploadForm.description"
            type="textarea"
            :rows="4"
            placeholder="请输入图书简介"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="封面图片" prop="coverFile">
          <el-upload
            ref="coverUploadRef"
            :auto-upload="false"
            :limit="1"
            :on-change="handleCoverChange"
            accept="image/*"
          >
            <template #trigger>
              <el-button>选择封面</el-button>
            </template>
            <div v-if="uploadForm.coverFile" style="margin-top: 10px">
              <el-image
                :src="coverPreviewUrl"
                style="width: 100px; height: 140px; object-fit: cover"
                fit="cover"
              />
            </div>
          </el-upload>
        </el-form-item>

        <el-form-item label="图书文件" prop="bookFile">
          <el-upload
            ref="bookUploadRef"
            :auto-upload="false"
            :limit="1"
            :on-change="handleBookChange"
            accept=".txt,.pdf,.epub,.doc,.docx"
          >
            <template #trigger>
              <el-button>选择文件</el-button>
            </template>
            <div v-if="uploadForm.bookFile" style="margin-top: 10px; color: #666">
              已选择：{{ uploadForm.bookFile.name }} ({{ formatFileSize(uploadForm.bookFile.size) }})
            </div>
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

    <!-- 编辑图书对话框 -->
    <el-dialog
      v-model="showEditDialog"
      title="✏️ 编辑图书信息"
      width="600px"
    >
      <el-form :model="editForm" :rules="uploadRules" ref="editFormRef" label-width="100px">
        <el-form-item label="书名" prop="title">
          <el-input v-model="editForm.title" />
        </el-form-item>

        <el-form-item label="作者" prop="author">
          <el-input v-model="editForm.author" />
        </el-form-item>

        <el-form-item label="分类" prop="categoryId">
          <el-select v-model="editForm.categoryId" style="width: 100%">
            <el-option
              v-for="cat in categories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="简介" prop="description">
          <el-input
            v-model="editForm.description"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="封面图片" prop="coverFile">
          <div v-if="editForm.coverImage" class="current-cover">
            <p>当前封面：</p>
            <el-image
              :src="getCoverImageUrl(editForm.coverImage)"
              fit="cover"
              style="width: 100px; height: 140px"
            />
          </div>
          <el-upload
            ref="editCoverUploadRef"
            :auto-upload="false"
            :limit="1"
            :on-change="handleEditCoverChange"
            accept="image/*"
          >
            <template #trigger>
              <el-button>更换封面</el-button>
            </template>
            <div v-if="editForm.coverFile" style="margin-top: 10px">
              <el-image
                :src="editCoverPreviewUrl"
                style="width: 100px; height: 140px; object-fit: cover"
                fit="cover"
              />
            </div>
          </el-upload>
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-select v-model="editForm.status" style="width: 100%">
            <el-option label="待审核" :value="0" />
            <el-option label="已发布" :value="1" />
            <el-option label="已下架" :value="2" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="showEditDialog = false">取消</el-button>
        <el-button type="primary" @click="handleUpdate">保存</el-button>
      </template>
    </el-dialog>

    <!-- 驳回对话框 -->
    <el-dialog
      v-model="showRejectDialogVisible"
      title="驳回图书"
      width="500px"
    >
      <el-form :model="rejectForm" label-width="80px">
        <el-form-item label="驳回原因" required>
          <el-input
            v-model="rejectForm.reason"
            type="textarea"
            :rows="4"
            placeholder="请输入驳回原因"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRejectDialogVisible = false">取消</el-button>
        <el-button type="danger" @click="confirmReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <!-- 图书详情对话框 -->
    <el-dialog
      v-model="showDetailDialog"
      title="📖 图书详情"
      width="700px"
    >
      <el-descriptions :column="2" border v-if="currentBook">
        <el-descriptions-item label="ID">{{ currentBook.id }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="currentBook.status === 1 ? 'success' : (currentBook.status === 0 ? 'warning' : 'info')">
            {{ currentBook.status === 1 ? '已发布' : (currentBook.status === 0 ? '待审核' : '已下架') }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="书名">{{ currentBook.title }}</el-descriptions-item>
        <el-descriptions-item label="作者">{{ currentBook.author }}</el-descriptions-item>
        <el-descriptions-item label="分类">{{ currentBook.categoryName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="文件格式">{{ currentBook.fileType?.toUpperCase() || '-' }}</el-descriptions-item>
        <el-descriptions-item label="文件大小">{{ formatFileSize(currentBook.fileSize) }}</el-descriptions-item>
        <el-descriptions-item label="上传时间">{{ currentBook.createdTime }}</el-descriptions-item>
        <el-descriptions-item label="浏览次数">{{ currentBook.viewCount }}</el-descriptions-item>
        <el-descriptions-item label="下载次数">{{ currentBook.downloadCount }}</el-descriptions-item>
        <el-descriptions-item label="评分" :span="2">
          <el-rate v-model="currentBook.rating" disabled />
          {{ currentBook.rating }} ({{ currentBook.ratingCount }}人评分)
        </el-descriptions-item>
        <el-descriptions-item label="简介" :span="2">
          {{ currentBook.description || '无' }}
        </el-descriptions-item>
      </el-descriptions>

      <template #footer>
        <el-button @click="showDetailDialog = false">关闭</el-button>
        <el-button type="primary" @click="downloadBook(currentBook)">下载图书</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookApi, bookshelfApi, adminApi } from '@/utils/api'
import api from '@/utils/api'

// 响应式数据
const loading = ref(false)
const uploading = ref(false)
const showUploadDialog = ref(false)
const showEditDialog = ref(false)
const showDetailDialog = ref(false)
const currentBook = ref(null)

// 分类列表
const categories = ref([])

// 图书列表
const bookList = ref([])

// 分页
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 搜索表单
const searchForm = reactive({
  keyword: '',
  categoryId: null,
  status: null
})

// 上传表单
const uploadForm = reactive({
  title: '',
  author: '',
  categoryId: null,
  description: '',
  coverFile: null,
  bookFile: null
})

const uploadRules = {
  title: [{ required: true, message: '请输入书名', trigger: 'blur' }],
  author: [{ required: true, message: '请输入作者', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }]
}

// 编辑表单
const editForm = reactive({
  id: null,
  title: '',
  author: '',
  categoryId: null,
  description: '',
  coverImage: '',
  coverFile: null,
  status: 1
})

// 驳回相关
const showRejectDialogVisible = ref(false)
const selectedBook = ref(null)
const rejectForm = reactive({
  reason: ''
})

// 封面预览
const coverPreviewUrl = ref('')
const editCoverPreviewUrl = ref('')

// 表单引用
const uploadFormRef = ref(null)
const editFormRef = ref(null)
const coverUploadRef = ref(null)
const bookUploadRef = ref(null)
const editCoverUploadRef = ref(null)

// 加载分类列表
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

// 加载图书列表
const loadBookList = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      ...searchForm
    }
    const response = await adminApi.getBooks(params)
    if (response.code === 200 && response.data) {
      bookList.value = response.data.records
      pagination.total = response.data.total
    }
  } catch (error) {
    console.error('加载图书列表失败:', error)
    ElMessage.error('加载图书列表失败')
  } finally {
    loading.value = false
  }
}

// 搜索
const handleSearch = () => {
  pagination.pageNum = 1
  loadBookList()
}

// 重置搜索
const resetSearch = () => {
  searchForm.keyword = ''
  searchForm.categoryId = null
  searchForm.status = null
  pagination.pageNum = 1
  loadBookList()
}

// 分页变化
const handleSizeChange = () => {
  loadBookList()
}

const handleCurrentChange = () => {
  loadBookList()
}

// 封面文件变化
const handleCoverChange = (file) => {
  uploadForm.coverFile = file.raw
  coverPreviewUrl.value = URL.createObjectURL(file.raw)
}

// 图书文件变化
const handleBookChange = (file) => {
  uploadForm.bookFile = file.raw
}

// 上传图书
const handleUpload = async () => {
  if (!uploadFormRef.value) return

  await uploadFormRef.value.validate(async (valid) => {
    if (!valid) return

    if (!uploadForm.bookFile) {
      ElMessage.warning('请选择图书文件')
      return
    }

    uploading.value = true
    try {
      const formData = new FormData()
      formData.append('file', uploadForm.bookFile)
      formData.append('title', uploadForm.title)
      formData.append('author', uploadForm.author)
      formData.append('categoryId', uploadForm.categoryId)
      formData.append('description', uploadForm.description)

      if (uploadForm.coverFile) {
        formData.append('coverFile', uploadForm.coverFile)
      }

      // 使用图书上传接口
      const response = await bookApi.uploadBook(formData)
      if (response.code === 200) {
        ElMessage.success('图书上传成功，等待审核')
        showUploadDialog.value = false
        loadBookList()
      } else {
        ElMessage.error(response.message || '上传失败')
      }
    } catch (error) {
      console.error('上传失败:', error)
      ElMessage.error('上传失败：' + error.message)
    } finally {
      uploading.value = false
    }
  })
}

// 重置上传表单
const resetUploadForm = () => {
  uploadForm.title = ''
  uploadForm.author = ''
  uploadForm.categoryId = null
  uploadForm.description = ''
  uploadForm.coverFile = null
  uploadForm.bookFile = null
  coverPreviewUrl.value = ''
  if (uploadFormRef.value) {
    uploadFormRef.value.clearValidate()
  }
  if (coverUploadRef.value) {
    coverUploadRef.value.clearFiles()
  }
  if (bookUploadRef.value) {
    bookUploadRef.value.clearFiles()
  }
}

// 查看图书详情
const viewBookDetail = async (row) => {
  try {
    const response = await adminApi.getBookDetail(row.id)
    if (response.code === 200 && response.data) {
      currentBook.value = response.data
      showDetailDialog.value = true
    }
  } catch (error) {
    ElMessage.error('获取图书详情失败')
  }
}

// 编辑图书
const editBook = (row) => {
  editForm.id = row.id
  editForm.title = row.title
  editForm.author = row.author
  editForm.categoryId = row.categoryId
  editForm.description = row.description
  editForm.coverImage = row.coverImage
  editForm.coverFile = null
  editForm.status = row.status
  editCoverPreviewUrl.value = ''
  if (editCoverUploadRef.value) {
    editCoverUploadRef.value.clearFiles()
  }
  showEditDialog.value = true
}

// 处理编辑封面变化
const handleEditCoverChange = (file) => {
  editForm.coverFile = file.raw
  editCoverPreviewUrl.value = URL.createObjectURL(file.raw)
}

// 更新图书
const handleUpdate = async () => {
  if (!editFormRef.value) return

  await editFormRef.value.validate(async (valid) => {
    if (!valid) return

    try {
      // 如果有新封面文件，使用 FormData 上传
      if (editForm.coverFile) {
        const formData = new FormData()
        formData.append('coverFile', editForm.coverFile)
        formData.append('title', editForm.title)
        formData.append('author', editForm.author)
        formData.append('categoryId', editForm.categoryId)
        formData.append('description', editForm.description)
        formData.append('status', editForm.status)

        const response = await api.put(`/admin/books/${editForm.id}/with-cover`, formData, {
          headers: {
            'Content-Type': 'multipart/form-data'
          }
        })

        if (response.code === 200) {
          ElMessage.success('更新成功')
          showEditDialog.value = false
          loadBookList()
        } else {
          ElMessage.error(response.message || '更新失败')
        }
      } else {
        // 没有新封面，使用普通 JSON 请求
        const response = await adminApi.updateBook(editForm.id, editForm)
        if (response.code === 200) {
          ElMessage.success('更新成功')
          showEditDialog.value = false
          loadBookList()
        } else {
          ElMessage.error(response.message || '更新失败')
        }
      }
    } catch (error) {
      console.error('更新失败:', error)
      ElMessage.error('更新失败')
    }
  })
}

// 更新图书状态
const updateBookStatus = async (row, newStatus) => {
  try {
    const response = await adminApi.updateBookStatus(row.id, newStatus)
    if (response.code === 200) {
      ElMessage.success('状态更新成功')
      loadBookList()
    } else {
      ElMessage.error(response.message || '更新失败')
    }
  } catch (error) {
    ElMessage.error('更新失败')
  }
}

// 删除图书
const deleteBook = (row) => {
  ElMessageBox.confirm(`确定要删除图书《${row.title}》吗？`, '确认删除', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      const response = await adminApi.deleteBook(row.id)
      if (response.code === 200) {
        ElMessage.success('删除成功')
        loadBookList()
      } else {
        ElMessage.error(response.message || '删除失败')
      }
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

// 显示驳回对话框
const showRejectDialog = (row) => {
  selectedBook.value = row
  rejectForm.reason = ''
  showRejectDialogVisible.value = true
}

// 确认驳回
const confirmReject = async () => {
  if (!rejectForm.reason.trim()) {
    ElMessage.warning('请输入驳回原因')
    return
  }

  try {
    const response = await adminApi.auditBook(selectedBook.value.id, 2, rejectForm.reason)
    if (response.code === 200) {
      ElMessage.success('已驳回')
      showRejectDialogVisible.value = false
      loadBookList()
    } else {
      ElMessage.error(response.message || '驳回失败')
    }
  } catch (error) {
    ElMessage.error('驳回失败')
  }
}

// 审核图书
const auditBook = async (row, status) => {
  const actionText = status === 1 ? '通过' : '驳回'
  ElMessageBox.confirm(`确定要${actionText}图书《${row.title}》吗？`, '确认审核', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info'
  }).then(async () => {
    try {
      const response = await adminApi.auditBook(row.id, status, '')
      if (response.code === 200) {
        ElMessage.success('操作成功')
        loadBookList()
      } else {
        ElMessage.error(response.message || '操作失败')
      }
    } catch (error) {
      ElMessage.error('操作失败')
    }
  }).catch(() => {})
}

// 下载图书
const downloadBook = (row) => {
  window.open(`/api/book/download/${row.id}`, '_blank')
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '-'
  const kb = bytes / 1024
  if (kb < 1024) return `${kb.toFixed(1)} KB`
  const mb = kb / 1024
  return `${mb.toFixed(2)} MB`
}

// 获取封面图片完整 URL
const getCoverImageUrl = (fileName) => {
  if (!fileName) return ''
  // 后端静态资源映射：/api/uploads/** -> file:./uploads/
  return `/api/uploads/${fileName}`
}

onMounted(() => {
  loadCategories()
  loadBookList()
})
</script>

<style scoped>
.book-manage {
  padding: 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.page-header h1 {
  color: #8b4513;
  margin: 0;
  font-size: 24px;
}

.current-cover {
  margin-bottom: 10px;
}

.current-cover p {
  margin: 0 0 8px 0;
  color: #666;
  font-size: 14px;
}

.search-bar {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.book-table {
  background: white;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
}

.pagination-bar {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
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
