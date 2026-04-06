<template>
  <div class="admin-data-reports">
    <!-- 页面标题 -->
    <div class="page-header">
      <h1>📊 报表生成</h1>
      <p>生成和导出各类数据统计报表</p>
    </div>

    <!-- 报表类型选择 -->
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card class="report-card">
          <template #header>
            <div class="card-header">
              <el-icon><Document /></el-icon>
              <span>用户统计报表</span>
            </div>
          </template>
          <p class="card-desc">包含用户增长、活跃度、留存率等数据</p>
          <el-button type="primary" class="generate-btn" @click="generateReport('user')">
            生成报表
          </el-button>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card class="report-card">
          <template #header>
            <div class="card-header">
              <el-icon><Collection /></el-icon>
              <span>图书统计报表</span>
            </div>
          </template>
          <p class="card-desc">包含图书分类、借阅排行、审核统计等数据</p>
          <el-button type="primary" class="generate-btn" @click="generateReport('book')">
            生成报表
          </el-button>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card class="report-card">
          <template #header>
            <div class="card-header">
              <el-icon><ChatLineSquare /></el-icon>
              <span>评论统计报表</span>
            </div>
          </template>
          <p class="card-desc">包含评论数量、举报处理、评分分布等数据</p>
          <el-button type="primary" class="generate-btn" @click="generateReport('comment')">
            生成报表
          </el-button>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card class="report-card">
          <template #header>
            <div class="card-header">
              <el-icon><Reading /></el-icon>
              <span>阅读统计报表</span>
            </div>
          </template>
          <p class="card-desc">包含阅读时长、阅读偏好、完读率等数据</p>
          <el-button type="primary" class="generate-btn" @click="generateReport('reading')">
            生成报表
          </el-button>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card class="report-card">
          <template #header>
            <div class="card-header">
              <el-icon><Calendar /></el-icon>
              <span>月度综合报表</span>
            </div>
          </template>
          <p class="card-desc">包含平台运营的综合数据统计</p>
          <el-button type="primary" class="generate-btn" @click="generateReport('monthly')">
            生成报表
          </el-button>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card class="report-card">
          <template #header>
            <div class="card-header">
              <el-icon><Setting /></el-icon>
              <span>自定义报表</span>
            </div>
          </template>
          <p class="card-desc">根据需求自定义选择统计维度</p>
          <el-button type="primary" class="generate-btn" @click="generateReport('custom')">
            生成报表
          </el-button>
        </el-card>
      </el-col>
    </el-row>

    <!-- 历史报表记录 -->
    <el-card class="history-card" style="margin-top: 20px;">
      <template #header>
        <div class="card-header">
          <el-icon><Clock /></el-icon>
          <span>历史报表记录</span>
        </div>
      </template>
      <el-empty description="暂无生成的报表记录" />
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Document, Collection, ChatLineSquare, Reading, Calendar, Clock } from '@element-plus/icons-vue'

const generating = ref(false)

const generateReport = (type) => {
  generating.value = true
  // TODO: 实现报表生成逻辑
  setTimeout(() => {
    ElMessage.info('报表生成功能开发中...')
    generating.value = false
  }, 500)
}
</script>

<style scoped>
.admin-data-reports {
  padding: 20px;
}

.page-header {
  margin-bottom: 20px;
}

.page-header h1 {
  font-size: 24px;
  margin-bottom: 8px;
}

.page-header p {
  color: #666;
  margin: 0;
}

.report-card {
  margin-bottom: 20px;
  transition: transform 0.3s, box-shadow 0.3s;
}

.report-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 500;
}

.card-header .el-icon {
  color: #409eff;
}

.card-desc {
  color: #666;
  font-size: 13px;
  margin-bottom: 16px;
  line-height: 1.5;
}

.generate-btn {
  width: 100%;
}

.history-card {
  margin-top: 20px;
}
</style>
