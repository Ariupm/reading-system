<template>
  <div class="comments-page">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-content">
        <h1>评论广场</h1>
        <p>发现精彩书评和笔记感悟，与书友们一起交流互动</p>
      </div>

      <div class="filter-controls">
        <el-select
          v-model="filterType"
          placeholder="评论类型"
          style="width: 150px"
          @change="filterComments"
        >
          <el-option label="全部评论" value="all"></el-option>
          <el-option label="书籍评论" value="book"></el-option>
          <el-option label="笔记评论" value="note"></el-option>
        </el-select>

        <el-select
          v-model="sortBy"
          placeholder="排序方式"
          style="width: 150px; margin-left: 15px"
          @change="sortComments"
        >
          <el-option label="最热门" value="hot"></el-option>
          <el-option label="最新发布" value="latest"></el-option>
          <el-option label="回复最多" value="replies"></el-option>
          <el-option label="评分最高" value="rating"></el-option>
        </el-select>
      </div>
    </div>

    <!-- 评论列表 -->
    <div class="comments-section">

      <div class="comments-list">
        <div
          v-for="comment in displayedComments"
          :key="comment.id"
          class="comment-item"
        >
          <!-- 主评论 -->
          <div class="comment-main">
            <div class="comment-avatar">
              <el-avatar
                :size="48"
                :src="comment.user.avatar"
                :style="{ backgroundColor: getUserColor(comment.user.id) }"
              >
                {{ comment.user.nickname?.charAt(0) || comment.user.username?.charAt(0) }}
              </el-avatar>
            </div>

            <div class="comment-content">
              <div class="comment-header">
                <div class="user-info">
                  <span class="username">{{ comment.user.nickname || comment.user.username }}</span>
                  <el-tag
                    v-if="comment.user.role === 'ADMIN'"
                    size="small"
                    type="danger"
                  >
                    管理员
                  </el-tag>
                  <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
                </div>

                <div class="comment-actions">
                  <el-dropdown @command="handleCommentAction">
                    <el-button circle size="small">
                      <el-icon><More /></el-icon>
                    </el-button>
                    <template #dropdown>
                      <el-dropdown-menu>
                        <el-dropdown-item
                          :command="{action: 'report', commentId: comment.id}"
                          v-if="comment.userId !== userStore.userInfo?.id"
                        >
                          <el-icon><Warning /></el-icon>举报
                        </el-dropdown-item>
                        <el-dropdown-item
                          :command="{action: 'edit', commentId: comment.id}"
                          v-if="comment.userId === userStore.userInfo?.id"
                        >
                          <el-icon><Edit /></el-icon>编辑
                        </el-dropdown-item>
                        <el-dropdown-item
                          :command="{action: 'delete', commentId: comment.id}"
                          v-if="comment.userId === userStore.userInfo?.id || userStore.userInfo?.role === 'ADMIN'"
                        >
                          <el-icon><Delete /></el-icon>删除
                        </el-dropdown-item>
                      </el-dropdown-menu>
                    </template>
                  </el-dropdown>
                </div>
              </div>

              <div class="comment-body">
                <div class="book-reference" v-if="comment.book">
                  <el-tag type="info" size="small">
                    评论图书：{{ comment.book.title }}
                  </el-tag>
                </div>
                <div class="note-reference" v-if="comment.note">
                  <el-tag type="success" size="small">
                    评论笔记：{{ comment.note.title || '无题' }}
                  </el-tag>
                </div>
                <p class="comment-text">{{ comment.content }}</p>

                <!-- 评分显示 -->
                <div class="comment-rating" v-if="comment.rating && comment.rating > 0">
                  <span>评分：</span>
                  <el-rate
                    v-model="comment.rating"
                    disabled
                    size="small"
                  />
                </div>
              </div>

              <div class="comment-footer">
                <div class="comment-interactions">
                  <el-button
                    link
                    :type="comment.liked ? 'danger' : 'default'"
                    @click="toggleLike(comment)"
                    :loading="comment.likeLoading"
                  >
                    <HeartIcon :filled="comment.liked" :className="comment.liked ? 'heart-icon liked' : 'heart-icon'" />
                    {{ comment.likes }} 赞
                  </el-button>

                  <el-button
                    link
                    @click="toggleReplies(comment)"
                  >
                    <el-icon><ChatLineSquare /></el-icon>
                    {{ comment.replyCount }} 回复
                  </el-button>

                  <el-button
                    link
                    @click="shareComment(comment)"
                  >
                    <el-icon><Share /></el-icon>
                    分享
                  </el-button>

                  <el-button
                    link
                    @click="toggleMainReplyForm(comment)"
                  >
                    回复
                  </el-button>
                </div>
              </div>

              <!-- 主评论的回复表单 -->
              <div
                v-if="comment.showMainReplyForm"
                class="reply-form"
              >
                <el-input
                  v-model="comment.mainReplyContent"
                  type="textarea"
                  :rows="3"
                  placeholder="写下您的回复..."
                  maxlength="500"
                  show-word-limit
                />
                <div class="reply-form-actions">
                  <el-button @click="cancelMainReplyForm(comment)">取消</el-button>
                  <el-button
                    type="primary"
                    @click="submitMainReply(comment)"
                    :loading="comment.mainReplyLoading"
                  >
                    发布回复
                  </el-button>
                </div>
              </div>
            </div>
          </div>

          <!-- 回复区域 -->
          <div
            v-if="comment.showReplies"
            class="comment-replies"
          >
            <!-- 回复列表 -->
            <div
              v-for="reply in comment.replies"
              :key="reply.id"
              class="reply-item"
            >
              <div class="reply-avatar">
                <el-avatar
                  :size="36"
                  :src="reply.user.avatar"
                  :style="{ backgroundColor: getUserColor(reply.user.id) }"
                >
                  {{ reply.user.nickname?.charAt(0) || reply.user.username?.charAt(0) }}
                </el-avatar>
              </div>

              <div class="reply-content">
                <div class="reply-header">
                  <span class="username">{{ reply.user.nickname || reply.user.username }}</span>
                  <span class="reply-time">{{ formatTime(reply.createTime) }}</span>
                </div>
                <p class="reply-text">
                  {{ reply.content }}
                </p>
                <div class="reply-actions">
                  <el-button
                    link
                    size="small"
                    :type="reply.liked ? 'danger' : 'default'"
                    @click="toggleReplyLike(reply)"
                    :loading="reply.likeLoading"
                  >
                    <HeartIcon :filled="reply.liked" :className="reply.liked ? 'heart-icon liked' : 'heart-icon'" />
                    {{ reply.likes }}
                  </el-button>
                  <el-button
                    link
                    size="small"
                    @click="toggleReplyForm(reply)"
                  >
                    回复
                  </el-button>
                </div>

                <!-- 回复表单 - 显示在当前回复下方 -->
                <div
                  v-if="reply.showReplyForm"
                  class="reply-form"
                >
                  <el-input
                    v-model="reply.replyContent"
                    type="textarea"
                    :rows="3"
                    placeholder="写下您的回复..."
                    maxlength="500"
                    show-word-limit
                  />
                  <div class="reply-form-actions">
                    <el-button @click="cancelReplyForm(reply)">取消</el-button>
                    <el-button
                      type="primary"
                      @click="submitNestedReply(comment, reply)"
                      :loading="reply.replyLoading"
                    >
                      发布回复
                    </el-button>
                  </div>
                </div>

                <!-- 子回复列表（嵌套回复） -->
                <div
                  v-if="reply.childReplies && reply.childReplies.length > 0"
                  class="child-replies"
                >
                  <div
                    v-for="childReply in reply.childReplies"
                    :key="childReply.id"
                    class="child-reply-item"
                  >
                    <div class="child-reply-avatar">
                      <el-avatar
                        :size="32"
                        :src="childReply.user.avatar"
                        :style="{ backgroundColor: getUserColor(childReply.user.id) }"
                      >
                        {{ childReply.user.nickname?.charAt(0) || childReply.user.username?.charAt(0) }}
                      </el-avatar>
                    </div>
                    <div class="child-reply-content">
                      <div class="child-reply-header">
                        <span class="child-reply-username">{{ childReply.user.nickname || childReply.user.username }}</span>
                        <span class="child-reply-time">{{ formatTime(childReply.createTime) }}</span>
                      </div>
                      <p class="child-reply-text">
                        {{ childReply.content }}
                      </p>
                      <div class="child-reply-actions">
                        <el-button
                          link
                          size="small"
                          :type="childReply.liked ? 'danger' : 'default'"
                          @click="toggleChildReplyLike(childReply)"
                          :loading="childReply.likeLoading"
                        >
                          <HeartIcon :filled="childReply.liked" :className="childReply.liked ? 'heart-icon liked' : 'heart-icon'" />
                          {{ childReply.likes }}
                        </el-button>
                        <el-button
                          link
                          size="small"
                          @click="toggleChildReplyForm(childReply, reply)"
                        >
                          回复
                        </el-button>
                      </div>

                      <!-- 子回复的表单 -->
                      <div
                        v-if="childReply.showReplyForm"
                        class="reply-form"
                      >
                        <el-input
                          v-model="childReply.replyContent"
                          type="textarea"
                          :rows="2"
                          placeholder="写下您的回复..."
                          maxlength="500"
                          show-word-limit
                        />
                        <div class="reply-form-actions">
                          <el-button @click="cancelChildReplyForm(childReply)">取消</el-button>
                          <el-button
                            type="primary"
                            @click="submitChildReply(comment, reply, childReply)"
                            :loading="childReply.replyLoading"
                          >
                            发布回复
                          </el-button>
                        </div>
                      </div>

                      <!-- 更深层的子回复（递归） -->
                      <div
                        v-if="childReply.childReplies && childReply.childReplies.length > 0"
                        class="deeper-replies"
                      >
                        <div
                          v-for="deeperReply in childReply.childReplies"
                          :key="deeperReply.id"
                          class="deeper-reply-item"
                        >
                          <div class="deeper-reply-avatar">
                            <el-avatar
                              :size="28"
                              :src="deeperReply.user.avatar"
                              :style="{ backgroundColor: getUserColor(deeperReply.user.id) }"
                            >
                              {{ deeperReply.user.nickname?.charAt(0) || deeperReply.user.username?.charAt(0) }}
                            </el-avatar>
                          </div>
                          <div class="deeper-reply-content">
                            <div class="deeper-reply-header">
                              <span class="deeper-reply-username">{{ deeperReply.user.nickname || deeperReply.user.username }}</span>
                              <span class="deeper-reply-time">{{ formatTime(deeperReply.createTime) }}</span>
                            </div>
                            <p class="deeper-reply-text">
                              {{ deeperReply.content }}
                            </p>
                            <div class="deeper-reply-actions">
                              <el-button
                                link
                                size="small"
                                :type="deeperReply.liked ? 'danger' : 'default'"
                                @click="toggleDeeperReplyLike(deeperReply)"
                                :loading="deeperReply.likeLoading"
                              >
                                <HeartIcon :filled="deeperReply.liked" :className="deeperReply.liked ? 'heart-icon liked' : 'heart-icon'" />
                                {{ deeperReply.likes }}
                              </el-button>
                              <el-button
                                link
                                size="small"
                                @click="toggleDeeperReplyForm(deeperReply, childReply)"
                              >
                                回复
                              </el-button>
                            </div>

                            <!-- 更深层子回复的表单 -->
                            <div
                              v-if="deeperReply.showReplyForm"
                              class="reply-form"
                            >
                              <el-input
                                v-model="deeperReply.replyContent"
                                type="textarea"
                                :rows="2"
                                placeholder="写下您的回复..."
                                maxlength="500"
                                show-word-limit
                              />
                              <div class="reply-form-actions">
                                <el-button @click="cancelDeeperReplyForm(deeperReply)">取消</el-button>
                                <el-button
                                  type="primary"
                                  @click="submitDeeperReply(comment, reply, childReply, deeperReply)"
                                  :loading="deeperReply.replyLoading"
                                >
                                  发布回复
                                </el-button>
                              </div>
                            </div>
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <!-- 显示更多回复按钮 -->
            <div class="load-more-replies" v-if="comment.replyCount > comment.replies.length">
              <el-button
                link
                @click="loadMoreReplies(comment)"
                :loading="comment.loadRepliesLoading"
              >
                查看更多回复 ({{ comment.replyCount - comment.replies.length }} 条)
              </el-button>
            </div>
          </div>
        </div>

        <!-- 分页 -->
        <div class="pagination-container">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50, 100]"
            :total="totalComments"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
          />
        </div>

        <!-- 无评论提示 -->
        <div v-if="displayedComments.length === 0 && totalComments === 0" class="no-comments">
          <el-empty description="暂无评论">
            <el-button
              type="primary"
              @click="showCreateDialog = true"
              v-if="userStore.isLogin"
            >
              发表第一条评论
            </el-button>
          </el-empty>
        </div>
      </div>
    </div>

    <!-- 发表评论对话框 -->
    <el-dialog
      v-model="showCreateDialog"
      title="发表评论"
      width="600px"
      :before-close="handleDialogClose"
    >
      <el-form
        :model="commentForm"
        :rules="commentRules"
        ref="commentFormRef"
        label-width="80px"
      >
        <el-form-item label="选择图书" prop="bookId">
          <el-select
            v-model="commentForm.bookId"
            filterable
            remote
            reserve-keyword
            placeholder="请选择要评论的图书"
            :remote-method="searchBooks"
            :loading="searchLoading"
            style="width: 100%"
          >
            <el-option
              v-for="book in bookOptions"
              :key="book.id"
              :label="book.title + ' - ' + book.author"
              :value="book.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="评分" prop="rating">
          <el-rate
            v-model="commentForm.rating"
            :max="5"
            allow-half
            show-text
            show-score
          />
        </el-form-item>

        <el-form-item label="评论内容" prop="content">
          <el-input
            v-model="commentForm.content"
            type="textarea"
            :rows="6"
            placeholder="分享您的阅读心得和感想..."
            maxlength="1000"
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showCreateDialog = false">取消</el-button>
          <el-button
            type="primary"
            @click="submitComment"
            :loading="submitLoading"
          >
            发表评论
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { bookApi, commentApi, commentSquareApi } from '@/utils/api'
import HeartIcon from '@/components/HeartIcon.vue'

