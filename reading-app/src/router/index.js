import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { requiresGuest: true }
    },
    {
      path: '/about',
      name: 'about',
      component: () => import('../views/AboutView.vue')
    },
    {
      path: '/bookshelf',
      name: 'bookshelf',
      component: () => import('../views/BookshelfView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/search',
      name: 'search',
      component: () => import('../views/SearchView.vue')
    },
    {
      path: '/book/:id',
      name: 'bookDetail',
      component: () => import('../views/BookDetailView.vue')
    },
    {
      path: '/category/:id',
      name: 'category',
      component: () => import('../views/CategoryView.vue')
    },
    {
      path: '/reader/:id',
      name: 'reader',
      component: () => import('../views/ReaderView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/comments',
      name: 'comments',
      component: () => import('../views/CommentsView.vue')
    },
    {
      path: '/profile',
      name: 'profile',
      component: () => import('../views/ProfileView.vue'),
      meta: { requiresAuth: true }
    },
    // 心情广场
    {
      path: '/notes/square',
      name: 'notesSquare',
      component: () => import('../views/NotesSquareView.vue')
    },
    // 笔记详情
    {
      path: '/notes/:id',
      name: 'noteDetail',
      component: () => import('../views/NoteDetailView.vue')
    },
    // 创作中心
    {
      path: '/creation',
      name: 'creation',
      component: () => import('../views/CreationCenterView.vue'),
      meta: { requiresAuth: true }
    },
    // 图书创作列表
    {
      path: '/creation/books',
      name: 'creationBooks',
      component: () => import('../views/CreationBooksView.vue'),
      meta: { requiresAuth: true }
    },
    // 心情笔记列表
    {
      path: '/creation/notes',
      name: 'creationNotes',
      component: () => import('../views/CreationNotesView.vue'),
      meta: { requiresAuth: true }
    },
    // 心情笔记编辑/创建
    {
      path: '/creation/notes/:id/edit',
      name: 'noteEdit',
      component: () => import('../views/NoteEditView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/creation/notes/new',
      name: 'noteCreate',
      component: () => import('../views/NoteEditView.vue'),
      meta: { requiresAuth: true }
    },
    // 图书章节编辑
    {
      path: '/creation/books/:id/edit',
      name: 'bookChapterEdit',
      component: () => import('../views/ChapterEditView.vue'),
      meta: { requiresAuth: true }
    },
    // 管理后台独立页面 - 不嵌套在 App.vue 布局中
    {
      path: '/admin',
      name: 'admin',
      component: () => import('../views/AdminView.vue'),
      meta: { requiresAuth: true, requiresAdmin: true },
      redirect: '/admin/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'adminDashboard',
          component: () => import('../views/AdminDashboard.vue')
        },
        {
          path: 'users',
          name: 'adminUsers',
          component: () => import('../views/AdminUserManage.vue')
        },
        {
          path: 'book-categories',
          name: 'adminBookCategories',
          component: () => import('../views/AdminBookCategories.vue')
        },
        {
          path: 'books',
          name: 'adminBooks',
          component: () => import('../views/AdminBookManage.vue')
        },
        {
          path: 'chapter-audit',
          name: 'adminChapterAudit',
          component: () => import('../views/AdminChapterAudit.vue')
        },
        {
          path: 'reports',
          name: 'adminReports',
          component: () => import('../views/AdminReports.vue')
        },
        {
          path: 'data-reports',
          name: 'adminDataReports',
          component: () => import('../views/AdminDataReports.vue')
        },
        {
          path: 'announcements',
          name: 'adminAnnouncements',
          component: () => import('../views/AdminAnnouncements.vue')
        }
      ]
    }
  ],
})

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  const userInfo = localStorage.getItem('userInfo')
  const userRole = userInfo ? JSON.parse(userInfo).role : null

  // 如果访问需要登录的页面但未登录，跳转到登录页
  if (to.meta.requiresAuth && !token) {
    next('/login')
  }
  // 如果访问需要管理员权限的页面但不是管理员
  else if (to.meta.requiresAdmin && userRole !== 'ADMIN') {
    next('/')
  }
  // 如果已登录用户访问登录页，根据角色跳转
  else if (to.meta.requiresGuest && token) {
    if (userRole === 'ADMIN') {
      next('/admin/dashboard')
    } else {
      next('/')
    }
  }
  // 访问/admin 重定向到/admin/dashboard
  else if (to.path === '/admin') {
    next('/admin/dashboard')
  }
  else {
    next()
  }
})

export default router
