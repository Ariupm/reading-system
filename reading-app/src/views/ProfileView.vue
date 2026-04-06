<template>
  <div class="profile-page">
    <el-row :gutter="30">
      <!-- 左侧个人信息面板 -->
      <el-col :span="8">
        <div class="profile-card">
          <div class="avatar-section">
            <el-upload
              class="avatar-uploader"
              :show-file-list="false"
              :before-upload="beforeAvatarUpload"
              :http-request="uploadAvatar"
            >
              <el-avatar
                :size="120"
                :src="userInfo.avatar"
                class="profile-avatar"
                :style="{ backgroundColor: userColor }"
              >
                {{ userInfo.nickname?.charAt(0) || userInfo.username?.charAt(0) }}
              </el-avatar>
              <div class="avatar-mask">
                <el-icon><Camera /></el-icon>
                <span>更换头像</span>
              </div>
            </el-upload>
          </div>

          <div class="user-basic-info">
            <h2 class="username">{{ userInfo.nickname || userInfo.username }}</h2>
            <p class="user-role">
              <el-tag :type="userInfo.role === 'ADMIN' ? 'danger' : 'primary'" size="small">
                {{ userInfo.role === 'ADMIN' ? '管理员' : '普通用户' }}
              </el-tag>
            </p>
            <p class="join-time">注册时间：{{ formatTime(userInfo.createdTime) }}</p>
          </div>

          <div class="user-stats">
            <div class="stat-item">
              <div class="stat-value">{{ userStats.booksRead }}</div>
              <div class="stat-label">已读书籍</div>
            </div>
            <div class="stat-item">
              <div class="stat-value">{{ userStats.comments }}</div>
              <div class="stat-label">发表评论</div>
            </div>
            <div class="stat-item" @click="bookmarkDialogVisible = true" style="cursor: pointer">
              <div class="stat-value">{{ userStats.bookmarks }}</div>
              <div class="stat-label">书签数量</div>
            </div>
          </div>
        </div>

        <!-- 快捷操作 -->
        <div class="quick-actions">
          <h3>快捷操作</h3>
          <div class="action-list">
            <el-button
              v-for="action in quickActions"
              :key="action.name"
              :icon="action.icon"
              @click="handleQuickAction(action.name)"
              class="action-button"
              plain
            >
              {{ action.label }}
            </el-button>
          </div>
        </div>
      </el-col>

      <!-- 右侧内容区域 -->
      <el-col :span="16">
        <el-tabs v-model="activeTab" class="profile-tabs">
          <!-- 基本信息 -->
          <el-tab-pane label="基本信息" name="basic">
            <div class="tab-content">
              <el-form
                :model="profileForm"
                :rules="profileRules"
                ref="profileFormRef"
                label-width="100px"
              >
                <el-form-item label="用户名" prop="username">
                  <el-input v-model="profileForm.username" disabled />
                </el-form-item>

                <el-form-item label="昵称" prop="nickname">
                  <el-input
                    v-model="profileForm.nickname"
                    placeholder="请输入昵称"
                    maxlength="20"
                    show-word-limit
                  />
                </el-form-item>

                <el-form-item label="邮箱" prop="email">
                  <el-input
                    v-model="profileForm.email"
                    placeholder="请输入邮箱"
                  />
                </el-form-item>

                <el-form-item label="手机号" prop="phone">
                  <el-input
                    v-model="profileForm.phone"
                    placeholder="请输入手机号"
                  />
                </el-form-item>

                <el-form-item label="个人简介" prop="bio">
                  <el-input
                    v-model="profileForm.bio"
                    type="textarea"
                    :rows="4"
                    placeholder="介绍一下自己吧..."
                    maxlength="200"
                    show-word-limit
                  />
                </el-form-item>

                <el-form-item>
                  <el-button
                    type="primary"
                    @click="updateProfile"
                    :loading="profileLoading"
                  >
                    保存修改
                  </el-button>
                  <el-button @click="resetProfileForm">重置</el-button>
                </el-form-item>
              </el-form>
            </div>
          </el-tab-pane>

          <!-- 账户安全 -->
          <el-tab-pane label="账户安全" name="security">
            <div class="tab-content">
              <div class="security-section">
                <h3>修改密码</h3>
                <el-form
                  :model="passwordForm"
                  :rules="passwordRules"
                  ref="passwordFormRef"
                  label-width="100px"
                  style="max-width: 500px"
                >
                  <el-form-item label="原密码" prop="oldPassword">
                    <el-input
                      v-model="passwordForm.oldPassword"
                      type="password"
                      placeholder="请输入原密码"
                      show-password
                    />
                  </el-form-item>

                  <el-form-item label="新密码" prop="newPassword">
                    <el-input
                      v-model="passwordForm.newPassword"
                      type="password"
                      placeholder="请输入新密码"
                      show-password
                    />
                  </el-form-item>

                  <el-form-item label="确认密码" prop="confirmPassword">
                    <el-input
                      v-model="passwordForm.confirmPassword"
                      type="password"
                      placeholder="请确认新密码"
                      show-password
                    />
                  </el-form-item>

                  <el-form-item>
                    <el-button
                      type="primary"
                      @click="changePassword"
                      :loading="passwordLoading"
                    >
                      修改密码
                    </el-button>
                  </el-form-item>
                </el-form>
              </div>

              <div class="security-section">
                <h3>登录设备管理</h3>
                <div class="devices-list">
                  <div
                    v-for="device in loginDevices"
                    :key="device.id"
                    class="device-item"
                  >
                    <div class="device-info">
                      <div class="device-name">
                        <el-icon><Monitor /></el-icon>
                        {{ device.deviceName }}
                      </div>
                      <div class="device-detail">
                        {{ device.ipAddress }} · {{ device.location }}
                      </div>
                      <div class="device-time">
                        最后登录：{{ formatTime(device.lastLoginTime) }}
                      </div>
                    </div>
                    <div class="device-actions">
                      <el-tag
                        :type="device.isCurrent ? 'success' : 'info'"
                        size="small"
                      >
                        {{ device.isCurrent ? '当前设备' : '已登录' }}
                      </el-tag>
                      <el-button
                        v-if="!device.isCurrent"
                        size="small"
                        type="danger"
                        @click="logoutDevice(device.id)"
                      >
                        退出登录
                      </el-button>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <!-- 消息通知 -->
          <el-tab-pane label="消息通知" name="notifications">
            <div class="tab-content">
              <div class="notification-settings">
                <h3>通知偏好设置</h3>
                <el-form label-width="150px">
                  <el-form-item label="系统通知">
                    <el-switch
                      v-model="notificationSettings.system"
                      active-text="开启"
                      inactive-text="关闭"
                    />
                  </el-form-item>

                  <el-form-item label="评论回复提醒">
                    <el-switch
                      v-model="notificationSettings.commentReply"
                      active-text="开启"
                      inactive-text="关闭"
                    />
                  </el-form-item>

                  <el-form-item label="点赞提醒">
                    <el-switch
                      v-model="notificationSettings.like"
                      active-text="开启"
                      inactive-text="关闭"
                    />
                  </el-form-item>

                  <el-form-item label="新书推荐">
                    <el-switch
                      v-model="notificationSettings.bookRecommend"
                      active-text="开启"
                      inactive-text="关闭"
                    />
                  </el-form-item>

                  <el-form-item>
                    <el-button type="primary" @click="saveNotificationSettings">
                      保存设置
                    </el-button>
                  </el-form-item>
                </el-form>
              </div>

              <div class="recent-notifications">
                <h3>最近通知</h3>
                <div class="notifications-list">
                  <div
                    v-for="notification in recentNotifications"
                    :key="notification.id"
                    class="notification-item"
                    :class="{ unread: !notification.read }"
                  >
                    <div class="notification-icon">
                      <el-icon :color="getNotificationColor(notification.type)">
                        <HeartIcon v-if="getNotificationIcon(notification.type) === 'HeartIcon'" :filled="true" />
                        <component v-else :is="getNotificationIcon(notification.type)" />
                      </el-icon>
                    </div>
                    <div class="notification-content">
                      <div class="notification-title">{{ notification.title }}</div>
                      <div class="notification-message">{{ notification.message }}</div>
                      <div class="notification-time">{{ formatTime(notification.createTime) }}</div>
                    </div>
                    <div class="notification-actions">
                      <el-button
                        v-if="!notification.read"
                        link
                        size="small"
                        @click="markAsRead(notification.id)"
                      >
                        标为已读
                      </el-button>
                    </div>
                  </div>

                  <div v-if="recentNotifications.length === 0" class="no-notifications">
                    <el-empty description="暂无通知消息" />
                  </div>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <!-- 阅读统计 -->
          <el-tab-pane label="阅读统计" name="statistics">
            <div class="tab-content">
              <div class="stats-overview">
                <el-row :gutter="20">
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #8b4513">
                        <el-icon><Reading /></el-icon>
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ readingStats.totalBooks }}</div>
                        <div class="stat-label">阅读总数</div>
                      </div>
                    </div>
                  </el-col>
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #98fb98">
                        <el-icon><Timer /></el-icon>
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ readingStats.totalMinutes }}</div>
                        <div class="stat-label">阅读时长 (分钟)</div>
                      </div>
                    </div>
                  </el-col>
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #ffa500">
                        <el-icon><Calendar /></el-icon>
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ readingStats.continuousDays }}</div>
                        <div class="stat-label">连续阅读 (天)</div>
                      </div>
                    </div>
                  </el-col>
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #ff6347">
                        <el-icon><Trophy /></el-icon>
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ readingStats.achievements }}</div>
                        <div class="stat-label">获得成就</div>
                      </div>
                    </div>
                  </el-col>
                </el-row>
              </div>

              <!-- 阅读趋势图表 -->
              <div class="reading-chart">
                <h3>阅读趋势（最近 7 天）</h3>
                <div ref="chartRef" class="chart-container" style="height: 300px;"></div>
              </div>
            </div>
          </el-tab-pane>

          <!-- 编辑评论对话框 -->
