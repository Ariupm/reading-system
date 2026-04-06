<template>
  <div class="admin-layout">
    <!-- 顶部导航栏 -->
    <el-header class="admin-header">
      <div class="logo">
        <el-icon size="24"><Reading /></el-icon>
        <span class="logo-text">书香阁管理后台</span>
      </div>
      
      <div class="header-right">
        <el-dropdown>
          <span class="admin-info">
            <el-avatar :size="32" :src="adminInfo.avatar">
              {{ adminInfo.nickname?.charAt(0) || adminInfo.username?.charAt(0) }}
            </el-avatar>
            <span class="admin-name">{{ adminInfo.nickname || adminInfo.username }}</span>
            <el-icon class="el-icon--right"><arrow-down /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="goToProfile">
                <el-icon><User /></el-icon>个人中心
              </el-dropdown-item>
              <el-dropdown-item @click="logout">
                <el-icon><SwitchButton /></el-icon>退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>

    <el-container>
      <!-- 侧边菜单栏 -->
      <el-aside width="250px" class="admin-sidebar">
        <el-menu
          :default-active="activeMenu"
          class="admin-menu"
          @select="handleMenuSelect"
          background-color="#2c3e50"
          text-color="#ecf0f1"
          active-text-color="#f39c12"
          router
        >
          <el-menu-item index="/admin/dashboard">
            <el-icon><House /></el-icon>
            <span>仪表板</span>
          </el-menu-item>
          
          <el-sub-menu index="user-management">
            <template #title>
              <el-icon><User /></el-icon>
              <span>用户管理</span>
            </template>
            <el-menu-item index="/admin/users">用户列表</el-menu-item>
            <el-menu-item index="/admin/user-stats">用户统计</el-menu-item>
          </el-sub-menu>
          
          <el-sub-menu index="book-management">
            <template #title>
              <el-icon><Collection /></el-icon>
              <span>图书管理</span>
            </template>
            <el-menu-item index="/admin/books">图书列表</el-menu-item>
            <el-menu-item index="/admin/book-categories">分类管理</el-menu-item>
          </el-sub-menu>
          
          <el-sub-menu index="content-management">
            <template #title>
              <el-icon><ChatLineSquare /></el-icon>
              <span>内容管理</span>
            </template>
            <el-menu-item index="/admin/chapter-audit">章节审核</el-menu-item>
            <el-menu-item index="/admin/comments">评论审核</el-menu-item>
            <el-menu-item index="/admin/reports">举报处理</el-menu-item>
          </el-sub-menu>
          
          <el-sub-menu index="data-analysis">
            <template #title>
              <el-icon><DataAnalysis /></el-icon>
              <span>数据分析</span>
            </template>
            <el-menu-item index="/admin/stats">数据统计</el-menu-item>
            <el-menu-item index="/admin/data-reports">报表生成</el-menu-item>
          </el-sub-menu>
          
          <el-sub-menu index="system-settings">
            <template #title>
              <el-icon><Setting /></el-icon>
              <span>系统设置</span>
            </template>
            <el-menu-item index="/admin/settings">基础设置</el-menu-item>
            <el-menu-item index="/admin/announcements">公告管理</el-menu-item>
            <el-menu-item index="/admin/banners">轮播图管理</el-menu-item>
          </el-sub-menu>
        </el-menu>
      </el-aside>

      <!-- 主内容区域 -->
      <el-main class="admin-main">
        <div class="admin-content">
          <RouterView />
        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 响应式数据
const adminInfo = ref({
  username: 'admin',
  nickname: '管理员',
  avatar: ''
})

// 计算属性
const activeMenu = computed(() => {
  return route.path
})

// 方法
const handleMenuSelect = (index) => {
  console.log('菜单选择:', index)
}

const goToProfile = () => {
  router.push('/profile')
}

const logout = async () => {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '退出确认', {
      type: 'warning'
    })
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  } catch {
    // 用户取消操作
  }
}

onMounted(() => {
  // 检查用户权限
  if (userStore.userInfo?.role !== 'ADMIN') {
    ElMessage.error('您没有管理员权限')
    router.push('/')
  }
  
  console.log('管理后台已加载')
})
</script>

<style scoped>
.admin-layout {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.admin-header {
  background-color: #2c3e50;
  color: white;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
  z-index: 1000;
  flex-shrink: 0;
}

.admin-layout :deep(.el-container) {
  height: calc(100vh - 60px);
  overflow: hidden;
}

.logo {
  display: flex;
  align-items: center;
  font-size: 20px;
  font-weight: bold;
}

.logo-text {
  margin-left: 12px;
  color: #f39c12;
}

.header-right {
  display: flex;
  align-items: center;
}

.admin-info {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 6px;
  transition: background-color 0.3s ease;
}

.admin-info:hover {
  background-color: rgba(255, 255, 255, 0.1);
}

.admin-name {
  margin: 0 8px;
  color: #ecf0f1;
}

.admin-sidebar {
  background-color: #2c3e50;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.1);
  height: 100%;
  overflow: hidden;
}

.admin-menu {
  border-right: none;
  height: 100%;
  overflow-y: auto;
}

.admin-menu :deep(.el-sub-menu__title) {
  color: #ecf0f1 !important;
}

.admin-menu :deep(.el-sub-menu__title:hover) {
  background-color: #34495e !important;
}

.admin-menu :deep(.el-menu-item) {
  color: #bdc3c7;
}

.admin-menu :deep(.el-menu-item:hover) {
  background-color: #34495e;
  color: #ecf0f1;
}

.admin-menu :deep(.el-menu-item.is-active) {
  background-color: #34495e;
  color: #f39c12;
  border-left: 4px solid #f39c12;
}

.admin-main {
  background-color: #f5f5f5;
  padding: 0;
  overflow-y: auto;
}

.admin-content {
  padding: 20px;
  height: 100%;
}

/* 滚动条样式 */
.admin-sidebar::-webkit-scrollbar {
  width: 6px;
}

.admin-sidebar::-webkit-scrollbar-track {
  background: #2c3e50;
}

.admin-sidebar::-webkit-scrollbar-thumb {
  background: #34495e;
  border-radius: 3px;
}

.admin-sidebar::-webkit-scrollbar-thumb:hover {
  background: #3d566e;
}

/* 菜单滚动条样式 */
.admin-menu::-webkit-scrollbar {
  width: 6px;
}

.admin-menu::-webkit-scrollbar-track {
  background: #2c3e50;
}

.admin-menu::-webkit-scrollbar-thumb {
  background: #34495e;
  border-radius: 3px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .admin-header {
    padding: 0 15px;
  }
  
  .logo-text {
    display: none;
  }
  
  .admin-sidebar {
    width: 60px !important;
    overflow: hidden;
  }
  
  .admin-sidebar:hover {
    width: 250px !important;
    overflow-y: auto;
  }
  
  .admin-menu :deep(.el-menu-item span),
  .admin-menu :deep(.el-sub-menu__title span) {
    opacity: 0;
    transition: opacity 0.3s ease;
  }
  
  .admin-sidebar:hover .admin-menu :deep(.el-menu-item span),
  .admin-sidebar:hover .admin-menu :deep(.el-sub-menu__title span) {
    opacity: 1;
  }
}
</style>