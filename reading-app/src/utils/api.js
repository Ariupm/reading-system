// API 请求工具类
import axios from 'axios'

// 创建 axios 实例
const api = axios.create({
  baseURL: '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器
api.interceptors.request.use(
  config => {
    // 从 localStorage 获取 token
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => {
    return Promise.reject(error)
  }
)

// 响应拦截器
api.interceptors.response.use(
  response => {
    return response.data
  },
  error => {
    if (error.response?.status === 401) {
      // token 过期，清除本地存储并跳转登录
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

// 测试 API
export const testApi = {
  hello: () => api.get('/test/hello'),
  status: () => api.get('/test/status')
}

// 用户相关 API
export const userApi = {
  // 用户注册
  register: (data) => api.post('/auth/register', data),

  // 用户登录
  login: (data) => api.post('/auth/login', data),

  // 获取用户信息
  getUserInfo: () => api.get('/user/info'),

  // 更新用户信息
  updateUserInfo: (data) => api.put('/user/info', data),

  // 修改密码
  changePassword: (data) => api.put('/user/password', data),

  // 上传头像
  uploadAvatar: (formData) => api.post('/user/avatar/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  }),

  // 获取登录设备列表
  getLoginDevices: () => api.get('/user/login-devices'),

  // 退出设备登录
  logoutDevice: (deviceId) => api.post(`/user/login-devices/${deviceId}/logout`)
}

// 图书相关 API
export const bookApi = {
  // 获取图书列表
  getBookList: (params) => api.get('/book/list', { params }),

  // 获取我的创作图书列表
  getMyBooks: (params) => api.get('/book/my', { params }),

  // 获取图书详情
  getBookDetail: (id) => api.get(`/book/detail/${id}`),

  // 搜索图书
  searchBooks: (params) => api.get('/book/search', { params }),

  // 获取推荐图书
  getRecommendedBooks: (params) => api.get('/book/recommended', { params }),

  // 获取分类列表
  getCategories: () => api.get('/book/categories'),

  // 获取图书评论
  getBookComments: (id) => api.get(`/book/detail/${id}/comments`),

  // 发表评论
  addBookComment: (id, data) => api.post(`/book/detail/${id}/comment`, data),

  // 上传图书
  uploadBook: (formData) => api.post('/book/upload', formData, {
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  }),

  // 下载图书
  downloadBook: (id) => api.get(`/book/download/${id}`, {
    responseType: 'blob'
  }),

  // 提交图书审核
  submitAudit: (id) => api.post(`/book/${id}/submit-audit`),

  // 保存为草稿
  saveDraft: (id) => api.post(`/book/${id}/save-draft`)
}

// 书架相关 API
export const bookshelfApi = {
  // 获取书架列表
  getBookshelf: () => api.get('/bookshelf/list'),

  // 添加到书架
  addToBookshelf: (bookId) => api.post('/bookshelf/add', { bookId }),

  // 从书架移除
  removeFromBookshelf: (bookId) => api.delete(`/bookshelf/remove/${bookId}`)
}

// 阅读记录相关 API
export const readingApi = {
  // 获取阅读记录
  getReadingRecords: (params) => api.get('/reading-records', { params }),

  // 保存阅读进度
  saveProgress: (data) => api.post('/reading-records', data),

  // 增加阅读时间
  addReadingTime: (userId, bookId, seconds) => api.post('/reading-records/add-time', {
    userId,
    bookId,
    seconds
  }),

  // 获取上次阅读记录
  getLastReadingRecord: (bookId) => api.get(`/reading-records/last/${bookId}`),

  // 获取书签
  getBookmarks: (bookId) => api.get(`/reading/bookmarks/${bookId}`),

  // 添加书签
  addBookmark: (data) => api.post('/reading/bookmark', data)
}

// 书签相关 API
export const bookmarkApi = {
  // 添加书签
  add: (data) => api.post('/bookmark', data),

  // 删除书签
  delete: (id) => api.delete(`/bookmark/${id}`),

  // 获取图书的书签列表
  getBookBookmarks: (bookId) => api.get(`/bookmark/book/${bookId}`),

  // 获取书签数量
  getCount: () => api.get('/bookmark/count'),

  // 获取我的书签列表（带分页）
  getMyBookmarks: (params) => api.get('/bookmark/my/list', { params })
}

// 评论互动 API
export const commentApi = {
  // 点赞评论
  like: (commentId) => api.post(`/comment/${commentId}/like`),

  // 取消点赞
  unlike: (commentId) => api.delete(`/comment/${commentId}/like`),

  // 检查点赞状态
  checkLike: (commentId) => api.get(`/comment/${commentId}/like/check`),

  // 举报评论
  report: (commentId, reason) => api.post(`/comment/${commentId}/report`, { reason }),

  // 回复评论
  replyComment: (commentId, data) => api.post(`/comment/${commentId}/reply`, data),

  // 获取评论的回复列表
  getReplies: (commentId, pageNum = 1, pageSize = 20) => api.get(`/comment/${commentId}/replies`, {
    params: { pageNum, pageSize }
  }),

  // 获取我的评论列表
  getMyComments: (params) => api.get('/comment/my', { params }),

  // 获取我的评论详情
  getMyCommentDetail: (commentId) => api.get(`/comment/my/${commentId}`),

  // 删除我的评论
  deleteMyComment: (commentId) => api.delete(`/comment/my/${commentId}`),

  // 更新我的评论
  updateMyComment: (commentId, data) => api.put(`/comment/my/${commentId}`, data),

  // 获取我的评论回复
  getMyCommentReplies: (commentId) => api.get(`/comment/my/replies?commentId=${commentId}`),

  // 获取我的评论统计
  getMyCommentStats: () => api.get('/comment/my/stats')
}

// 统计 API
export const statisticsApi = {
  // 获取个人统计
  getUserStats: () => api.get('/statistics/user'),

  // 获取平台统计
  getPlatformStats: () => api.get('/statistics/platform'),

  // 获取用户增长趋势
  getUserTrend: (period) => api.get(`/statistics/user/trend?period=${period}`),

  // 获取图书分类统计
  getBookCategoryStats: () => api.get('/statistics/book/category'),

  // 获取阅读统计
  getReadingStats: () => api.get('/statistics/reading'),

  // 获取用户阅读统计详情
  getUserReadingStats: () => api.get('/statistics/user/reading'),

  // 获取用户最近阅读记录
  getUserRecentReading: (limit = 10) => api.get(`/statistics/user/recent-reading?limit=${limit}`),

  // 获取用户阅读趋势（最近 7 天）
  getUserReadingTrend: () => api.get('/statistics/user/reading-trend')
}

// 管理端 API
export const adminApi = {
  // 用户管理
  getUsers: (params) => api.get('/admin/users', { params }),
  getUserDetail: (id) => api.get(`/admin/users/${id}`),
  updateUser: (id, data) => api.put(`/admin/users/${id}`, data),
  updateUserStatus: (id, status) => api.put(`/admin/users/${id}/status`, { status }),
  resetPassword: (id, newPassword) => api.post(`/admin/users/${id}/reset-password`, { newPassword }),
  batchUpdateUserStatus: (data) => api.post('/admin/users/batch-status', data),
  batchDeleteUsers: (ids) => api.delete('/admin/users/batch', { data: ids }),
  getUserStats: () => api.get('/admin/users/stats'),

  // 图书管理
  getBooks: (params) => api.get('/admin/books', { params }),
  getBookDetail: (id) => api.get(`/admin/books/${id}`),
  updateBook: (id, data) => api.put(`/admin/books/${id}`, data),
  updateBookStatus: (id, status) => api.put(`/admin/books/${id}/status`, { status }),
  auditBook: (id, status, reason) => api.put(`/admin/books/${id}/audit`, { status, reason }),
  deleteBook: (id) => api.delete(`/admin/books/${id}`),
  batchDeleteBooks: (ids) => api.delete('/admin/books/batch', { data: ids }),
  getBookStats: () => api.get('/admin/books/stats'),

  // 评论管理
  getComments: (params) => api.get('/admin/comments', { params }),
  getCommentDetail: (id) => api.get(`/admin/comments/${id}`),
  auditComment: (id, status) => api.put(`/admin/comments/${id}/audit`, { status }),
  deleteComment: (id) => api.delete(`/admin/comments/${id}`),
  batchDeleteComments: (ids) => api.delete('/admin/comments/batch', { data: ids }),
  getReportList: () => api.get('/admin/comments/reports'),
  handleReport: (id, status, handleResult) => api.put(`/admin/comments/reports/${id}/handle`, { status, handleResult }),
  getCommentStats: () => api.get('/admin/comments/stats'),
  getPendingReportsCount: () => api.get('/admin/comments/stats').then(res => res.data?.pendingReports || 0),

  // 分类管理
  getCategories: () => api.get('/admin/categories/tree'),
  getCategoryStats: () => api.get('/admin/categories/stats'),
  createCategory: (data) => api.post('/admin/categories', data),
  updateCategory: (id, data) => api.put(`/admin/categories/${id}`, data),
  deleteCategory: (id) => api.delete(`/admin/categories/${id}`),
  transferBooks: (id, targetCategoryId) => api.post(`/admin/categories/${id}/transfer-books?targetCategoryId=${targetCategoryId}`),
  hasBooks: (id) => api.get(`/admin/categories/${id}/has-books`),
  restoreCategory: (id) => api.put(`/admin/categories/${id}/restore`),

  // 系统通知
  broadcastNotification: (data) => api.post('/admin/notifications/broadcast', data),

  // 系统日志
  getSystemLogs: () => api.get('/admin/logs')
}

// 心情笔记 API
export const noteApi = {
  // 创建笔记
  create: (data) => api.post('/note', data),

  // 更新笔记
  update: (id, data) => api.put(`/note/${id}`, data),

  // 删除笔记
  delete: (id) => api.delete(`/note/${id}`),

  // 获取笔记详情
  getDetail: (id) => api.get(`/note/${id}`),

  // 获取我的笔记列表
  getMyNotes: (params) => api.get('/note/my', { params }),

  // 获取我的笔记评论列表
  getMyNoteComments: (params) => api.get('/note/my/comments', { params }),

  // 更新我的笔记评论
  updateMyNoteComment: (id, data) => api.put(`/note/my/comments/${id}`, data),

  // 点赞笔记
  like: (id) => api.post(`/note/${id}/like`),

  // 取消点赞
  unlike: (id) => api.delete(`/note/${id}/like`),

  // 添加评论
  addComment: (id, data) => api.post(`/note/${id}/comment`, data),

  // 删除评论
  deleteComment: (id) => api.delete(`/note/comment/${id}`)
}

// 心情广场 API
export const notesSquareApi = {
  // 获取心情广场列表
  getSquare: (params) => api.get('/notes/square', { params }),

  // 获取笔记详情
  getDetail: (id) => api.get(`/notes/square/${id}`)
}

// 评论广场 API
export const commentSquareApi = {
  // 获取评论广场列表
  getList: (params) => api.get('/comment/square/list', { params }),

  // 获取评论广场统计
  getStats: () => api.get('/comment/square/stats'),

  // 获取热评榜
  getHot: (limit) => api.get(`/comment/square/hot?limit=${limit}`)
}

// 通知相关 API
export const notificationApi = {
  // 获取通知列表
  getNotifications: (pageNum = 1, pageSize = 10) => api.get('/notifications', { params: { pageNum, pageSize } }),

  // 获取未读通知数量
  getUnreadCount: () => api.get('/notifications/unread-count'),

  // 标记通知为已读
  markAsRead: (id) => api.put(`/notifications/${id}/read`),

  // 标记所有通知为已读
  markAllAsRead: () => api.put('/notifications/read-all'),

  // 删除通知
  deleteNotification: (id) => api.delete(`/notifications/${id}`)
}

// 通知设置 API
export const notificationSettingsApi = {
  // 获取用户通知设置
  getSettings: () => api.get('/notification-settings'),

  // 更新用户通知设置
  updateSettings: (data) => api.put('/notification-settings', data)
}

// 图书章节 API
export const bookContentApi = {
  // 获取章节列表
  getChapters: (bookId) => api.get('/book/content/chapters', { params: { bookId } }),

  // 获取章节内容
  getChapter: (bookId, chapterIndex) => api.get('/book/content/chapter', {
    params: { bookId, chapterIndex }
  }),

  // 获取上一章节
  getPreviousChapter: (bookId, chapterIndex) => api.get('/book/content/chapter/previous', {
    params: { bookId, chapterIndex }
  }),

  // 获取下一章节
  getNextChapter: (bookId, chapterIndex) => api.get('/book/content/chapter/next', {
    params: { bookId, chapterIndex }
  }),

  // 获取阅读数据（章节列表 + 当前章节内容）
  getReadData: (bookId, chapterIndex) => api.get('/book/content/read', {
    params: { bookId, chapterIndex }
  }),

  // 保存章节内容
  saveChapter: (chapter) => api.post('/book/content/chapter', chapter),

  // 删除章节
  deleteChapter: (bookId, chapterId) => api.delete(`/book/content/chapter/${chapterId}`),

  // 添加新章节
  addChapter: (chapter) => api.post('/book/content/chapter', chapter),

  // 获取待审核章节列表
  getAuditChapterList: (params) => api.get('/book/content/audit/list', { params }),

  // 审核章节
  auditChapter: (id, status, reason) => api.put(`/book/content/chapter/${id}/audit`, null, {
    params: { id, status, reason }
  })
}

export default api