const userStore = useUserStore()

// 响应式数据
const filterType = ref('all')
const sortBy = ref('hot')
const showCreateDialog = ref(false)
const searchLoading = ref(false)
const submitLoading = ref(false)

// 表单引用
const commentFormRef = ref()

// 评论表单
const commentForm = reactive({
  bookId: '',
  rating: 0,
  content: ''
})

// 表单验证规则
const commentRules = {
  bookId: [
    { required: true, message: '请选择图书', trigger: 'change' }
  ],
  content: [
    { required: true, message: '请输入评论内容', trigger: 'blur' },
    { min: 10, message: '评论内容至少 10 个字', trigger: 'blur' }
  ]
}

// 评论列表
const comments = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const totalComments = ref(0)

// 图书选项
const bookOptions = ref([])

// 加载评论列表
const loadComments = async () => {
  try {
    const params = {
      pageNum: currentPage.value,
      pageSize: pageSize.value,
      type: filterType.value !== 'all' ? filterType.value : undefined,
      sortBy: sortBy.value
    }
    const response = await commentSquareApi.getList(params)
    if (response.code === 200 && response.data) {
      // 处理评论数据，添加前端所需的状态字段
      const commentsData = (response.data.records || []).map(comment => ({
        id: comment.id,
        userId: comment.userId,
        bookId: comment.bookId,
        noteId: comment.noteId,
        content: comment.content,
        rating: comment.rating || 0,
        likes: comment.likeCount || 0,
        liked: false,
        likeLoading: false,
        replyCount: comment.replyCount || 0,
        replies: [],
        showReplies: false,
        showMainReplyForm: false,  // 主评论回复表单显示状态
        mainReplyContent: '',  // 主评论回复内容
        mainReplyLoading: false,  // 主评论回复提交状态
        createTime: comment.createdTime,
        // 用户信息
        user: {
          id: comment.userId,
          username: comment.userNickname || '',
          nickname: comment.userNickname || '',
          avatar: comment.userAvatar || '',
          role: comment.userRole || 'USER'
        },
        // 图书信息（如果有）
        book: comment.book ? {
          id: comment.bookId,
          title: comment.book.title,
          author: comment.book.author,
          cover: comment.book.coverImage
        } : null,
        // 笔记信息（如果有）
        note: comment.note ? {
          id: comment.note.id,
          title: comment.note.title,
          content: comment.note.content
        } : null
      }))
      comments.value = commentsData
      totalComments.value = response.data.total || 0

      // 如果已登录，获取每条评论的点赞状态
      if (userStore.isLogin) {
        await loadLikeStatus(commentsData)
      }
    }
  } catch (error) {
    console.error('加载评论失败:', error)
    ElMessage.error('加载评论失败')
  }
}

