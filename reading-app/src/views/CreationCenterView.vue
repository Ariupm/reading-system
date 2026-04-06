<template>
  <div class="creation-center">
    <h1 class="page-title">创作中心</h1>
    <p class="page-description">在这里，你可以创作图书或记录心情</p>

    <div class="creation-cards">
      <!-- 图书创作卡片 -->
      <div class="creation-card" @click="goToBookCreation">
        <div class="card-icon">
          <el-icon size="60"><Reading /></el-icon>
        </div>
        <h2 class="card-title">图书创作</h2>
        <p class="card-description">
          创作你的小说、散文、技术文档等长篇作品
        </p>
        <ul class="card-features">
          <li>支持上传 txt/doc/docx 文件自动分章</li>
          <li>支持在线连载创作</li>
          <li>富文本编辑器</li>
          <li>章节管理</li>
        </ul>
        <el-button type="primary" round>开始创作</el-button>
      </div>

      <!-- 心情笔记卡片 -->
      <div class="creation-card" @click="goToNoteCreation">
        <div class="card-icon">
          <el-icon size="60"><Edit /></el-icon>
        </div>
        <h2 class="card-title">心情笔记</h2>
        <p class="card-description">
          记录生活中的点点滴滴，分享你的感悟与思考
        </p>
        <ul class="card-features">
          <li>富文本编辑器</li>
          <li>支持公开/私密设置</li>
          <li>标签分类</li>
          <li>发布到心情广场</li>
        </ul>
        <el-button type="primary" round>记录心情</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { Reading, Edit } from '@element-plus/icons-vue'

const router = useRouter()

const goToBookCreation = () => {
  router.push('/creation/books')
}

const goToNoteCreation = () => {
  router.push('/creation/notes')
}
</script>

<style scoped>
.creation-center {
  max-width: 1200px;
  margin: 0 auto;
  padding: 40px 20px;
}

.page-title {
  text-align: center;
  font-size: 36px;
  color: #333;
  margin-bottom: 10px;
}

.page-description {
  text-align: center;
  font-size: 16px;
  color: #666;
  margin-bottom: 50px;
}

.creation-cards {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(400px, 1fr));
  gap: 40px;
  justify-content: center;
}

.creation-card {
  background: white;
  border-radius: 16px;
  padding: 50px 40px;
  text-align: center;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.1);
  cursor: pointer;
  transition: all 0.3s ease;
}

.creation-card:hover {
  transform: translateY(-10px);
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
}

.card-icon {
  color: #8b4513;
  margin-bottom: 25px;
}

.card-title {
  font-size: 28px;
  color: #333;
  margin-bottom: 15px;
}

.card-description {
  font-size: 16px;
  color: #666;
  margin-bottom: 25px;
  line-height: 1.6;
}

.card-features {
  text-align: left;
  margin: 25px 0;
  padding: 20px;
  background: #f9f9f9;
  border-radius: 8px;
  list-style: none;
}

.card-features li {
  padding: 8px 0;
  color: #555;
  font-size: 14px;
}

.card-features li::before {
  content: '✓';
  color: #8b4513;
  font-weight: bold;
  margin-right: 8px;
}

.creation-card .el-button {
  margin-top: 20px;
  padding: 12px 40px;
  font-size: 16px;
}
</style>