<el-dialog
  v-model="editDialogVisible"
  title="编辑评论"
  width="600px"
>
  <el-form :model="editForm" label-width="80px">
    <el-form-item label="评论内容">
      <el-input
        v-model="editForm.content"
        type="textarea"
        :rows="4"
        placeholder="请输入评论内容"
        maxlength="500"
        show-word-limit
      />
    </el-form-item>
  </el-form>
  <template #footer>
    <el-button @click="editDialogVisible = false">取消</el-button>
    <el-button
      type="primary"
      @click="submitEditComment"
      :loading="editLoading"
    >
      保存修改
    </el-button>
  </template>
</el-dialog>

<!-- 书签管理对话框 -->
<el-dialog
  v-model="bookmarkDialogVisible"
  title="我的书签"
  width="700px"
>
  <div class="bookmark-list">
    <div v-if="bookmarkList.length === 0" class="empty-bookmarks">
      <el-empty description="暂无书签" />
    </div>
    <div v-else v-for="bookmark in bookmarkList" :key="bookmark.id" class="bookmark-item">
      <div class="bookmark-cover">
        <img v-if="bookmark.bookCover" :src="bookmark.bookCover" :alt="bookmark.bookTitle" />
        <el-icon v-else><Reading /></el-icon>
      </div>
      <div class="bookmark-info">
        <div class="bookmark-title">{{ bookmark.bookTitle }}</div>
        <div class="bookmark-chapter">{{ bookmark.chapterTitle }}</div>
        <div class="bookmark-time">添加时间：{{ formatBookmarkTime(bookmark.createdTime) }}</div>
      </div>
      <div class="bookmark-actions">
        <el-button size="small" type="primary" @click="jumpToBookmark(bookmark)">
          跳转阅读
        </el-button>
        <el-button size="small" type="danger" @click="deleteBookmarkById(bookmark.id)">
          删除
        </el-button>
      </div>
    </div>
  </div>
  <template #footer>
    <div class="bookmark-pagination">
      <el-pagination
        v-model:current-page="bookmarkCurrentPage"
        :page-size="bookmarkPageSize"
        :total="bookmarkTotal"
        layout="prev, pager, next"
        @current-change="loadBookmarkList"
      />
    </div>
  </template>
