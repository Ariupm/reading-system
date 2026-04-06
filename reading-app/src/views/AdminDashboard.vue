<template>
  <div class="admin-dashboard">
    <!-- 页面标题 -->
    <div class="dashboard-header">
      <h1>📊 管理仪表板</h1>
      <p>系统运行状态和关键指标概览</p>
    </div>

    <!-- 系统状态卡片 -->
    <div class="status-cards">
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="status-card online">
            <div class="card-icon">
              <el-icon><SuccessFilled /></el-icon>
            </div>
            <div class="card-content">
              <div class="card-title">系统状态</div>
              <div class="card-value">正常运行</div>
              <div class="card-desc">服务稳定</div>
            </div>
          </div>
        </el-col>
        
        <el-col :span="6">
          <div class="status-card users">
            <div class="card-icon">
              <el-icon><User /></el-icon>
            </div>
            <div class="card-content">
              <div class="card-title">在线用户</div>
              <div class="card-value">{{ systemStats.onlineUsers }}</div>
              <div class="card-desc">{{ systemStats.onlineUsers }} 人在线</div>
            </div>
          </div>
        </el-col>
        
        <el-col :span="6">
          <div class="status-card books">
            <div class="card-icon">
              <el-icon><Collection /></el-icon>
            </div>
            <div class="card-content">
              <div class="card-title">图书总量</div>
              <div class="card-value">{{ systemStats.totalBooks }}</div>
              <div class="card-desc">{{ systemStats.newBooksToday }} 本今日新增</div>
            </div>
          </div>
        </el-col>
        
        <el-col :span="6">
          <div class="status-card performance">
            <div class="card-icon">
              <el-icon><Speed /></el-icon>
            </div>
            <div class="card-content">
              <div class="card-title">系统性能</div>
              <div class="card-value">{{ systemStats.responseTime }}ms</div>
              <div class="card-desc">平均响应时间</div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 数据概览 -->
    <div class="data-overview">
      <el-row :gutter="20">
        <!-- 用户统计 -->
        <el-col :span="12">
          <div class="overview-card">
            <div class="card-header">
              <h3>👥 用户统计</h3>
              <el-button link type="primary">查看详情</el-button>
            </div>
            <div class="card-body">
              <div class="stats-grid">
                <div class="stat-item">
                  <div class="stat-label">总用户数</div>
                  <div class="stat-value">{{ userStats.total }}</div>
                  <div class="stat-trend" :class="getTrendClass(userStats.increaseRate)">
                    {{ getTrendIcon(userStats.increaseRate) }} {{ Math.abs(userStats.increaseRate) }}%
                  </div>
                </div>
                <div class="stat-item">
                  <div class="stat-label">活跃用户</div>
                  <div class="stat-value">{{ userStats.active }}</div>
                  <div class="stat-trend" :class="getTrendClass(userStats.activeRate)">
                    {{ getTrendIcon(userStats.activeRate) }} {{ Math.abs(userStats.activeRate) }}%
                  </div>
                </div>
                <div class="stat-item">
                  <div class="stat-label">今日新增</div>
                  <div class="stat-value">{{ userStats.todayNew }}</div>
                  <div class="stat-trend" :class="getTrendClass(calculateTodayNewRate())">
                    {{ getTrendIcon(calculateTodayNewRate()) }} {{ Math.abs(calculateTodayNewRate()) }}%
                  </div>
                </div>
                <div class="stat-item">
                  <div class="stat-label">用户留存</div>
                  <div class="stat-value">{{ userStats.retention }}%</div>
                  <div class="stat-trend" :class="getTrendClass(userStats.retention - 50)">
                    {{ getTrendIcon(userStats.retention - 50) }} {{ Math.abs(userStats.retention - 50).toFixed(1) }}%
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-col>

        <!-- 图书统计 -->
        <el-col :span="12">
          <div class="overview-card">
            <div class="card-header">
              <h3>📚 图书统计</h3>
              <el-button link type="primary">查看详情</el-button>
            </div>
            <div class="card-body">
              <div class="stats-grid">
                <div class="stat-item">
                  <div class="stat-label">图书总数</div>
                  <div class="stat-value">{{ bookStats.total }}</div>
                  <div class="stat-trend" :class="getTrendClass(bookStats.increaseRate)">
                    {{ getTrendIcon(bookStats.increaseRate) }} {{ Math.abs(bookStats.increaseRate) }}%
                  </div>
                </div>
                <div class="stat-item">
                  <div class="stat-label">本月新增</div>
                  <div class="stat-value">{{ bookStats.monthlyNew }}</div>
                  <div class="stat-trend" :class="getTrendClass(calculateMonthlyNewRate())">
                    {{ getTrendIcon(calculateMonthlyNewRate()) }} {{ Math.abs(calculateMonthlyNewRate()) }}%
                  </div>
                </div>
                <div class="stat-item">
                  <div class="stat-label">审核中</div>
                  <div class="stat-value">{{ bookStats.pending }}</div>
                  <div class="stat-trend" :class="getTrendClass(calculatePendingRate())">
                    {{ getTrendIcon(calculatePendingRate()) }} {{ Math.abs(calculatePendingRate()) }}%
                  </div>
                </div>
                <div class="stat-item">
                  <div class="stat-label">平均评分</div>
                  <div class="stat-value">{{ bookStats.avgRating }}</div>
                  <div class="stat-trend" :class="getTrendClass(bookStats.ratingChange)">
                    {{ getTrendIcon(bookStats.ratingChange) }} {{ Math.abs(bookStats.ratingChange) }}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 图表区域 -->
    <div class="charts-section">
      <el-row :gutter="20">
        <!-- 用户增长趋势 -->
        <el-col :span="12">
          <div class="chart-card">
            <div class="card-header">
              <h3>📈 用户增长趋势</h3>
              <el-select v-model="userChartPeriod" style="width: 120px" @change="handlePeriodChange">
                <el-option label="近7天" value="7d"></el-option>
                <el-option label="近30天" value="30d"></el-option>
                <el-option label="近90天" value="90d"></el-option>
              </el-select>
            </div>
            <div class="chart-container" ref="userChartRef">
              <!-- 用户增长趋势图表 -->
            </div>
          </div>
        </el-col>

        <!-- 图书分类分布 -->
        <el-col :span="12">
          <div class="chart-card">
            <div class="card-header">
              <h3>📊 图书分类分布</h3>
            </div>
            <div class="chart-container" ref="categoryChartRef">
              <!-- 图书分类分布图表 -->
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <!-- 最近活动 -->
    <div class="recent-activities">
      <el-row :gutter="20">
        <!-- 待处理事项 -->
        <el-col :span="12">
          <div class="activity-card">
            <div class="card-header">
              <h3>📋 待处理事项</h3>
            </div>
            <div class="card-body">
              <div class="todo-list">
                <div 
                  v-for="todo in todos" 
                  :key="todo.id"
                  class="todo-item"
                  :class="todo.priority"
                >
                  <div class="todo-content">
                    <div class="todo-title">{{ todo.title }}</div>
                    <div class="todo-desc">{{ todo.description }}</div>
                  </div>
                  <div class="todo-actions">
                    <el-button 
                      size="small" 
                      :type="todo.priority === 'high' ? 'danger' : 'primary'"
                      @click="handleTodo(todo)"
                    >
                      处理
                    </el-button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-col>

        <!-- 系统日志 -->
        <el-col :span="12">
          <div class="activity-card">
            <div class="card-header">
              <h3>📝 系统日志</h3>
              <el-button link type="primary" @click="viewAllLogs">查看全部</el-button>
            </div>
            <div class="card-body">
              <div class="log-list">
                <div 
                  v-for="log in systemLogs" 
                  :key="log.id"
                  class="log-item"
                  :class="log.level"
                >
                  <div class="log-icon">
                    <el-icon v-if="log.level === 'error'"><CircleCloseFilled /></el-icon>
                    <el-icon v-else-if="log.level === 'warning'"><WarningFilled /></el-icon>
                    <el-icon v-else><SuccessFilled /></el-icon>
                  </div>
                  <div class="log-content">
                    <div class="log-message">{{ log.message }}</div>
                    <div class="log-time">{{ formatTime(log.timestamp) }}</div>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi, statisticsApi } from '@/utils/api'