// 批量获取点赞状态
const loadLikeStatus = async (commentsData) => {
  for (const comment of commentsData) {
    try {
      const response = await commentApi.checkLike(comment.id)
      if (response.code === 200 && response.data) {
        comment.liked = response.data.hasLiked || false
        comment.likes = response.data.likeCount || comment.likes
      }
    } catch (error) {
      console.error(`获取评论${comment.id}点赞状态失败:`, error)
    }
  }
}

// 计算属性
const displayedComments = computed(() => {
  return comments.value
})

// 方法
const formatTime = (timeString) => {
  if (!timeString) return ''
  const date = new Date(timeString)
  if (isNaN(date.getTime())) return '未知时间'

  const now = new Date()
  const diff = now - date

  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  return date.toLocaleDateString('zh-CN')
}

const getUserColor = (userId) => {
  const colors = ['#8b4513', '#98fb98', '#ffa500', '#ff6347', '#4169e1']
  return colors[userId % colors.length]
}

const filterComments = () => {
  currentPage.value = 1
  loadComments()
}

const sortComments = () => {
  currentPage.value = 1
  loadComments()
}

const toggleLike = async (comment) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }

  comment.likeLoading = true
  try {
    if (comment.liked) {
      await commentApi.unlike(comment.id)
      comment.liked = false
      comment.likes--
      ElMessage.success('已取消点赞')
    } else {
      await commentApi.like(comment.id)
      comment.liked = true
      comment.likes++
      ElMessage.success('点赞成功')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  } finally {
    comment.likeLoading = false
  }
}