</el-dialog>

<!-- 我的评论 -->
          <el-tab-pane label="我的评论" name="my-comments">
            <div class="tab-content">
              <!-- 评论统计 -->
              <div class="comment-stats-overview">
                <el-row :gutter="20">
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #8b4513">
                        <el-icon><ChatLineSquare /></el-icon>
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ commentStats.totalComments }}</div>
                        <div class="stat-label">我的总评论数</div>
                      </div>
                    </div>
                  </el-col>
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #98fb98">
                        <el-icon><Reading /></el-icon>
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ commentStats.bookComments }}</div>
                        <div class="stat-label">书籍评论</div>
                      </div>
                    </div>
                  </el-col>
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #ffa500">
                        <el-icon><Edit /></el-icon>
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ commentStats.noteComments }}</div>
                        <div class="stat-label">笔记评论</div>
                      </div>
                    </div>
                  </el-col>
                  <el-col :span="6">
                    <div class="stat-card">
                      <div class="stat-icon" style="background: #ff6347">
                        <HeartIcon :filled="true" className="heart-icon" />
                      </div>
                      <div class="stat-info">
                        <div class="stat-number">{{ commentStats.receivedLikes }}</div>
                        <div class="stat-label">收到点赞</div>
                      </div>
                    </div>
                  </el-col>
                </el-row>
              </div>

              <!-- 评论列表 -->
              <div class="my-comments-list">
                <div class="list-header">
                  <h3>我的评论</h3>
                  <div class="filters">
                    <el-select v-model="commentFilterType" placeholder="评论类型" size="default" style="width: 120px">
                      <el-option label="全部评论" value="all" />
                      <el-option label="书籍评论" value="book" />
                      <el-option label="笔记评论" value="note" />
                    </el-select>
                    <el-select v-model="commentSortBy" placeholder="排序方式" size="default" style="width: 120px; margin-left: 10px">
                      <el-option label="最新发布" value="latest" />
                      <el-option label="最多点赞" value="likes" />
                      <el-option label="最多回复" value="replies" />
                    </el-select>
                  </div>
                </div>

                <div class="comments-container">
                  <el-empty v-if="myComments.length === 0" description="暂无评论" />
                  <div v-else v-for="comment in myComments" :key="comment.id" class="comment-item">
                    <div class="comment-body">
                      <div class="comment-text">{{ comment.content }}</div>
                      <div class="comment-meta">
                        <span class="comment-source">
                          <el-tag size="small" :type="getCommentTagType(comment)">
                            <span v-if="comment.bookId || comment.commentType === 'book'">
                              <el-icon><Reading /></el-icon> 书籍评论：{{ comment.bookTitle || '未知图书' }}
                            </span>
                            <span v-else-if="comment.noteId || comment.commentType === 'note'">
                              <el-icon><Edit /></el-icon> 笔记评论：{{ comment.noteTitle || '未知笔记' }}
                            </span>
                            <span v-else>
                              未知类型
                            </span>
                          </el-tag>
                        </span>
                        <span class="comment-stats">
                          <HeartIcon :filled="false" className="heart-icon" /> {{ comment.likeCount || 0 }}
                          <el-icon><ChatLineSquare /></el-icon> {{ comment.replyCount || 0 }}
                        </span>
                        <span class="comment-time">{{ formatCommentTime(comment) }}</span>
                      </div>
                    </div>
                    <div class="comment-actions">
                      <el-button size="small" @click="editComment(comment)">编辑</el-button>
                      <el-button size="small" type="danger" @click="deleteComment(comment)">删除</el-button>
                    </div>
                  </div>
                </div>

                <!-- 分页组件 -->
                <div class="pagination-container">
                  <el-pagination
                    v-model:current-page="currentPage"
                    v-model:page-size="pageSize"
                    :page-sizes="[10, 20, 50, 100]"
                    layout="total, sizes, prev, pager, next, jumper"
                    :total="totalComments"
                    @size-change="handleSizeChange"
                    @current-change="handleCurrentChange"
                  />
                </div>
              </div>
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Reading } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useRouter } from 'vue-router'
import { statisticsApi, bookmarkApi, userApi, commentSquareApi, commentApi, noteApi, notificationApi, notificationSettingsApi } from '@/utils/api'
import HeartIcon from '@/components/HeartIcon.vue'
import * as echarts from 'echarts'