import * as echarts from 'echarts'

// 响应式数据
const userChartPeriod = ref('30d')
const userChartRef = ref(null)
const categoryChartRef = ref(null)
let userChartInstance = null
let categoryChartInstance = null

// 监听图表周期变化
const handlePeriodChange = () => {
  loadUserTrendData()
}

// 系统统计数据
const systemStats = ref({
  onlineUsers: 0,
  totalBooks: 0,
  newBooksToday: 0,
  responseTime: 0
})

const userStats = ref({
  total: 0,
  active: 0,
  todayNew: 0,
  retention: 0,
  increaseRate: 0,
  activeRate: 0,
  lastWeekNew: 0  // 上周新增用户，用于计算今日新增增长率
})

const bookStats = ref({
  total: 0,
  monthlyNew: 0,
  pending: 0,
  avgRating: 0,
  increaseRate: 0,
  ratingChange: 0,  // 评分变化
  lastMonthNew: 0,  // 上月新增图书，用于计算本月新增增长率
  lastPending: 0    // 上次审核中数量，用于计算审核中变化率
})

// 加载平台统计数据
const loadPlatformStats = async () => {
  try {
    const response = await statisticsApi.getPlatformStats()
    if (response.code === 200 && response.data) {
      systemStats.value = {
        onlineUsers: response.data.onlineUsers || 0,
        totalBooks: response.data.totalBooks || 0,
        newBooksToday: response.data.todayNewBooks || 0,
        responseTime: response.data.avgResponseTime || 0
      }
      userStats.value = {
        total: response.data.totalUsers || 0,
        active: response.data.activeUsers || 0,
        todayNew: response.data.todayNewUsers || 0,
        retention: response.data.retentionRate || 0,
        increaseRate: response.data.userGrowthRate || 0,
        activeRate: response.data.activeUserRate || 0,
        lastWeekNew: response.data.lastWeekNewUsers || 0
      }
      bookStats.value = {
        total: response.data.totalBooks || 0,
        monthlyNew: response.data.monthlyNewBooks || 0,
        pending: response.data.pendingBooks || 0,
        avgRating: response.data.avgRating || 0,
        increaseRate: response.data.bookGrowthRate || 0,
        ratingChange: response.data.ratingChange || 0,
        lastMonthNew: response.data.lastMonthNewBooks || 0,
        lastPending: response.data.lastPendingBooks || 0
      }
    }
  } catch (error) {
    console.error('加载平台统计失败:', error)
  }
}