const toggleReplyLike = async (reply) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }

  reply.likeLoading = true
  try {
    if (reply.liked) {
      await commentApi.unlike(reply.id)
      reply.liked = false
      reply.likes--
      ElMessage.success('已取消点赞')
    } else {
      await commentApi.like(reply.id)
      reply.liked = true
      reply.likes++
      ElMessage.success('点赞成功')
    }
  } catch (error) {
    console.error('点赞回复失败:', error)
    ElMessage.error('操作失败')
  } finally {
    reply.likeLoading = false
  }
}

const toggleReplies = (comment) => {
  comment.showReplies = !comment.showReplies
  if (comment.showReplies && comment.replies.length === 0) {
    loadReplies(comment)
  }
}

// 递归处理子回复数据
const processChildReplies = (replies) => {
  if (!replies || replies.length === 0) return []

  return replies.map(reply => ({
    id: reply.id,
    userId: reply.userId,
    user: {
      id: reply.userId,
      username: reply.userNickname || '',
      nickname: reply.userNickname || '',
      avatar: reply.userAvatar || ''
    },
    content: reply.content,
    replyToNickname: reply.replyToNickname || null,
    likes: reply.likeCount || 0,
    liked: false,
    likeLoading: false,
    createTime: reply.createdTime,
    // 回复表单相关字段
    showReplyForm: false,
    replyContent: '',
    parentReply: null,
    replyLoading: false,
    // 子回复
    childReplies: processChildReplies(reply.childReplies)
  }))
}

