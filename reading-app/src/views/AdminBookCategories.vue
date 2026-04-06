<template>
  <div class="book-categories">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1>📚 分类管理</h1>
      <p>管理图书分类结构，支持多级分类</p>
      <el-button type="primary" @click="showAddDialog">
        <el-icon><Plus /></el-icon> 新增分类
      </el-button>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-cards">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-label">总分类数</div>
            <div class="stat-value">{{ stats.totalCategories }}</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-label">顶级分类</div>
            <div class="stat-value">{{ stats.topLevelCategories }}</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-label">子分类数</div>
            <div class="stat-value">{{ stats.subCategories }}</div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-label">有图书的分类</div>
            <div class="stat-value">{{ stats.categoriesWithBooks }}</div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 分类树形表格 -->
    <div class="table-container">
      <el-table
        :data="categoryTree"
        row-key="id"
        border
        stripe
        default-expand-all
        :tree-props="{ children: 'children' }"
      >
        <el-table-column prop="name" label="分类名称" min-width="200" />
        <el-table-column prop="description" label="描述" min-width="200" show-overflow-tooltip />
        <el-table-column prop="sortOrder" label="排序" width="80" align="center" />
        <el-table-column label="图书数量" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.bookCount > 0" type="success">{{ row.bookCount }} 本</el-tag>
            <span v-else>0</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.deleted === 0 ? 'success' : 'danger'">
              {{ row.deleted === 0 ? '正常' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.deleted === 0"
              size="small"
              @click="showEditDialog(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="row.deleted === 0 && row.bookCount > 0"
              size="small"
              type="warning"
              @click="showTransferDialog(row)"
            >
              转移图书
            </el-button>
            <el-button
              v-if="row.deleted === 0"
              size="small"
              type="danger"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
            <el-button
              v-if="row.deleted === 1"
              size="small"
              type="success"
              @click="handleRestore(row)"
            >
              恢复
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增/编辑分类对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑分类' : '新增分类'"
      width="500px"
      @close="resetForm"
    >
      <el-form ref="formRef" :model="categoryForm" :rules="rules" label-width="80px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="categoryForm.name" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input
            v-model="categoryForm.description"
            type="textarea"
            :rows="3"
            placeholder="请输入分类描述"
          />
        </el-form-item>
        <el-form-item label="父级分类" prop="parentId">
          <el-cascader
            v-model="categoryForm.parentId"
            :options="parentCategoryOptions"
            :props="{ value: 'id', label: 'name', children: 'children', checkStrictly: true, emitPath: false }"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="排序序号" prop="sortOrder">
          <el-input-number v-model="categoryForm.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitCategory" :loading="submitLoading">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 转移图书对话框 -->
    <el-dialog
      v-model="transferDialogVisible"
      :title="`转移 ${transferCategory?.name} 下的图书`"
      width="500px"
    >
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        class="mb-4"
      >
        该分类下有 <strong>{{ transferCategory?.bookCount }}</strong> 本图书，请选择目标分类进行转移
      </el-alert>
      <el-form label-width="100px">
        <el-form-item label="目标分类">
          <el-cascader
            v-model="transferTargetId"
            :options="parentCategoryOptions"
            :props="{ value: 'id', label: 'name', children: 'children', checkStrictly: true, emitPath: false }"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmTransfer" :loading="transferLoading">
          确定转移
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/utils/api'

// 分类树数据
const categoryTree = ref([])

// 统计数据
const stats = ref({
  totalCategories: 0,
  topLevelCategories: 0,
  subCategories: 0,
  categoriesWithBooks: 0
})

// 对话框状态
const dialogVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)

// 转移对话框
const transferDialogVisible = ref(false)
const transferLoading = ref(false)
const transferCategory = ref(null)
const transferTargetId = ref(null)

// 表单引用
const formRef = ref(null)

// 表单数据
const categoryForm = reactive({
  id: null,
  name: '',
  description: '',
  parentId: null,
  sortOrder: 0
})

// 表单验证规则
const rules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { max: 50, message: '分类名称不能超过 50 个字符', trigger: 'blur' }
  ]
}

// 父级分类选项（排除当前编辑的分类）
const parentCategoryOptions = computed(() => {
  const filterCategory = (categories) => {
    return categories
      .filter(cat => cat.id !== categoryForm.id)
      .map(cat => ({
        id: cat.id,
        name: cat.name,
        children: cat.children ? filterCategory(cat.children) : []
      }))
  }
  return filterCategory(categoryTree.value)
})

// 加载分类树
const loadCategoryTree = async () => {
  try {
    const res = await adminApi.getCategories()
    if (res.code === 200) {
      categoryTree.value = res.data || []
    }
  } catch (error) {
    console.error('加载分类树失败:', error)
    ElMessage.error('加载分类失败')
  }
}