const todos = ref([])

// 加载待处理事项
const loadTodos = async () => {
  try {
    // 获取待审核图书数量
    const statsResponse = await statisticsApi.getPlatformStats()
    const pendingBooks = statsResponse.data?.pendingBooks || 0

    // 获取待处理举报数量
    const commentStatsResponse = await adminApi.getCommentStats()
    const pendingReports = commentStatsResponse.data?.pendingReports || 0

    todos.value = [
      {
        id: 1,
        title: '审核新上传图书',
        description: `有待审核的图书 ${pendingBooks} 本`,
        priority: 'high',
        link: '/admin/books'
      },
      {
        id: 2,
        title: '处理用户举报',
        description: `收到新的举报信息 ${pendingReports} 条`,
        priority: 'medium',
        link: '/admin/reports'
      },
      {
        id: 3,
        title: '系统备份提醒',
        description: '距离上次备份已过去 6 天',
        priority: 'low',
        link: '/admin/settings'
      }
    ]
  } catch (error) {
    console.error('加载待处理事项失败:', error)
  }
}

// 系统日志
const systemLogs = ref([])

// 加载系统日志
const loadSystemLogs = async () => {
  try {
    const response = await adminApi.getSystemLogs()
    if (response.code === 200 && response.data) {
      systemLogs.value = response.data.map(log => ({
        ...log,
        timestamp: new Date(log.createdTime),
        level: log.level || 'info'
      }))
    }
  } catch (error) {
    console.error('加载系统日志失败:', error)
  }
}