const loadReplies = async (comment) => {
  comment.loadRepliesLoading = true
  try {
    const response = await commentApi.getReplies(comment.id, 1, 20)
    if (response.code === 200 && response.data) {
      // 处理回复数据，添加前端所需的状态字段
      comment.replies = (response.data.list || []).map(reply => ({
        id: reply.id,
        userId: reply.userId,
        user: {
          id: reply.userId,
          username: reply.userNickname || '',
          nickname: reply.userNickname || '',
          avatar: reply.userAvatar || ''
        },
        content: reply.content,
        replyToNickname: reply.replyToNickname || null,  // 回复对象的昵称
        likes: reply.likeCount || 0,
        liked: false,
        likeLoading: false,
        createTime: reply.createdTime,
        // 回复表单相关字段
        showReplyForm: false,
        replyContent: '',
        parentReply: null,
        replyLoading: false,
        // 子回复
        childReplies: processChildReplies(reply.childReplies)
      }))
    }
  } catch (error) {
    console.error('加载回复失败:', error)
    ElMessage.error('加载回复失败')
  } finally {
    comment.loadRepliesLoading = false
  }
}

// 切换主评论回复表单显示状态
const toggleMainReplyForm = (comment) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }
  comment.showMainReplyForm = !comment.showMainReplyForm
  if (comment.showMainReplyForm) {
    comment.mainReplyContent = ''
  }
}

// 取消主评论回复
const cancelMainReplyForm = (comment) => {
  comment.showMainReplyForm = false
  comment.mainReplyContent = ''
}

// 提交主评论回复
const submitMainReply = async (comment) => {
  if (!comment.mainReplyContent.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  comment.mainReplyLoading = true
  try {
    const data = {
      content: comment.mainReplyContent.trim()
    }
    // 回复主评论，不需要传递 parentId

    const response = await commentApi.replyComment(comment.id, data)

    if (response.code === 200) {
      // 重新加载回复列表以获取最新数据
      await loadReplies(comment)
      cancelMainReplyForm(comment)
      ElMessage.success('回复发表成功')
      comment.replyCount++
    }
  } catch (error) {
    console.error('发表回复失败:', error)
    ElMessage.error('发表回复失败')
  } finally {
    comment.mainReplyLoading = false
  }
}

// 切换回复表单显示状态
const toggleReplyForm = (reply) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }
  reply.showReplyForm = !reply.showReplyForm
  if (reply.showReplyForm) {
    reply.replyContent = ''
    reply.parentReply = reply
  }
}

