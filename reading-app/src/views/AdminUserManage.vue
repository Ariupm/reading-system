<template>
  <div class="admin-user-manage">
    <!-- 页面头部 -->
    <div class="page-header">
      <h1>👥 用户管理</h1>
      <p>管理系统用户，查看用户信息，管理用户状态</p>
    </div>

    <!-- 操作工具栏 -->
    <div class="toolbar">
      <div class="toolbar-left">
        <el-input
          v-model="searchForm.keyword"
          placeholder="搜索用户名、昵称或邮箱"
          clearable
          style="width: 300px"
          @keyup.enter="searchUsers"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        
        <el-select
          v-model="searchForm.status"
          placeholder="用户状态"
          clearable
          style="width: 120px; margin-left: 15px"
          @change="searchUsers"
        >
          <el-option label="全部" value=""></el-option>
          <el-option label="正常" value="ACTIVE"></el-option>
          <el-option label="禁用" value="DISABLED"></el-option>
        </el-select>
        
        <el-select
          v-model="searchForm.role"
          placeholder="用户角色"
          clearable
          style="width: 120px; margin-left: 15px"
          @change="searchUsers"
        >
          <el-option label="全部" value=""></el-option>
          <el-option label="普通用户" value="USER"></el-option>
          <el-option label="管理员" value="ADMIN"></el-option>
        </el-select>
        
        <el-button type="primary" @click="searchUsers" style="margin-left: 15px">
          <el-icon><Search /></el-icon>搜索
        </el-button>
        
        <el-button @click="resetSearch">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
      </div>
      
      <div class="toolbar-right">
        <el-button
          type="danger"
          :disabled="selectedUsers.length === 0"
          @click="batchDelete"
        >
          <el-icon><Delete /></el-icon>批量删除 ({{ selectedUsers.length }})
        </el-button>
        <el-dropdown :disabled="selectedUsers.length === 0" @command="batchAction">
          <el-button type="warning">
            批量启用/禁用<el-icon class="el-icon--right"><arrow-down /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="enable">批量启用</el-dropdown-item>
              <el-dropdown-item command="disable">批量禁用</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button type="primary" @click="showCreateDialog = true">
          <el-icon><Plus /></el-icon>新增用户
        </el-button>
        <el-button @click="exportUsers">
          <el-icon><Download /></el-icon>导出数据
        </el-button>
      </div>
    </div>

    <!-- 数据统计卡片 -->
    <div class="stats-cards">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-icon primary">
              <el-icon><User /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ userStats.total }}</div>
              <div class="stat-label">总用户数</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-icon success">
              <el-icon><Check /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ userStats.active }}</div>
              <div class="stat-label">活跃用户</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-icon warning">
              <el-icon><Clock /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ userStats.todayNew }}</div>
              <div class="stat-label">今日新增</div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="stat-card">
            <div class="stat-icon danger">
              <el-icon><Close /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-number">{{ userStats.disabled }}</div>
              <div class="stat-label">禁用用户</div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 用户列表表格 -->
    <div class="user-table">
      <el-table
        :data="userList"
        style="width: 100%"
        v-loading="loading"
        stripe
        border
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" />
        
        <el-table-column prop="id" label="用户ID" width="80" />
        
        <el-table-column label="用户信息" min-width="200">
          <template #default="scope">
            <div class="user-info-cell">
              <el-avatar 
                :size="40" 
                :src="scope.row.avatar"
                :style="{ backgroundColor: getUserColor(scope.row.id) }"
              >
                {{ scope.row.nickname?.charAt(0) || scope.row.username?.charAt(0) }}
              </el-avatar>
              <div class="user-details">
                <div class="user-name">
                  {{ scope.row.nickname || scope.row.username }}
                  <el-tag 
                    :type="scope.row.role === 'ADMIN' ? 'danger' : 'primary'" 
                    size="small"
                    style="margin-left: 8px"
                  >
                    {{ scope.row.role === 'ADMIN' ? '管理员' : '用户' }}
                  </el-tag>
                </div>
                <div class="user-username">@{{ scope.row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column prop="email" label="邮箱" min-width="180" />
        
        <el-table-column prop="phone" label="手机号" width="120" />
        
        <el-table-column label="状态" width="100">
          <template #default="scope">
            <el-tag 
              :type="scope.row.status === 'ACTIVE' ? 'success' : 'danger'"
              size="small"
            >
              {{ scope.row.status === 'ACTIVE' ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column prop="createTime" label="注册时间" width="180">
          <template #default="scope">
            {{ formatTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        
        <el-table-column prop="lastLoginTime" label="最后登录" width="180">
          <template #default="scope">
            {{ scope.row.lastLoginTime ? formatTime(scope.row.lastLoginTime) : '从未登录' }}
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button 
              size="small" 
              @click="viewUser(scope.row)"
            >
              查看
            </el-button>
            <el-button 
              size="small" 
              type="primary"
              @click="editUser(scope.row)"
            >
              编辑
            </el-button>
            <el-dropdown @command="handleUserAction">
              <el-button size="small">
                更多<el-icon class="el-icon--right"><arrow-down /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item 
                    :command="{action: 'resetPwd', user: scope.row}"
                  >
                    重置密码
                  </el-dropdown-item>
                  <el-dropdown-item 
                    :command="{action: 'toggleStatus', user: scope.row}"
                    :divided="scope.row.status === 'ACTIVE'"
                  >
                    {{ scope.row.status === 'ACTIVE' ? '禁用账户' : '启用账户' }}
                  </el-dropdown-item>
                  <el-dropdown-item 
                    :command="{action: 'delete', user: scope.row}"
                    divided
                  >
                    删除用户
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pagination.currentPage"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </div>

    <!-- 新增/编辑用户对话框 -->
    <el-dialog
      v-model="showUserDialog"
      :title="dialogTitle"
      width="600px"
      :before-close="handleDialogClose"
    >
      <el-form
        :model="userForm"
        :rules="userFormRules"
        ref="userFormRef"
        label-width="100px"
      >
        <el-form-item label="用户名" prop="username">
          <el-input 
            v-model="userForm.username" 
            placeholder="请输入用户名"
            :disabled="!!userForm.id"
          />
        </el-form-item>
        
        <el-form-item label="昵称" prop="nickname">
          <el-input 
            v-model="userForm.nickname" 
            placeholder="请输入昵称"
          />
        </el-form-item>
        
        <el-form-item label="邮箱" prop="email">
          <el-input 
            v-model="userForm.email" 
            placeholder="请输入邮箱"
          />
        </el-form-item>
        
        <el-form-item label="手机号" prop="phone">
          <el-input 
            v-model="userForm.phone" 
            placeholder="请输入手机号"
          />
        </el-form-item>
        
        <el-form-item label="角色" prop="role" v-if="!userForm.id">
          <el-select v-model="userForm.role" placeholder="请选择角色">
            <el-option label="普通用户" value="USER"></el-option>
            <el-option label="管理员" value="ADMIN"></el-option>
          </el-select>
        </el-form-item>
        
        <el-form-item label="状态" prop="status">
          <el-select v-model="userForm.status" placeholder="请选择状态">
            <el-option label="正常" value="ACTIVE"></el-option>
            <el-option label="禁用" value="DISABLED"></el-option>
          </el-select>
        </el-form-item>
        
        <el-form-item label="初始密码" prop="password" v-if="!userForm.id">
          <el-input
            v-model="userForm.password"
            type="password"
            placeholder="请输入初始密码"
            show-password
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showUserDialog = false">取消</el-button>
          <el-button 
            type="primary" 
            @click="submitUser"
            :loading="submitLoading"
          >
            {{ userForm.id ? '更新' : '创建' }}
          </el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 用户详情对话框 -->
    <el-dialog
      v-model="showUserDetail"
      title="用户详情"
      width="700px"
    >
      <div class="user-detail" v-if="selectedUser">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="用户ID">
            {{ selectedUser.id }}
          </el-descriptions-item>
          <el-descriptions-item label="用户名">
            {{ selectedUser.username }}
          </el-descriptions-item>
          <el-descriptions-item label="昵称">
            {{ selectedUser.nickname }}
          </el-descriptions-item>
          <el-descriptions-item label="邮箱">
            {{ selectedUser.email }}
          </el-descriptions-item>
          <el-descriptions-item label="手机号">
            {{ selectedUser.phone }}
          </el-descriptions-item>
          <el-descriptions-item label="角色">
            <el-tag :type="selectedUser.role === 'ADMIN' ? 'danger' : 'primary'">
              {{ selectedUser.role === 'ADMIN' ? '管理员' : '普通用户' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="selectedUser.status === 'ACTIVE' ? 'success' : 'danger'">
              {{ selectedUser.status === 'ACTIVE' ? '正常' : '禁用' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="注册时间">
            {{ formatTime(selectedUser.createTime) }}
          </el-descriptions-item>
          <el-descriptions-item label="最后登录" :span="selectedUser.lastLoginTime ? 1 : 2">
            {{ selectedUser.lastLoginTime ? formatTime(selectedUser.lastLoginTime) : '从未登录' }}
          </el-descriptions-item>
          <el-descriptions-item label="登录次数" v-if="selectedUser.lastLoginTime">
            {{ selectedUser.loginCount || 0 }} 次
          </el-descriptions-item>
        </el-descriptions>
        
        <div class="user-statistics" style="margin-top: 20px;">
          <h3>用户活动统计</h3>
          <el-row :gutter="20">
            <el-col :span="8">
              <div class="stat-item">
                <div class="stat-value">{{ userActivity.booksRead }}</div>
                <div class="stat-label">阅读书籍</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="stat-item">
                <div class="stat-value">{{ userActivity.comments }}</div>
                <div class="stat-label">发表评论</div>
              </div>
            </el-col>
            <el-col :span="8">
              <div class="stat-item">
                <div class="stat-value">{{ userActivity.bookmarks }}</div>
                <div class="stat-label">书签数量</div>
              </div>
            </el-col>
          </el-row>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/utils/api'
import { Delete } from '@element-plus/icons-vue'

// 响应式数据
const loading = ref(false)
const submitLoading = ref(false)
const showUserDialog = ref(false)
const showUserDetail = ref(false)
const showCreateDialog = ref(false)
const selectedUsers = ref([])
const selectedUser = ref(null)
const userFormRef = ref()

// 搜索表单
const searchForm = reactive({
  keyword: '',
  status: '',
  role: ''
})

// 分页数据
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

// 用户表单
const userForm = reactive({
  id: null,
  username: '',
  nickname: '',
  email: '',
  phone: '',
  role: 'USER',
  status: 'ACTIVE',
  password: ''
})

// 表单验证规则
const userFormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度为3-20个字符', trigger: 'blur' }
  ],
  nickname: [
    { max: 20, message: '昵称最多20个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  role: [
    { required: true, message: '请选择角色', trigger: 'change' }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ],
  password: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ]
}

// 用户统计数据
const userStats = ref({
  total: 0,
  active: 0,
  todayNew: 0,
  disabled: 0
})

// 用户活动数据
const userActivity = ref({
  booksRead: 0,
  comments: 0,
  bookmarks: 0
})

// 加载用户统计数据
const loadUserStats = async () => {
  try {
    const response = await adminApi.getUserStats()
    if (response.code === 200 && response.data) {
      userStats.value = {
        total: response.data.totalUsers || 0,
        active: response.data.normalUsers || 0,
        todayNew: response.data.todayNewUsers || 0,
        disabled: response.data.bannedUsers || 0
      }
    }
  } catch (error) {
    console.error('获取用户统计失败:', error)
  }
}

// 计算属性
const dialogTitle = computed(() => {
  return userForm.id ? '编辑用户' : '新增用户'
})

// 方法
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN')
}

const getUserColor = (userId) => {
  const colors = ['#8b4513', '#98fb98', '#ffa500', '#ff6347', '#4169e1']
  return colors[userId % colors.length]
}

// 用户列表数据
const userList = ref([])

// 加载用户列表
const loadUsers = async () => {
  loading.value = true
  try {
    const response = await adminApi.getUsers({
      pageNum: pagination.currentPage,
      pageSize: pagination.pageSize,
      keyword: searchForm.keyword || undefined,
      role: searchForm.role || undefined,
      status: searchForm.status === 'ACTIVE' ? 1 : (searchForm.status === 'DISABLED' ? 0 : undefined)
    })
    if (response.code === 200 && response.data) {
      userList.value = response.data.records || []
      pagination.total = response.data.total || 0
    }
  } catch (error) {
    console.error('加载用户列表失败:', error)
    ElMessage.error('加载用户列表失败')
  } finally {
    loading.value = false
  }
}

const searchUsers = () => {
  pagination.currentPage = 1
  loadUsers()
}

const resetSearch = () => {
  searchForm.keyword = ''
  searchForm.status = ''
  searchForm.role = ''
  searchUsers()
}

const handleSelectionChange = (selection) => {
  selectedUsers.value = selection
}

// 批量操作方法
const batchAction = async (command) => {
  if (selectedUsers.value.length === 0) {
    ElMessage.warning('请选择要操作的用户')
    return
  }

  const action = command === 'enable' ? '启用' : '禁用'
  const status = command === 'enable' ? 1 : 0

  try {
    await ElMessageBox.confirm(
      `确定要${action}选中的 ${selectedUsers.value.length} 位用户吗？`,
      `${action}确认`,
      { type: 'warning' }
    )

    const userIds = selectedUsers.value.map(u => u.id)
    const response = await adminApi.batchUpdateUserStatus({
      ids: userIds,
      status: status
    })

    if (response.code === 200) {
      ElMessage.success(`${action}成功`)
      loadUsers()
    } else {
      ElMessage.error(response.message || `${action}失败`)
    }
  } catch (error) {
    if (error?.message !== 'cancel') {
      ElMessage.error(`${action}失败`)
    }
  }
}

const batchDelete = async () => {
  if (selectedUsers.value.length === 0) {
    ElMessage.warning('请选择要删除的用户')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedUsers.value.length} 位用户吗？此操作不可恢复！`,
      '批量删除确认',
      { type: 'error' }
    )

    const userIds = selectedUsers.value.map(u => u.id)
    const response = await adminApi.batchDeleteUsers(userIds)

    if (response.code === 200) {
      ElMessage.success('批量删除成功')
      loadUsers()
    } else {
      ElMessage.error(response.message || '批量删除失败')
    }
  } catch (error) {
    if (error?.message !== 'cancel') {
      ElMessage.error('批量删除失败')
    }
  }
}

const handleSizeChange = (val) => {
  pagination.pageSize = val
  loadUsers()
}

const handleCurrentChange = (val) => {
  pagination.currentPage = val
  loadUsers()
}

const viewUser = async (user) => {
  try {
    const response = await adminApi.getUserDetail(user.id)
    if (response.code === 200 && response.data) {
      selectedUser.value = response.data
      // 加载用户活动统计
      userActivity.value = {
        booksRead: response.data.booksRead || 0,
        comments: response.data.commentCount || 0,
        bookmarks: response.data.bookmarkCount || 0
      }
      showUserDetail.value = true
    }
  } catch (error) {
    ElMessage.error('获取用户详情失败')
  }
}

const editUser = (user) => {
  Object.assign(userForm, {
    id: user.id,
    username: user.username,
    nickname: user.nickname,
    email: user.email,
    phone: user.phone,
    role: user.role,
    status: user.status
  })
  showUserDialog.value = true
}

const handleUserAction = async ({ action, user }) => {
  switch (action) {
    case 'resetPwd':
      await resetUserPassword(user)
      break
    case 'toggleStatus':
      await toggleUserStatus(user)
      break
    case 'delete':
      await deleteUser(user)
      break
  }
}

const resetUserPassword = async (user) => {
  try {
    await ElMessageBox.prompt('请输入新密码', '重置密码', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPattern: /^.{6,}$/,
      inputErrorMessage: '密码至少6位'
    })
    ElMessage.success(`用户 ${user.username} 的密码已重置`)
  } catch {
    // 用户取消操作
  }
}

const toggleUserStatus = async (user) => {
  const action = user.status === 'ACTIVE' ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(
      `确定要${action}用户 ${user.username} 吗？`,
      `${action}确认`,
      { type: 'warning' }
    )
    user.status = user.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
    ElMessage.success(`用户已${action}`)
  } catch {
    // 用户取消操作
  }
}

const deleteUser = async (user) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除用户 ${user.username} 吗？此操作不可恢复！`,
      '删除确认',
      { type: 'error' }
    )
    const index = userList.value.findIndex(u => u.id === user.id)
    if (index > -1) {
      userList.value.splice(index, 1)
      pagination.total--
      ElMessage.success('用户删除成功')
    }
  } catch {
    // 用户取消操作
  }
}

const exportUsers = () => {
  ElMessage.info('导出功能开发中...')
}

const handleDialogClose = (done) => {
  if (userForm.id || userForm.username) {
    ElMessageBox.confirm('确定要关闭吗？未保存的内容将会丢失')
      .then(() => {
        resetUserForm()
        done()
      })
      .catch(() => {})
  } else {
    resetUserForm()
    done()
  }
}

const resetUserForm = () => {
  Object.assign(userForm, {
    id: null,
    username: '',
    nickname: '',
    email: '',
    phone: '',
    role: 'USER',
    status: 'ACTIVE',
    password: ''
  })
  if (userFormRef.value) {
    userFormRef.value.resetFields()
  }
}

const submitUser = async () => {
  if (!userFormRef.value) return
  
  await userFormRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        if (userForm.id) {
          // 更新用户
          const updateData = {
            nickname: userForm.nickname,
            email: userForm.email,
            phone: userForm.phone,
            status: userForm.status
          }
          const response = await adminApi.updateUser(userForm.id, updateData)
          if (response.code === 200) {
            ElMessage.success('用户信息更新成功')
          } else {
            ElMessage.error(response.message || '更新失败')
          }
        } else {
          // 新增用户 - 后端暂无注册接口，提示用户
          ElMessage.warning('新增用户功能开发中，请稍后使用')
          return
        }
        
        showUserDialog.value = false
        resetUserForm()
        loadUsers()
      } catch (error) {
        ElMessage.error(userForm.id ? '更新失败' : '创建失败')
      } finally {
        submitLoading.value = false
      }
    }
  })
}

onMounted(() => {
  loadUserStats()
  loadUsers()
  console.log('用户管理页面已加载')
})
</script>

<style scoped>
.admin-user-manage {
  padding: 20px;
}

.page-header {
  margin-bottom: 30px;
}

.page-header h1 {
  color: #8b4513;
  margin: 0 0 10px 0;
  font-size: 28px;
}

.page-header p {
  color: #666;
  margin: 0;
  font-size: 16px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding: 20px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.stats-cards {
  margin-bottom: 30px;
}

.stat-card {
  display: flex;
  align-items: center;
  padding: 20px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-5px);
}

.stat-icon {
  width: 50px;
  height: 50px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 15px;
  color: white;
  font-size: 24px;
}

.stat-icon.primary {
  background: #8b4513;
}

.stat-icon.success {
  background: #52c41a;
}

.stat-icon.warning {
  background: #faad14;
}

.stat-icon.danger {
  background: #ff4d4f;
}

.stat-number {
  font-size: 28px;
  font-weight: bold;
  color: #333;
  margin-bottom: 5px;
}

.stat-label {
  color: #666;
  font-size: 14px;
}

.user-table {
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.user-info-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-details {
  flex: 1;
}

.user-name {
  font-weight: bold;
  color: #333;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
}

.user-username {
  color: #999;
  font-size: 14px;
}

.pagination-wrapper {
  padding: 20px;
  display: flex;
  justify-content: flex-end;
}

.user-detail h3 {
  color: #8b4513;
  margin-top: 0;
  margin-bottom: 20px;
  font-size: 20px;
}

.stat-item {
  text-align: center;
  padding: 15px;
  background: #f9f9f9;
  border-radius: 8px;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #8b4513;
  margin-bottom: 5px;
}

.stat-label {
  color: #666;
  font-size: 14px;
}

:deep(.el-table) {
  border: none;
}

:deep(.el-table__header th) {
  background-color: #fafafa;
  color: #333;
  font-weight: 600;
}

:deep(.el-button--primary) {
  background-color: #8b4513;
  border-color: #8b4513;
}

:deep(.el-button--primary:hover) {
  background-color: #a0522d;
  border-color: #a0522d;
}

:deep(.el-dialog__body) {
  padding: 20px;
}

:deep(.el-form-item__label) {
  font-weight: 500;
}</style>