// 方法
const formatTime = (date) => {
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 获取趋势图标
const getTrendIcon = (value) => {
  if (value > 0) return '↑'
  if (value < 0) return '↓'
  return '→'
}

// 获取趋势样式
const getTrendClass = (value) => {
  if (value > 0) return 'positive'
  if (value < 0) return 'negative'
  return 'neutral'
}

// 计算今日新增用户增长率（对比昨日）
const calculateTodayNewRate = () => {
  if (userStats.value.lastWeekNew === 0) {
    return userStats.value.todayNew > 0 ? 100 : 0
  }
  return Math.round((userStats.value.todayNew - userStats.value.lastWeekNew) / userStats.value.lastWeekNew * 100)
}

// 计算本月新增图书增长率（对比上月）
const calculateMonthlyNewRate = () => {
  if (bookStats.value.lastMonthNew === 0) {
    return bookStats.value.monthlyNew > 0 ? 100 : 0
  }
  return Math.round((bookStats.value.monthlyNew - bookStats.value.lastMonthNew) / bookStats.value.lastMonthNew * 100)
}

// 计算审核中图书变化率（对比上周）
const calculatePendingRate = () => {
  if (bookStats.value.lastPending === 0) {
    return bookStats.value.pending > 0 ? 100 : 0
  }
  return Math.round((bookStats.value.pending - bookStats.value.lastPending) / bookStats.value.lastPending * 100)
}

const handleTodo = (todo) => {
  if (todo.link) {
    window.location.href = todo.link
  } else {
    ElMessage.info(`处理事项：${todo.title}`)
  }
}

const viewAllLogs = () => {
  ElMessage.info('查看全部日志')
  // 跳转到日志详情页面
}

// 初始化用户增长趋势图表
const initUserChart = () => {
  if (!userChartRef.value) return

  userChartInstance = echarts.init(userChartRef.value)

  const option = {
    tooltip: {
      trigger: 'axis'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: []
    },
    yAxis: {
      type: 'value'
    },
    series: [
      {
        name: '新增用户',
        type: 'line',
        smooth: true,
        data: [],
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(139, 69, 19, 0.3)' },
            { offset: 1, color: 'rgba(139, 69, 19, 0.05)' }
          ])
        },
        itemStyle: {
          color: '#8b4513'
        },
        lineStyle: {
          width: 3
        }
      }
    ]
  }

  userChartInstance.setOption(option)
}

// 初始化图书分类分布图表
const initCategoryChart = () => {
  if (!categoryChartRef.value) return

  categoryChartInstance = echarts.init(categoryChartRef.value)

  const option = {
    tooltip: {
      trigger: 'item'
    },
    legend: {
      orient: 'vertical',
      left: 'left'
    },
    series: [
      {
        name: '图书分类',
        type: 'pie',
        radius: '50%',
        data: [],
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        },
        label: {
          formatter: '{b}: {c}本 ({d}%)'
        }
      }
    ]
  }

  categoryChartInstance.setOption(option)
}

// 加载用户增长趋势数据
const loadUserTrendData = async () => {
  try {
    const period = userChartPeriod.value === '7d' ? 'week' : (userChartPeriod.value === '30d' ? 'month' : 'year')
    const response = await statisticsApi.getUserTrend(period)
    if (response.code === 200 && response.data?.trendData) {
      const trendData = response.data.trendData

      if (userChartInstance) {
        userChartInstance.setOption({
          xAxis: {
            data: trendData.map(item => item.date)
          },
          series: [
            {
              data: trendData.map(item => item.count)
            }
          ]
        })
      }
    }
  } catch (error) {
    console.error('加载用户增长趋势失败:', error)
  }
}

// 加载图书分类统计数据
const loadCategoryData = async () => {
  try {
    const response = await statisticsApi.getBookCategoryStats()
    if (response.code === 200 && response.data?.categoryStats) {
      const categoryStats = response.data.categoryStats

      if (categoryChartInstance) {
        categoryChartInstance.setOption({
          series: [
            {
              data: categoryStats.map(item => ({
                name: item.categoryName,
                value: item.bookCount
              }))
            }
          ]
        })
      }
    }
  } catch (error) {
    console.error('加载图书分类统计失败:', error)
  }
}

// 窗口大小变化时重新渲染图表
const handleResize = () => {
  if (userChartInstance) {
    userChartInstance.resize()
  }
  if (categoryChartInstance) {
    categoryChartInstance.resize()
  }
}

onMounted(() => {
  loadPlatformStats()
  loadTodos()
  loadSystemLogs()
  console.log('管理仪表板已加载')

  // 初始化图表
  nextTick(() => {
    initUserChart()
    initCategoryChart()
    loadUserTrendData()
    loadCategoryData()
  })

  // 监听窗口大小变化
  window.addEventListener('resize', handleResize)
})
</script>

