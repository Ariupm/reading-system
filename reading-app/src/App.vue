<script setup>
import { RouterView, useRoute } from 'vue-router'
import { ref, onMounted, computed } from 'vue'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()

const activeIndex = ref('1')
const isCollapse = ref(false)
const searchKeyword = ref('')

// 判断是否是管理后台页面
const isAdminPage = computed(() => {
  return route.path.startsWith('/admin')
})

const handleSelect = (key, keyPath) => {
  console.log(key, keyPath)
  switch(key) {
    case '1':
      router.push('/')
      break
    case '2':
      router.push('/bookshelf')
      break
    case '3':
      router.push('/search')
      break
    case '4':
      router.push('/creation')
      break
    case '5':
      router.push('/notes/square')
      break
    case '6':
      router.push('/comments')
      break
    case '7':
      router.push('/profile')
      break
  }
}

const handleSearch = () => {
  if (searchKeyword.value.trim()) {
    router.push({ path: '/search', query: { keyword: searchKeyword.value.trim() } })
  }
}

const handleLogout = () => {
  userStore.logout()
  router.push('/login')
}

// 初始化用户状态
onMounted(() => {
  userStore.initUserState()
})
</script>

<template>
  <!-- 管理后台页面不显示主布局 -->
  <template v-if="!isAdminPage">
    <div class="app-container">
      <!-- 顶部导航栏 -->
      <el-header class="header">
        <div class="logo">
          <el-icon><Reading /></el-icon>
          <span class="logo-text">书香阁</span>
        </div>
        <div class="nav-center">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索图书..."
            style="width: 300px"
            clearable
            @keyup.enter="handleSearch"
            @click="handleSearch"
          >
            <template #suffix>
              <el-icon @click="handleSearch" style="cursor: pointer"><Search /></el-icon>
            </template>
          </el-input>
        </div>
        <div class="user-info">
          <template v-if="userStore.isLogin">
            <el-dropdown>
              <span class="el-dropdown-link">
                <el-avatar :size="32" :src="userStore.userInfo?.avatar || ''">
                  {{ userStore.userInfo?.nickname?.charAt(0) || 'U' }}
                </el-avatar>
                <span class="username">{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</span>
                <el-icon class="el-icon--right">
                  <arrow-down />
                </el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="router.push('/profile')">个人中心</el-dropdown-item>
                  <el-dropdown-item @click="router.push('/bookshelf')">我的书架</el-dropdown-item>
                  <el-dropdown-item
                    v-if="userStore.userInfo?.role === 'ADMIN'"
                    @click="router.push('/admin/dashboard')"
                  >
                    管理后台
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button type="primary" @click="router.push('/login')">登录</el-button>
          </template>
        </div>
      </el-header>

      <el-container>
        <!-- 左侧导航菜单 -->
        <el-aside width="200px" class="sidebar">
          <el-menu
            :default-active="activeIndex"
            class="el-menu-vertical-demo"
            @select="handleSelect"
            :collapse="isCollapse"
          >
            <el-menu-item index="1">
              <el-icon><House /></el-icon>
              <span>首页</span>
            </el-menu-item>
            <el-menu-item index="2">
              <el-icon><Collection /></el-icon>
              <span>我的书架</span>
            </el-menu-item>
            <el-menu-item index="3">
              <el-icon><Search /></el-icon>
              <span>图书检索</span>
            </el-menu-item>
            <el-menu-item index="4">
              <el-icon><Edit /></el-icon>
              <span>创作中心</span>
            </el-menu-item>
            <el-menu-item index="5">
              <el-icon><Reading /></el-icon>
              <span>心情广场</span>
            </el-menu-item>
            <el-menu-item index="6">
              <el-icon><ChatLineSquare /></el-icon>
              <span>评论互动</span>
            </el-menu-item>
            <el-menu-item index="7">
              <el-icon><User /></el-icon>
              <span>个人中心</span>
            </el-menu-item>
          </el-menu>
        </el-aside>

        <!-- 主内容区域 -->
        <el-main class="main-content">
          <RouterView />
        </el-main>
      </el-container>
    </div>
  </template>
  <!-- 管理后台页面直接渲染 -->
  <template v-else>
    <RouterView />
  </template>
</template>

<style scoped>
.app-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  background-color: #f5f5dc;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  padding: 0 20px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.logo {
  display: flex;
  align-items: center;
  font-size: 20px;
  font-weight: bold;
  color: #8b4513;
}

.logo-text {
  margin-left: 8px;
}

.nav-center {
  flex: 1;
  display: flex;
  justify-content: center;
}

.user-info {
  display: flex;
  align-items: center;
}

.username {
  margin: 0 8px;
  color: #666;
}

.sidebar {
  background-color: #fafafa;
  border-right: 1px solid #e6e6e6;
  height: calc(100vh - 60px);
}

.main-content {
  background-color: #ffffff;
  padding: 20px;
  overflow-y: auto;
}

.el-menu {
  border-right: none;
}

.el-menu-item {
  height: 50px;
  line-height: 50px;
}

.el-menu-item:hover {
  background-color: #f0f9ff;
}

.el-menu-item.is-active {
  background-color: #e6f7ff;
  color: #1890ff;
}
</style>