const userStore = useUserStore()
const router = useRouter()

// 响应式数据
const activeTab = ref('basic')
const profileLoading = ref(false)
const passwordLoading = ref(false)
const profileFormRef = ref()
const passwordFormRef = ref()
const chartRef = ref(null)
let readingChart = null

// 表单数据
const profileForm = reactive({
  username: '',
  nickname: '',
  email: '',
  phone: '',
  bio: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 通知设置
const notificationSettings = reactive({
  system: true,
  commentReply: true,
  like: false,
  bookRecommend: true
})

// 用户数据统计
const userStats = ref({
  booksRead: 0,
  comments: 0,
  bookmarks: 0,
  shelfCount: 0,
  totalMinutes: 0
})

// 加载用户统计数据
const loadUserStats = async () => {
  try {
    const response = await statisticsApi.getUserStats()
    if (response.code === 200 && response.data) {
      userStats.value = {
        booksRead: response.data.booksRead || 0,
        comments: response.data.comments || 0,
        bookmarks: response.data.bookmarks || 0,
        shelfCount: response.data.shelfCount || 0,
        totalMinutes: response.data.totalMinutes || 0
      }
    }
  } catch (error) {
    console.error('加载用户统计失败:', error)
  }
}

const loginDevices = ref([])

// 加载登录设备列表
const loadLoginDevices = async () => {
  try {
    const response = await userApi.getLoginDevices()
    if (response.code === 200 && response.data) {
      loginDevices.value = response.data
    }
  } catch (error) {
    console.error('加载登录设备失败:', error)
  }
}

// 书签管理相关
const bookmarkDialogVisible = ref(false)
const bookmarkList = ref([])
const bookmarkCurrentPage = ref(1)
const bookmarkPageSize = ref(10)
const bookmarkTotal = ref(0)
const bookmarkLoading = ref(false)

// 加载书签列表
const loadBookmarkList = async () => {
  bookmarkLoading.value = true
  try {
    const response = await bookmarkApi.getMyBookmarks({
      pageNum: bookmarkCurrentPage.value,
      pageSize: bookmarkPageSize.value
    })
    if (response.code === 200 && response.data) {
      bookmarkList.value = response.data.records || []
      bookmarkTotal.value = response.data.total || 0
    }
  } catch (error) {
    console.error('加载书签列表失败:', error)
    ElMessage.error('加载书签列表失败')
  } finally {
    bookmarkLoading.value = false
  }
}

// 跳转书签阅读
const jumpToBookmark = (bookmark) => {
  bookmarkDialogVisible.value = false
  router.push(`/reader/${bookmark.bookId}`)
  // TODO: 后续可通过 query 参数传递章节信息，让阅读器定位到具体章节
  // router.push(`/reader/${bookmark.bookId}?chapterTitle=${encodeURIComponent(bookmark.chapterTitle)}`)
}

// 删除书签
const deleteBookmarkById = async (bookmarkId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条书签吗？', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const response = await bookmarkApi.delete(bookmarkId)
    if (response.code === 200) {
      ElMessage.success('删除成功')
      // 重新加载书签列表
      loadBookmarkList()
      // 更新书签数量
      loadUserStats()
    } else {
      ElMessage.error(response.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除书签失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

// 通知列表
const recentNotifications = ref([])
const notificationLoading = ref(false)

// 加载通知列表
const loadNotifications = async () => {
  notificationLoading.value = true
  try {
    const response = await notificationApi.getNotifications(1, 10)
    if (response.code === 200 && response.data) {
      recentNotifications.value = (response.data.records || []).map(item => ({
        id: item.id,
        type: item.type,
        title: item.title,
        message: item.message,
        createTime: item.createTime,
        read: item.isRead === 1
      }))
    }
  } catch (error) {
    console.error('加载通知列表失败:', error)
  } finally {
    notificationLoading.value = false
  }
}

// 我的评论列表
const myComments = ref([])
const commentFilterType = ref('all')
const commentSortBy = ref('latest')

// 分页相关
const currentPage = ref(1)
const pageSize = ref(10)
const totalComments = ref(0)

// 编辑评论相关
const editDialogVisible = ref(false)
const editLoading = ref(false)
const editForm = reactive({
  commentId: null,
  content: ''
})

// 加载我的评论列表（包括书籍评论和笔记评论）
const loadMyComments = async () => {
  try {
    let allComments = []

    // 获取书籍评论（获取全部数据，前端分页）
    if (commentFilterType.value === 'all' || commentFilterType.value === 'book') {
      const bookParams = {
        pageNum: 1,
        pageSize: 1000,
        type: commentFilterType.value === 'all' ? undefined : commentFilterType.value,
        sortBy: commentSortBy.value
      }
      const bookResponse = await commentApi.getMyComments(bookParams)

      if (bookResponse.code === 200 && bookResponse.data) {
        const bookComments = (bookResponse.data.records || []).map(item => ({
          ...item,
          commentType: 'book'
        }))
        allComments = [...allComments, ...bookComments]
      }
    }

    // 获取笔记评论（获取全部数据，前端分页）
    if (commentFilterType.value === 'all' || commentFilterType.value === 'note') {
      const noteParams = {
        pageNum: 1,
        pageSize: 1000,
        sortBy: commentSortBy.value
      }
      const noteResponse = await noteApi.getMyNoteComments(noteParams)

      if (noteResponse.code === 200 && noteResponse.data) {
        const noteComments = (noteResponse.data.records || []).map(item => ({
          ...item,
          commentType: 'note'
        }))
        allComments = [...allComments, ...noteComments]
      }
    }

    // 按时间排序（如果排序方式不是点赞或回复数）
    if (commentSortBy.value === 'latest') {
      allComments.sort((a, b) => {
        const timeA = new Date(a.createdTime || a.createTime).getTime()
        const timeB = new Date(b.createdTime || b.createTime).getTime()
        return timeB - timeA
      })
    } else if (commentSortBy.value === 'likes') {
      allComments.sort((a, b) => (b.likeCount || 0) - (a.likeCount || 0))
    } else if (commentSortBy.value === 'replies') {
      allComments.sort((a, b) => (b.replyCount || 0) - (a.replyCount || 0))
    }

    // 前端分页
    const start = (currentPage.value - 1) * pageSize.value
    const end = start + pageSize.value
    myComments.value = allComments.slice(start, end)
    totalComments.value = allComments.length
  } catch (error) {
    console.error('加载评论列表失败:', error)
  }
}

// 阅读统计
const readingStats = ref({
  totalBooks: 0,
  totalMinutes: 0,
  continuousDays: 0,
  achievements: 0
})

// 加载阅读统计数据
const loadReadingStats = async () => {
  try {
    const response = await statisticsApi.getUserReadingStats()
    if (response.code === 200 && response.data) {
      readingStats.value = {
        totalBooks: response.data.totalBooks || 0,
        totalMinutes: response.data.totalMinutes || 0,
        continuousDays: response.data.continuousDays || 0,
        achievements: response.data.achievements || 0
      }
    }
  } catch (error) {
    console.error('加载阅读统计失败:', error)
  }
}

// 加载阅读趋势数据并初始化图表
const loadReadingTrend = async () => {
  try {
    const response = await statisticsApi.getUserReadingTrend()
    if (response.code === 200 && response.data) {
      initReadingChart(response.data)
    }
  } catch (error) {
    console.error('加载阅读趋势失败:', error)
  }
}

// 初始化阅读趋势图表
const initReadingChart = (data) => {
  if (!chartRef.value) return

  // 销毁旧图表
  if (readingChart) {
    readingChart.dispose()
  }

  // 创建新图表
  readingChart = echarts.init(chartRef.value)

  const dates = data.map(item => item.date)
  const books = data.map(item => item.books)
  const minutes = data.map(item => item.minutes)

  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    legend: {
      data: ['阅读书籍', '阅读时长 (分钟)'],
      bottom: 10
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '15%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: dates,
      axisLabel: {
        interval: 0
      }
    },
    yAxis: [
      {
        type: 'value',
        name: '书籍数',
        position: 'left',
        axisLabel: {
          formatter: '{value}'
        }
      },
      {
        type: 'value',
        name: '时长 (分钟)',
        position: 'right',
        axisLabel: {
          formatter: '{value}'
        }
      }
    ],
    series: [
      {
        name: '阅读书籍',
        type: 'bar',
        data: books,
        itemStyle: {
          color: '#8b4513'
        }
      },
      {
        name: '阅读时长 (分钟)',
        type: 'line',
        yAxisIndex: 1,
        data: minutes,
        itemStyle: {
          color: '#ffa500'
        },
        lineStyle: {
          width: 3
        },
        symbol: 'circle',
        symbolSize: 8
      }
    ]
  }

  readingChart.setOption(option)

  // 响应窗口大小变化
  window.addEventListener('resize', () => {
    readingChart?.resize()
  })
}

const quickActions = ref([
  { name: 'bookshelf', label: '我的书架', icon: 'Collection' },
  { name: 'comments', label: '我的评论', icon: 'ChatLineSquare' }
])

// 我的评论统计
const commentStats = ref({
  totalComments: 0,
  bookComments: 0,
  noteComments: 0,
  receivedLikes: 0
})

// 加载我的评论统计
const loadCommentStats = async () => {
  try {
    const response = await commentApi.getMyCommentStats()
    if (response.code === 200 && response.data) {
      commentStats.value = {
        totalComments: response.data.totalComments || 0,
        bookComments: response.data.bookComments || 0,
        noteComments: response.data.noteComments || 0,
        receivedLikes: response.data.receivedLikes || 0
      }
    }
  } catch (error) {
    console.error('加载评论统计失败:', error)
  }
}

// 计算属性
const userInfo = computed(() => userStore.userInfo || {})

const userColor = computed(() => {
  const colors = ['#8b4513', '#98fb98', '#ffa500', '#ff6347', '#4169e1']
  const userId = userInfo.value.id || 0
  return colors[userId % colors.length]
})

// 表单验证规则
const profileRules = {
  nickname: [
    { max: 20, message: '昵称最多 20 个字符', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

// 方法
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN')
}

// 格式化评论时间（支持 createTime 和 createdTime 两种字段）
const formatCommentTime = (comment) => {
  const timeString = comment.createTime || comment.createdTime
  if (!timeString) return ''
  const date = new Date(timeString)
  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  if (diff < 604800000) return `${Math.floor(diff / 86400000)}天前`

  return date.toLocaleDateString('zh-CN')
}

// 格式化书签时间
const formatBookmarkTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  return date.toLocaleString('zh-CN')
}

// 获取评论标签类型
const getCommentTagType = (comment) => {
  if (comment.bookId || comment.commentType === 'book') {
    return 'success'
  } else if (comment.noteId || comment.commentType === 'note') {
    return 'warning'
  }
  return 'info'
}

const beforeAvatarUpload = (file) => {
  const isJPG = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isJPG) {
    ElMessage.error('头像图片只能是 JPG/PNG 格式!')
    return false
  }
  if (!isLt2M) {
    ElMessage.error('头像图片大小不能超过 2MB!')
    return false
  }
  return true
}

const uploadAvatar = async (options) => {
  const { file } = options
  try {
    const formData = new FormData()
    formData.append('file', file)

    const response = await userApi.uploadAvatar(formData)
    if (response.code === 200) {
      ElMessage.success('头像上传成功')
      // 更新用户信息中的头像
      userStore.userInfo.avatar = response.data
    } else {
      ElMessage.error(response.message || '头像上传失败')
    }
  } catch (error) {
    ElMessage.error('头像上传失败：' + (error.message || '未知错误'))
    console.error('Upload avatar error:', error)
  }
}

const updateProfile = async () => {
  if (!profileFormRef.value) return

  await profileFormRef.value.validate(async (valid) => {
    if (valid) {
      profileLoading.value = true
      try {
        const response = await userApi.updateUserInfo({
          nickname: profileForm.nickname,
          email: profileForm.email,
          phone: profileForm.phone,
          bio: profileForm.bio
        })

        if (response.code === 200) {
          ElMessage.success('个人信息更新成功')
          // 更新用户 store 中的信息
          userStore.userInfo.nickname = profileForm.nickname
          userStore.userInfo.email = profileForm.email
          userStore.userInfo.phone = profileForm.phone
          userStore.userInfo.bio = profileForm.bio
        } else {
          ElMessage.error(response.message || '更新失败')
        }
      } catch (error) {
        ElMessage.error('更新失败：' + (error.message || '未知错误'))
        console.error('Update profile error:', error)
      } finally {
        profileLoading.value = false
      }
    }
  })
}

const resetProfileForm = () => {
  profileForm.nickname = userInfo.value.nickname || ''
  profileForm.email = userInfo.value.email || ''
  profileForm.phone = userInfo.value.phone || ''
  profileForm.bio = userInfo.value.bio || ''
}

const changePassword = async () => {
  if (!passwordFormRef.value) return

  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      passwordLoading.value = true
      try {
        const response = await userApi.changePassword({
          oldPassword: passwordForm.oldPassword,
          newPassword: passwordForm.newPassword
        })

        if (response.code === 200) {
          ElMessage.success('密码修改成功')
          // 重置密码表单
          passwordForm.oldPassword = ''
          passwordForm.newPassword = ''
          passwordForm.confirmPassword = ''
        } else {
          ElMessage.error(response.message || '密码修改失败')
        }
      } catch (error) {
        ElMessage.error('密码修改失败：' + (error.message || '未知错误'))
        console.error('Change password error:', error)
      } finally {
        passwordLoading.value = false
      }
    }
  })
}

const logoutDevice = async (deviceId) => {
  try {
    await ElMessageBox.confirm('确定要退出该设备的登录吗？', '确认退出', {
      type: 'warning'
    })

    const response = await userApi.logoutDevice(deviceId)
    if (response.code === 200) {
      // 重新加载设备列表
      await loadLoginDevices()
      ElMessage.success('设备已退出登录')
    } else {
      ElMessage.error(response.message || '退出失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('退出设备失败:', error)
      ElMessage.error('退出失败')
    }
  }
}

const saveNotificationSettings = async () => {
  try {
    const response = await notificationSettingsApi.updateSettings({
      enableLikeNotice: notificationSettings.like ? 1 : 0,
      enableCommentReplyNotice: notificationSettings.commentReply ? 1 : 0,
      enableSystemNotice: notificationSettings.system ? 1 : 0,
      enableBookRecommendNotice: notificationSettings.bookRecommend ? 1 : 0
    })
    if (response.code === 200) {
      ElMessage.success('通知设置已保存')
    } else {
      ElMessage.error(response.message || '保存失败')
    }
  } catch (error) {
    console.error('保存通知设置失败:', error)
    ElMessage.error('保存失败')
  }
}

// 加载用户通知设置
const loadNotificationSettings = async () => {
  try {
    const response = await notificationSettingsApi.getSettings()
    if (response.code === 200 && response.data) {
      notificationSettings.system = response.data.enableSystemNotice === 1
      notificationSettings.commentReply = response.data.enableCommentReplyNotice === 1
      notificationSettings.like = response.data.enableLikeNotice === 1
      notificationSettings.bookRecommend = response.data.enableBookRecommendNotice === 1
    }
  } catch (error) {
    console.error('加载通知设置失败:', error)
  }
}

const getNotificationColor = (type) => {
  const colorMap = {
    comment: '#409eff',
    like: '#f56c6c',
    system: '#67c23a'
  }
  return colorMap[type] || '#909399'
}

const getNotificationIcon = (type) => {
  const iconMap = {
    comment: 'ChatLineSquare',
    like: 'HeartIcon',
    system: 'Bell'
  }
  return iconMap[type] || 'InfoFilled'
}

const markAsRead = async (notificationId) => {
  try {
    const response = await notificationApi.markAsRead(notificationId)
    if (response.code === 200) {
      const notification = recentNotifications.value.find(n => n.id === notificationId)
      if (notification) {
        notification.read = true
      }
      ElMessage.success('已标记为已读')
    } else {
      ElMessage.error(response.message || '操作失败')
    }
  } catch (error) {
    console.error('标记已读失败:', error)
    ElMessage.error('操作失败')
  }
}

const handleQuickAction = (action) => {
  switch (action) {
    case 'bookshelf':
      router.push('/bookshelf')
      break
    case 'comments':
      activeTab.value = 'my-comments'
      loadCommentStats()
      loadMyComments()
      break
  }
}

// 编辑评论
const editComment = (comment) => {
  editForm.commentId = comment.id
  editForm.content = comment.content
  editDialogVisible.value = true
}

// 提交编辑评论
const submitEditComment = async () => {
  if (!editForm.content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }

  editLoading.value = true
  try {
    let response
    // 根据评论类型调用不同的编辑接口
    if (editForm.commentType === 'note') {
      response = await noteApi.updateMyNoteComment(editForm.commentId, {
        content: editForm.content.trim()
      })
    } else {
      response = await commentApi.updateMyComment(editForm.commentId, {
        content: editForm.content.trim()
      })
    }

    if (response.code === 200) {
      ElMessage.success('评论修改成功')
      editDialogVisible.value = false
      loadMyComments()
    } else {
      ElMessage.error(response.message || '修改失败')
    }
  } catch (error) {
    console.error('编辑评论失败:', error)
    ElMessage.error('编辑失败')
  } finally {
    editLoading.value = false
  }
}

// 删除评论
const deleteComment = async (comment) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？', '警告', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    // 根据评论类型调用不同的删除接口
    if (comment.commentType === 'note') {
      await noteApi.deleteComment(comment.id)
    } else {
      await commentApi.deleteMyComment(comment.id)
    }

    ElMessage.success('删除成功')
    loadMyComments()
    loadCommentStats()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除评论失败:', error)
      ElMessage.error('删除失败')
    }
  }
}