<style scoped>
.admin-dashboard {
  padding: 20px;
}

.dashboard-header {
  margin-bottom: 30px;
}

.dashboard-header h1 {
  color: #8b4513;
  margin: 0 0 10px 0;
  font-size: 28px;
}

.dashboard-header p {
  color: #666;
  margin: 0;
  font-size: 16px;
}

.status-cards {
  margin-bottom: 30px;
}

.status-card {
  display: flex;
  align-items: center;
  padding: 25px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.status-card:hover {
  transform: translateY(-5px);
}

.status-card.online {
  background: linear-gradient(135deg, #52c41a 0%, #73d13d 100%);
  color: white;
}

.status-card.users {
  background: linear-gradient(135deg, #1890ff 0%, #40a9ff 100%);
  color: white;
}

.status-card.books {
  background: linear-gradient(135deg, #8b4513 0%, #a0522d 100%);
  color: white;
}

.status-card.performance {
  background: linear-gradient(135deg, #722ed1 0%, #9254de 100%);
  color: white;
}

.card-icon {
  font-size: 32px;
  margin-right: 20px;
}

.card-content {
  flex: 1;
}

.card-title {
  font-size: 16px;
  opacity: 0.9;
  margin-bottom: 8px;
}

.card-value {
  font-size: 32px;
  font-weight: bold;
  margin-bottom: 4px;
}

.card-desc {
  font-size: 14px;
  opacity: 0.8;
}

.data-overview {
  margin-bottom: 30px;
}

.overview-card {
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 25px;
  border-bottom: 1px solid #eee;
}

.card-header h3 {
  color: #8b4513;
  margin: 0;
  font-size: 20px;
}

.card-body {
  padding: 25px;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}

.stat-item {
  text-align: center;
  padding: 20px;
  background: #f9f9f9;
  border-radius: 8px;
  transition: all 0.3s ease;
}

.stat-item:hover {
  background: #f0f9ff;
  transform: translateY(-3px);
}

.stat-label {
  color: #666;
  font-size: 14px;
  margin-bottom: 10px;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #8b4513;
  margin-bottom: 5px;
}

.stat-trend {
  font-size: 14px;
  font-weight: 500;
}

.stat-trend.positive {
  color: #52c41a;
}

.stat-trend.negative {
  color: #ff4d4f;
}

.stat-trend.neutral {
  color: #faad14;
}

.charts-section {
  margin-bottom: 30px;
}

.chart-card {
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.chart-container {
  padding: 25px;
  height: 300px;
}

.chart-placeholder {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f9f9f9;
  border-radius: 8px;
}

.recent-activities {
  margin-bottom: 30px;
}

.activity-card {
  background: white;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  overflow: hidden;
  height: 100%;
}

.todo-list {
  padding: 0 25px 25px;
}

.todo-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px;
  margin-bottom: 12px;
  border-radius: 8px;
  border-left: 4px solid #1890ff;
  background: #f9f9f9;
  transition: all 0.3s ease;
}

.todo-item:hover {
  background: #f0f9ff;
  transform: translateX(5px);
}

.todo-item.high {
  border-left-color: #ff4d4f;
  background: #fff2f0;
}

.todo-item.medium {
  border-left-color: #faad14;
  background: #fffbe6;
}

.todo-item.low {
  border-left-color: #1890ff;
  background: #f0f9ff;
}

.todo-content {
  flex: 1;
}

.todo-title {
  font-weight: 500;
  color: #333;
  margin-bottom: 5px;
}

.todo-desc {
  color: #666;
  font-size: 14px;
}

.log-list {
  padding: 0 25px 25px;
}

.log-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 12px;
  margin-bottom: 10px;
  border-radius: 6px;
  background: #f9f9f9;
}

.log-item.info {
  border-left: 3px solid #1890ff;
}

.log-item.warning {
  border-left: 3px solid #faad14;
  background: #fffbe6;
}

.log-item.error {
  border-left: 3px solid #ff4d4f;
  background: #fff2f0;
}

.log-icon {
  font-size: 18px;
  margin-top: 2px;
}

.log-icon :deep(.el-icon) {
  color: inherit;
}

.log-content {
  flex: 1;
}

.log-message {
  color: #333;
  margin-bottom: 4px;
  font-size: 14px;
}

.log-time {
  color: #999;
  font-size: 12px;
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