// 加载统计数据
const loadStats = async () => {
  try {
    const res = await adminApi.getCategoryStats()
    if (res.code === 200 && res.data) {
      stats.value = res.data
    }
  } catch (error) {
    console.error('加载统计数据失败:', error)
  }
}

// 显示新增对话框
const showAddDialog = () => {
  isEdit.value = false
  dialogVisible.value = true
}

// 显示编辑对话框
const showEditDialog = (category) => {
  isEdit.value = true
  categoryForm.id = category.id
  categoryForm.name = category.name
  categoryForm.description = category.description || ''
  categoryForm.parentId = category.parentId || null
  categoryForm.sortOrder = category.sortOrder || 0
  dialogVisible.value = true
}

// 重置表单
const resetForm = () => {
  formRef.value?.resetFields()
  categoryForm.id = null
  categoryForm.name = ''
  categoryForm.description = ''
  categoryForm.parentId = null
  categoryForm.sortOrder = 0
}

// 提交分类
const submitCategory = async () => {
  try {
    await formRef.value.validate()
    submitLoading.value = true

    const res = isEdit.value
      ? await adminApi.updateCategory(categoryForm.id, {
          name: categoryForm.name,
          description: categoryForm.description,
          parentId: categoryForm.parentId,
          sortOrder: categoryForm.sortOrder
        })
      : await adminApi.createCategory({
          name: categoryForm.name,
          description: categoryForm.description,
          parentId: categoryForm.parentId,
          sortOrder: categoryForm.sortOrder
        })

    if (res.code === 200) {
      ElMessage.success(isEdit.value ? '更新成功' : '创建成功')
      dialogVisible.value = false
      loadCategoryTree()
      loadStats()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    if (error?.message !== 'validate error') {
      console.error('提交分类失败:', error)
      ElMessage.error('操作失败')
    }
  } finally {
    submitLoading.value = false
  }
}

// 显示转移对话框
const showTransferDialog = (category) => {
  transferCategory.value = category
  transferTargetId.value = null
  transferDialogVisible.value = true
}

// 确认转移图书
const confirmTransfer = async () => {
  if (!transferTargetId.value) {
    ElMessage.warning('请选择目标分类')
    return
  }

  try {
    transferLoading.value = true
    const res = await adminApi.transferBooks(transferCategory.value.id, transferTargetId.value)
    if (res.code === 200) {
      ElMessage.success('图书转移成功')
      transferDialogVisible.value = false
      loadCategoryTree()
      loadStats()
    } else {
      ElMessage.error(res.message || '转移失败')
    }
  } catch (error) {
    console.error('转移图书失败:', error)
    ElMessage.error('转移失败')
  } finally {
    transferLoading.value = false
  }
}

// 删除分类
const handleDelete = async (category) => {
  try {
    // 先检查是否有关联图书
    const hasBooksRes = await adminApi.hasBooks(category.id)

    if (hasBooksRes.data) {
      // 有关联图书，显示转移对话框
      showTransferDialog(category)
      return
    }

    // 没有图书，直接删除
    await ElMessageBox.confirm(
      `确定要删除分类"${category.name}"吗？`,
      '删除确认',
      { type: 'warning' }
    )

    const res = await adminApi.deleteCategory(category.id)
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadCategoryTree()
      loadStats()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    if (error?.message !== 'cancel') {
      console.error('删除分类失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

// 恢复分类
const handleRestore = async (category) => {
  try {
    const res = await adminApi.restoreCategory(category.id)
    if (res.code === 200) {
      ElMessage.success('恢复成功')
      loadCategoryTree()
      loadStats()
    } else {
      ElMessage.error(res.message || '恢复失败')
    }
  } catch (error) {
    console.error('恢复分类失败:', error)
    ElMessage.error('恢复失败')
  }
}

onMounted(() => {
  loadCategoryTree()
  loadStats()
})
</script>

<style scoped>
.book-categories {
  padding: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-header h1 {
  margin: 0;
  color: #8b4513;
  font-size: 24px;
}

.page-header p {
  margin: 5px 0 0 0;
  color: #666;
  font-size: 14px;
}

.stats-cards {
  margin-bottom: 20px;
}

.stat-card {
  background: white;
  padding: 20px;
  border-radius: 8px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  text-align: center;
}

.stat-label {
  color: #666;
  font-size: 14px;
  margin-bottom: 8px;
}

.stat-value {
  color: #8b4513;
  font-size: 28px;
  font-weight: bold;
}

.table-container {
  background: white;
  border-radius: 8px;
  padding: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.mb-4 {
  margin-bottom: 16px;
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
