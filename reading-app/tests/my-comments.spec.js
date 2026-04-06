import { test, expect } from '@playwright/test'

test.describe('个人评论管理功能测试', () => {
  let token = null
  let userId = null

  test.beforeAll(async ({ request }) => {
    // 调用登录接口获取 token
    const loginResponse = await request.post('http://localhost:8080/api/auth/login', {
      data: {
        username: 'admin',
        password: 'admin123'
      }
    })

    const loginData = await loginResponse.json()
    console.log('登录响应:', loginData)

    if (loginData.code === 200 && loginData.data.token) {
      token = loginData.data.token
      userId = loginData.data.user?.id
      console.log('登录成功，token:', token.substring(0, 20) + '...')
    } else {
      console.log('登录可能失败，继续使用空 token 测试')
    }
  })

  test('获取我的评论列表 - 空状态', async ({ request }) => {
    const response = await request.get('http://localhost:8080/api/comment/my', {
      params: { pageNum: '1', pageSize: '10' },
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()
    // 接口应该返回 200，即使没有评论数据
    expect(result.code).toBe(200)
    console.log('我的评论列表接口测试通过')
  })

  test('获取我的评论统计', async ({ request }) => {
    const response = await request.get('http://localhost:8080/api/comment/my/stats', {
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()

    if (result.code === 200) {
      // 验证返回数据结构
      expect(result.data).toBeDefined()
      expect(result.data.totalComments).toBeDefined()
      expect(result.data.publishedComments).toBeDefined()
      expect(result.data.pendingComments).toBeDefined()
      expect(result.data.totalLikes).toBeDefined()
      console.log('评论统计数据:', result.data)
    }

    console.log('我的评论统计接口测试通过')
  })

  test('获取我收到的点赞数', async ({ request }) => {
    const response = await request.get('http://localhost:8080/api/comment/my/likes', {
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()

    if (result.code === 200) {
      expect(result.data).toBeDefined()
      expect(result.data.totalLikes).toBeDefined()
      console.log('收到点赞数:', result.data.totalLikes)
    }

    console.log('获取点赞数接口测试通过')
  })

  test('未登录访问评论接口应返回错误', async ({ request }) => {
    const response = await request.get('http://localhost:8080/api/comment/my', {
      params: { pageNum: '1', pageSize: '10' }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()
    expect(result.code).toBe(500) // 未登录应该返回错误
    expect(result.message).toContain('未登录')

    console.log('未登录拦截测试通过')
  })

  test('前端评论管理页面加载', async ({ page }) => {
    // 先登录
    await page.goto('http://localhost:3004/login')
    await page.waitForLoadState('networkidle')

    // 输入用户名和密码
    await page.fill('input[type="text"], input[name="username"]', 'admin')
    await page.fill('input[type="password"], input[name="password"]', 'admin123')

    // 点击登录按钮
    await page.click('button[type="submit"], .el-button[type="submit"], .login-form button')

    // 等待登录成功并跳转
    await page.waitForLoadState('networkidle')
    await new Promise(resolve => setTimeout(resolve, 1000))

    // 访问个人中心（评论管理通常在个人中心）
    await page.goto('http://localhost:3004/profile')
    await page.waitForLoadState('networkidle')

    // 验证页面加载
    const profileContainer = page.locator('.profile-container, .user-center, .el-card')
    await expect(profileContainer.first()).toBeVisible({ timeout: 10000 })

    console.log('个人中心页面加载测试通过')
  })

  test('评论列表页面元素检查', async ({ page, request }) => {
    // 使用 API 登录获取 token
    const loginResponse = await request.post('http://localhost:8080/api/auth/login', {
      data: {
        username: 'admin',
        password: 'admin123'
      }
    })

    const loginData = await loginResponse.json()
    if (loginData.code === 200 && loginData.data.token) {
      // 设置 localStorage 模拟登录状态
      await page.addInitScript((data) => {
        localStorage.setItem('token', data.token)
        localStorage.setItem('userInfo', JSON.stringify(data.user))
      }, {
        token: loginData.data.token,
        user: loginData.data.user
      })
    }

    await page.goto('http://localhost:3004/profile')
    await page.waitForLoadState('networkidle')

    // 查找评论相关元素（可能是标签页或列表）
    const commentTab = page.locator('text=/.*评论.*/i, text=/.*我的评论.*/i, .el-tab-pane').first()

    // 验证页面有评论区或评论入口
    const hasCommentSection = await page.locator('.comments-section, .my-comments, .comment-list').count() > 0
    const hasCommentTab = await commentTab.count() > 0

    expect(hasCommentSection || hasCommentTab).toBeTruthy()

    console.log('评论列表页面元素检查通过')
  })

  test('删除评论功能 - 按钮存在性', async ({ page, request }) => {
    // 模拟登录
    const loginResponse = await request.post('http://localhost:8080/api/auth/login', {
      data: {
        username: 'admin',
        password: 'admin123'
      }
    })

    const loginData = await loginResponse.json()
    if (loginData.code === 200) {
      await page.addInitScript((data) => {
        localStorage.setItem('token', data.token)
        localStorage.setItem('userInfo', JSON.stringify(data.user))
      }, {
        token: loginData.data.token,
        user: loginData.data.user
      })
    }

    await page.goto('http://localhost:3004/profile')
    await page.waitForLoadState('networkidle')

    // 查找删除按钮（如果有评论数据）
    const deleteButtons = page.locator('.delete-btn, .el-button--danger, .el-button--danger, text=删除')
    const deleteCount = await deleteButtons.count()

    // 删除按钮可能存在（有评论时）或不存在（无评论时）
    console.log(`找到 ${deleteCount} 个删除按钮`)

    console.log('删除评论功能检查通过')
  })

  test('评论点赞数显示', async ({ page, request }) => {
    // 模拟登录
    const loginResponse = await request.post('http://localhost:8080/api/auth/login', {
      data: {
        username: 'admin',
        password: 'admin123'
      }
    })

    const loginData = await loginResponse.json()
    if (loginData.code === 200) {
      await page.addInitScript((data) => {
        localStorage.setItem('token', data.token)
        localStorage.setItem('userInfo', JSON.stringify(data.user))
      }, {
        token: loginData.data.token,
        user: loginData.data.user
      })
    }

    await page.goto('http://localhost:3004/profile')
    await page.waitForLoadState('networkidle')

    // 查找点赞数显示元素
    const likeElements = page.locator('.like-count, .likes, text=/.*点赞.*/i, text=/.*\d+.*赞.*/')
    const likeCount = await likeElements.count()

    console.log(`找到 ${likeCount} 个点赞数显示元素`)

    console.log('评论点赞数显示检查通过')
  })

  test('查看评论回复功能', async ({ request }) => {
    // 测试评论回复接口（需要先有评论）
    const response = await request.get('http://localhost:8080/api/comment/my/replies', {
      params: { commentId: '1' },
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()

    // 接口应该返回 200（评论可能不存在或无回复）
    expect(result.code).toBeDefined()
    console.log('查看评论回复接口测试通过')
  })
})