// 取消回复表单
const cancelReplyForm = (reply) => {
  reply.showReplyForm = false
  reply.replyContent = ''
  reply.parentReply = null
}

// 提交嵌套回复（回复某条回复）
const submitNestedReply = async (comment, reply) => {
  if (!reply.replyContent.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  reply.replyLoading = true
  try {
    const data = {
      content: reply.replyContent.trim()
    }
    // 回复某条回复，传递 parentId
    if (reply.parentReply) {
      data.parentId = reply.parentReply.id
    }

    const response = await commentApi.replyComment(comment.id, data)

    if (response.code === 200) {
      // 重新加载回复列表以获取最新数据
      await loadReplies(comment)
      cancelReplyForm(reply)
      ElMessage.success('回复发表成功')
    }
  } catch (error) {
    console.error('发表回复失败:', error)
    ElMessage.error('发表回复失败')
  } finally {
    reply.replyLoading = false
  }
}

// 子回复相关方法

// 切换子回复表单显示状态
const toggleChildReplyForm = (childReply, parentReply) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }
  childReply.showReplyForm = !childReply.showReplyForm
  if (childReply.showReplyForm) {
    childReply.replyContent = ''
    childReply.parentReply = parentReply
  }
}

// 取消子回复表单
const cancelChildReplyForm = (childReply) => {
  childReply.showReplyForm = false
  childReply.replyContent = ''
  childReply.parentReply = null
}

// 提交子回复（回复某条子回复）
const submitChildReply = async (comment, parentReply, childReply) => {
  if (!childReply.replyContent.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  childReply.replyLoading = true
  try {
    const data = {
      content: childReply.replyContent.trim(),
      parentId: childReply.parentReply ? childReply.parentReply.id : parentReply.id
    }

    const response = await commentApi.replyComment(comment.id, data)

    if (response.code === 200) {
      await loadReplies(comment)
      cancelChildReplyForm(childReply)
      ElMessage.success('回复发表成功')
    }
  } catch (error) {
    console.error('发表回复失败:', error)
    ElMessage.error('发表回复失败')
  } finally {
    childReply.replyLoading = false
  }
}

// 切换更深层子回复表单
const toggleDeeperReplyForm = (deeperReply, parentReply) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }
  deeperReply.showReplyForm = !deeperReply.showReplyForm
  if (deeperReply.showReplyForm) {
    deeperReply.replyContent = ''
    deeperReply.parentReply = parentReply
  }
}

// 取消更深层子回复表单
const cancelDeeperReplyForm = (deeperReply) => {
  deeperReply.showReplyForm = false
  deeperReply.replyContent = ''
  deeperReply.parentReply = null
}

// 提交更深层子回复
const submitDeeperReply = async (comment, parentReply, childReply, deeperReply) => {
  if (!deeperReply.replyContent.trim()) {
    ElMessage.warning('请输入回复内容')
    return
  }

  deeperReply.replyLoading = true
  try {
    const data = {
      content: deeperReply.replyContent.trim(),
      parentId: deeperReply.parentReply ? deeperReply.parentReply.id : childReply.id
    }

    const response = await commentApi.replyComment(comment.id, data)

    if (response.code === 200) {
      await loadReplies(comment)
      cancelDeeperReplyForm(deeperReply)
      ElMessage.success('回复发表成功')
    }
  } catch (error) {
    console.error('发表回复失败:', error)
    ElMessage.error('发表回复失败')
  } finally {
    deeperReply.replyLoading = false
  }
}

// 子回复点赞
const toggleChildReplyLike = async (childReply) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }

  childReply.likeLoading = true
  try {
    if (childReply.liked) {
      await commentApi.unlike(childReply.id)
      childReply.liked = false
      childReply.likes--
      ElMessage.success('已取消点赞')
    } else {
      await commentApi.like(childReply.id)
      childReply.liked = true
      childReply.likes++
      ElMessage.success('点赞成功')
    }
  } catch (error) {
    console.error('点赞回复失败:', error)
    ElMessage.error('操作失败')
  } finally {
    childReply.likeLoading = false
  }
}