// 加载用户最新信息
const loadUserInfo = async () => {
  try {
    const response = await userApi.getUserInfo()
    if (response.code === 200) {
      const userData = response.data
      // 更新 userStore 中的用户信息
      userStore.userInfo = userData
      // 更新 localStorage
      localStorage.setItem('userInfo', JSON.stringify(userData))
    }
  } catch (error) {
    console.error('加载用户信息失败:', error)
  }
}

onMounted(() => {
  // 从后端获取最新用户信息
  loadUserInfo()

  // 初始化表单数据
  resetProfileForm()

  // 加载用户统计数据
  loadUserStats()

  // 加载评论统计
  loadCommentStats()

  // 加载我的评论列表
  loadMyComments()

  // 加载阅读统计数据
  loadReadingStats()

  // 加载通知列表
  loadNotifications()

  // 加载通知设置
  loadNotificationSettings()

  // 加载登录设备列表
  loadLoginDevices()

  console.log('个人中心页面已加载')
})

// 监听 tab 切换，切换到阅读统计 tab 时加载图表
watch(activeTab, async (newTab) => {
  if (newTab === 'statistics') {
    // 等待 DOM 渲染后初始化图表
    await nextTick()
    loadReadingTrend()
  }
})

// 监听书签对话框打开，加载书签列表
watch(bookmarkDialogVisible, async (val) => {
  if (val) {
    await nextTick()
    loadBookmarkList()
  }
})