// 更深层子回复点赞
const toggleDeeperReplyLike = async (deeperReply) => {
  if (!userStore.isLogin) {
    ElMessage.warning('请先登录')
    return
  }

  deeperReply.likeLoading = true
  try {
    if (deeperReply.liked) {
      await commentApi.unlike(deeperReply.id)
      deeperReply.liked = false
      deeperReply.likes--
      ElMessage.success('已取消点赞')
    } else {
      await commentApi.like(deeperReply.id)
      deeperReply.liked = true
      deeperReply.likes++
      ElMessage.success('点赞成功')
    }
  } catch (error) {
    console.error('点赞回复失败:', error)
    ElMessage.error('操作失败')
  } finally {
    deeperReply.likeLoading = false
  }
}

const loadMoreReplies = async (comment) => {
  comment.loadRepliesLoading = true
  try {
    // 加载更多回复（第二页）
    const pageNum = Math.floor(comment.replies.length / 20) + 2
    const response = await commentApi.getReplies(comment.id, pageNum, 20)
    if (response.code === 200 && response.data) {
      const newReplies = (response.data.list || []).map(reply => ({
        id: reply.id,
        userId: reply.userId,
        user: {
          id: reply.userId,
          username: reply.userNickname || '',
          nickname: reply.userNickname || '',
          avatar: reply.userAvatar || ''
        },
        content: reply.content,
        replyToNickname: reply.replyToNickname || null,  // 回复对象的昵称
        likes: reply.likeCount || 0,
        liked: false,
        likeLoading: false,
        createTime: reply.createdTime,
        // 回复表单相关字段
        showReplyForm: false,
        replyContent: '',
        parentReply: null,
        replyLoading: false
      }))
      comment.replies.push(...newReplies)
    }
  } catch (error) {
    console.error('加载更多回复失败:', error)
    ElMessage.error('加载更多回复失败')
  } finally {
    comment.loadRepliesLoading = false
  }
}

// 分页处理函数
const handleSizeChange = (newSize) => {
  pageSize.value = newSize
  currentPage.value = 1
  loadComments()
}

const handlePageChange = (newPage) => {
  currentPage.value = newPage
  loadComments()
  // 滚动到页面顶部
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const searchBooks = async (query) => {
  if (!query) {
    bookOptions.value = []
    return
  }

  searchLoading.value = true
  try {
    const response = await bookApi.searchBooks({ keyword: query })
    if (response.code === 200 && response.data) {
      bookOptions.value = response.data.records || []
    }
  } catch (error) {
    bookOptions.value = []
  } finally {
    searchLoading.value = false
  }
}

const submitComment = async () => {
  if (!commentFormRef.value) return

  await commentFormRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        await bookApi.addBookComment(commentForm.bookId, {
          content: commentForm.content,
          rating: commentForm.rating
        })

        showCreateDialog.value = false

        // 重置表单
        commentForm.bookId = ''
        commentForm.rating = 0
        commentForm.content = ''

        ElMessage.success('评论发表成功')
        loadComments()
      } catch (error) {
        ElMessage.error('发表评论失败')
      } finally {
        submitLoading.value = false
      }
    }
  })
}

const handleDialogClose = (done) => {
  if (commentForm.content || commentForm.rating > 0) {
    ElMessageBox.confirm('确定要关闭吗？未保存的内容将会丢失')
      .then(() => {
        commentForm.bookId = ''
        commentForm.rating = 0
        commentForm.content = ''
        done()
      })
      .catch(() => {})
  } else {
    done()
  }
}

const handleCommentAction = async ({ action, commentId }) => {
  const comment = comments.value.find(c => c.id === commentId)
  if (!comment) return

  switch (action) {
    case 'report':
      try {
        await commentApi.report(commentId, '内容不当')
        ElMessage.success('举报已提交，感谢你的反馈')
      } catch (error) {
        console.error('举报失败:', error)
        ElMessage.error('举报失败')
      }
      break
    case 'edit':
      ElMessage.info('编辑功能开发中')
      break
    case 'delete':
      try {
        await ElMessageBox.confirm('确定要删除这条评论吗？', '删除确认', {
          type: 'warning'
        })
        await commentApi.deleteMyComment(commentId)
        const index = comments.value.findIndex(c => c.id === commentId)
        if (index > -1) {
          comments.value.splice(index, 1)
          totalComments.value--
          ElMessage.success('删除成功')
        }
      } catch (error) {
        if (error !== 'cancel') {
          console.error('删除失败:', error)
          ElMessage.error('删除失败')
        }
        // 用户取消删除
      }
      break
  }
}

const shareComment = (comment) => {
  const commentUrl = `${window.location.origin}/comments#${comment.id}`
  navigator.clipboard.writeText(commentUrl).then(() => {
    ElMessage.success('链接已复制到剪贴板')
  })
}

onMounted(() => {
  loadComments()
})
</script>

<style scoped>
.comments-page {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding: 25px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.header-content h1 {
  color: #8b4513;
  margin: 0 0 10px 0;
  font-size: 28px;
}

.header-content p {
  color: #666;
  margin: 0;
  font-size: 16px;
}

.comments-section {
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.comments-list {
  padding: 20px;
}

.comment-item {
  padding: 25px 0;
  border-bottom: 1px solid #f0f0f0;
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-main {
  display: flex;
  gap: 15px;
}

.comment-avatar {
  flex-shrink: 0;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.username {
  font-weight: bold;
  color: #333;
}

.comment-time {
  color: #999;
  font-size: 14px;
}

.comment-body {
  margin-bottom: 20px;
}

.book-reference {
  margin-bottom: 10px;
}

.note-reference {
  margin-bottom: 10px;
}

.comment-text {
  color: #333;
  line-height: 1.6;
  margin: 10px 0;
  white-space: pre-wrap;
}

.comment-rating {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 10px;
  color: #666;
  font-size: 14px;
}

.comment-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.comment-interactions {
  display: flex;
  gap: 20px;
}

.comment-replies {
  margin-top: 25px;
  margin-left: 63px;
  border-left: 2px solid #f0f0f0;
  padding-left: 20px;
}

.reply-item {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  padding: 15px;
  background: #f9f9f9;
  border-radius: 8px;
}

.reply-avatar {
  flex-shrink: 0;
}

.reply-content {
  flex: 1;
}

.reply-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
}

.reply-header .username {
  font-weight: 500;
  color: #666;
  font-size: 14px;
}

.reply-time {
  color: #999;
  font-size: 12px;
}

.reply-text {
  color: #333;
  line-height: 1.5;
  margin: 8px 0;
  font-size: 14px;
}

.reply-actions {
  display: flex;
  gap: 15px;
  margin-top: 10px;
}

.reply-form {
  margin-top: 20px;
  padding: 20px;
  background: #f9f9f9;
  border-radius: 8px;
}

.reply-form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 15px;
}

.load-more-replies {
  margin-top: 15px;
  text-align: center;
}

/* 子回复样式 */
.child-replies {
  margin-top: 15px;
  margin-left: 48px;
  border-left: 2px solid #e0e0e0;
  padding-left: 15px;
}

.child-reply-item {
  display: flex;
  gap: 10px;
  margin-bottom: 15px;
  padding: 12px;
  background: #f5f5f5;
  border-radius: 6px;
}

.child-reply-avatar {
  flex-shrink: 0;
}

.child-reply-content {
  flex: 1;
}

.child-reply-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.child-reply-username {
  font-weight: 500;
  color: #666;
  font-size: 13px;
}

.child-reply-time {
  color: #999;
  font-size: 11px;
}

.child-reply-text {
  color: #333;
  line-height: 1.5;
  margin: 6px 0;
  font-size: 13px;
}

.child-reply-text .reply-to {
  color: #8b4513;
  font-size: 12px;
}

.child-reply-actions {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

/* 更深层子回复样式 */
.deeper-replies {
  margin-top: 10px;
  margin-left: 32px;
  border-left: 2px solid #d0d0d0;
  padding-left: 12px;
}

.deeper-reply-item {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  padding: 10px;
  background: #fafafa;
  border-radius: 5px;
}

.deeper-reply-avatar {
  flex-shrink: 0;
}

.deeper-reply-content {
  flex: 1;
}

.deeper-reply-header {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 5px;
}

.deeper-reply-username {
  font-weight: 500;
  color: #666;
  font-size: 12px;
}

.deeper-reply-time {
  color: #999;
  font-size: 10px;
}

.deeper-reply-text {
  color: #333;
  line-height: 1.4;
  margin: 5px 0;
  font-size: 12px;
}

.deeper-reply-text .reply-to {
  color: #8b4513;
  font-size: 11px;
}

.deeper-reply-actions {
  display: flex;
  gap: 10px;
  margin-top: 6px;
}

.pagination-container {
  display: flex;
  justify-content: center;
  padding: 30px 0;
}

.no-comments {
  text-align: center;
  padding: 60px 20px;
}

:deep(.el-rate__icon) {
  font-size: 16px;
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
}

:deep(.el-textarea__inner) {
  font-size: 15px;
  line-height: 1.6;
}
</style>