// 监听筛选条件变化，重新加载评论列表
watch([commentFilterType, commentSortBy], () => {
  currentPage.value = 1 // 重置到第一页
  loadMyComments()
})

// 分页事件处理
const handleSizeChange = (newSize) => {
  pageSize.value = newSize
  currentPage.value = 1
  loadMyComments()
}

const handleCurrentChange = (newPage) => {
  currentPage.value = newPage
  loadMyComments()
}
</script>

<style scoped>
.profile-page {
  padding: 20px;
  max-width: 1400px;
  margin: 0 auto;
}

.profile-card {
  background: white;
  border-radius: 12px;
  padding: 30px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  margin-bottom: 20px;
}

.avatar-section {
  text-align: center;
  margin-bottom: 25px;
}

.avatar-uploader {
  display: inline-block;
  position: relative;
}

.profile-avatar {
  cursor: pointer;
  transition: all 0.3s ease;
}

.avatar-mask {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  border-radius: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  opacity: 0;
  transition: opacity 0.3s ease;
  cursor: pointer;
}

.avatar-uploader:hover .avatar-mask {
  opacity: 1;
}

.user-basic-info {
  text-align: center;
  margin-bottom: 25px;
}

.username {
  color: #333;
  font-size: 24px;
  margin: 15px 0 10px 0;
}

.user-role {
  margin: 10px 0;
}

.join-time {
  color: #666;
  font-size: 14px;
  margin: 0;
}

.user-stats {
  display: flex;
  justify-content: space-around;
  padding: 20px 0;
  border-top: 1px solid #eee;
}

.stat-item {
  text-align: center;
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

.quick-actions {
  background: white;
  border-radius: 12px;
  padding: 25px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.quick-actions h3 {
  color: #8b4513;
  margin-top: 0;
  margin-bottom: 20px;
  font-size: 18px;
}

.action-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-button {
  justify-content: flex-start;
}

.profile-tabs {
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

:deep(.el-tabs__content) {
  padding: 30px;
}

.tab-content {
  min-height: 500px;
}

.security-section {
  margin-bottom: 40px;
  padding-bottom: 30px;
  border-bottom: 1px solid #eee;
}

.security-section:last-child {
  border-bottom: none;
  margin-bottom: 0;
}

.security-section h3 {
  color: #333;
  margin-top: 0;
  margin-bottom: 20px;
  font-size: 20px;
}

.devices-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.device-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px;
  background: #f9f9f9;
  border-radius: 8px;
}

.device-info {
  flex: 1;
}

.device-name {
  font-weight: bold;
  margin-bottom: 5px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.device-detail {
  color: #666;
  font-size: 14px;
  margin-bottom: 5px;
}

.device-time {
  color: #999;
  font-size: 12px;
}

.device-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.notification-settings {
  margin-bottom: 40px;
}

.notification-settings h3 {
  color: #333;
  margin-top: 0;
  margin-bottom: 25px;
  font-size: 20px;
}

.recent-notifications h3 {
  color: #333;
  margin-top: 0;
  margin-bottom: 20px;
  font-size: 20px;
}

.notifications-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.notification-item {
  display: flex;
  align-items: flex-start;
  gap: 15px;
  padding: 20px;
  background: #f9f9f9;
  border-radius: 8px;
  transition: all 0.3s ease;
}

.notification-item:hover {
  background: #f0f9ff;
  transform: translateX(5px);
}

.notification-item.unread {
  background: #fffbe6;
  border-left: 4px solid #faad14;
}

.notification-icon {
  font-size: 24px;
  margin-top: 3px;
}

.notification-content {
  flex: 1;
}

.notification-title {
  font-weight: bold;
  margin-bottom: 8px;
  color: #333;
}

.notification-message {
  color: #666;
  margin-bottom: 8px;
  line-height: 1.5;
}

.notification-time {
  color: #999;
  font-size: 12px;
}

.no-notifications {
  text-align: center;
  padding: 40px 20px;
}

.stats-overview {
  margin-bottom: 40px;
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

.stat-info {
  flex: 1;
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

.reading-chart {
  margin-bottom: 40px;
}

.reading-chart h3 {
  color: #333;
  margin-top: 0;
  margin-bottom: 20px;
  font-size: 20px;
}

.chart-container {
  height: 300px;
  width: 100%;
  background: #f9f9f9;
  border-radius: 8px;
  padding: 10px;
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

:deep(.el-tabs__item.is-active) {
  color: #8b4513;
}

:deep(.el-tabs__active-bar) {
  background-color: #8b4513;
}

/* 我的评论页面样式 */
.comment-stats-overview {
  margin-bottom: 30px;
}

.my-comments-list {
  background: white;
  border-radius: 12px;
  padding: 20px;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
}

.list-header h3 {
  margin: 0;
  color: #333;
  font-size: 18px;
}

.filters {
  display: flex;
  gap: 10px;
}

.comments-container {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.comment-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 20px;
  background: #f9f9f9;
  border-radius: 8px;
  transition: all 0.2s ease;
}

.comment-item:hover {
  background: #f0f9ff;
}

.comment-body {
  flex: 1;
}

.comment-text {
  color: #333;
  font-size: 14px;
  line-height: 1.6;
  margin-bottom: 10px;
}

.comment-meta {
  display: flex;
  align-items: center;
  gap: 15px;
  font-size: 13px;
  color: #666;
}

.comment-stats {
  display: flex;
  align-items: center;
  gap: 10px;
}

.comment-stats .el-icon {
  color: #999;
}

.comment-time {
  color: #999;
  font-size: 12px;
}

.comment-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
  margin-left: 20px;
}

.pagination-container {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #eee;
}

/* 书签管理对话框样式 */
.bookmark-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
  max-height: 400px;
  overflow-y: auto;
}

.bookmark-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px;
  background: #f9f9f9;
  border-radius: 8px;
  transition: all 0.2s ease;
}

.bookmark-item:hover {
  background: #f0f9ff;
}

.bookmark-cover {
  width: 60px;
  height: 80px;
  border-radius: 4px;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #eee;
  flex-shrink: 0;
}

.bookmark-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.bookmark-cover .el-icon {
  font-size: 32px;
  color: #999;
}

.bookmark-info {
  flex: 1;
  min-width: 0;
}

.bookmark-title {
  font-weight: bold;
  color: #333;
  font-size: 15px;
  margin-bottom: 5px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.bookmark-chapter {
  color: #666;
  font-size: 13px;
  margin-bottom: 5px;
}

.bookmark-time {
  color: #999;
  font-size: 12px;
}

.bookmark-actions {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.empty-bookmarks {
  padding: 40px 0;
  text-align: center;
}

.bookmark-pagination {
  display: flex;
  justify-content: center;
  padding-top: 10px;
  border-top: 1px solid #eee;
}
</style>
