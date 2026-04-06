import { test, expect } from '@playwright/test'

test.describe('在线阅读功能测试', () => {
  // 测试前准备：先登录
  let loginCookie = null
  let token = null

  test.beforeAll(async ({ request }) => {
    // 调用登录接口获取 token
    const loginResponse = await request.post('http://localhost:8080/api/auth/login', {
      data: {
        username: 'admin',
        password: 'admin123'
      }
    })

    const loginData = await loginResponse.json()
    if (loginData.code === 200 && loginData.data.token) {
      token = loginData.data.token
      console.log('登录成功，获取 token')
    }
  })

  test('获取图书章节列表', async ({ request }) => {
    // 测试获取章节列表接口
    const response = await request.get('http://localhost:8080/api/book/content/chapters', {
      params: { bookId: '1' },
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()
    expect(result.code).toBe(200)
    console.log('章节列表接口测试通过')
  })

  test('获取章节内容', async ({ request }) => {
    // 测试获取章节内容接口
    const response = await request.get('http://localhost:8080/api/book/content/chapter', {
      params: { bookId: '1', chapterIndex: '1' },
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()
    // 接口应该返回 200，章节内容可能为空（需要后台有数据）
    expect(result.code).toBe(200)
    console.log('章节内容接口测试通过')
  })

  test('获取上一章节', async ({ request }) => {
    const response = await request.get('http://localhost:8080/api/book/content/chapter/previous', {
      params: { bookId: '1', chapterIndex: '2' },
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()
    expect(result.code).toBeDefined()
    console.log('上一章节接口测试通过')
  })

  test('获取下一章节', async ({ request }) => {
    const response = await request.get('http://localhost:8080/api/book/content/chapter/next', {
      params: { bookId: '1', chapterIndex: '1' },
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()
    expect(result.code).toBeDefined()
    console.log('下一章节接口测试通过')
  })

  test('获取阅读页面完整数据', async ({ request }) => {
    const response = await request.get('http://localhost:8080/api/book/content/read', {
      params: { bookId: '1', chapterIndex: '1' },
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })

    expect(response.ok()).toBeTruthy()
    const result = await response.json()
    expect(result.code).toBe(200)

    // 验证返回数据结构
    expect(result.data).toBeDefined()
    expect(result.data.chapters).toBeDefined()
    expect(result.data.totalChapters).toBeDefined()
    expect(result.data.currentChapter).toBeDefined()
    expect(result.data.hasPrevious).toBeDefined()
    expect(result.data.hasNext).toBeDefined()

    console.log('阅读页面数据接口测试通过')
  })

  test('前端阅读器页面加载', async ({ page }) => {
    // 访问阅读器页面
    await page.goto('http://localhost:3004/reader/1', {
      waitUntil: 'networkidle'
    })

    // 等待页面加载
    await page.waitForLoadState('domcontentloaded')

    // 验证页面元素存在
    const readerContainer = page.locator('.reader-container')
    await expect(readerContainer).toBeVisible({ timeout: 10000 })

    // 验证顶部工具栏存在
    const header = page.locator('.reader-header')
    await expect(header).toBeVisible()

    // 验证书籍标题显示
    const bookTitle = page.locator('.book-title')
    await expect(bookTitle).toBeVisible()

    // 验证底部控制栏存在
    const footer = page.locator('.reader-footer')
    await expect(footer).toBeVisible()

    console.log('阅读器页面加载测试通过')
  })

  test('阅读器功能按钮测试', async ({ page }) => {
    await page.goto('http://localhost:3004/reader/1', {
      waitUntil: 'networkidle'
    })

    await page.waitForLoadState('domcontentloaded')

    // 测试返回按钮
    const backButton = page.locator('.reader-header .el-button.circle')
    await expect(backButton).toBeVisible()

    // 测试更多菜单按钮
    const moreButton = page.locator('.header-right .el-dropdown')
    await expect(moreButton).toBeVisible()

    // 测试上一章/下一章按钮
    const prevButton = page.getByText('上一章')
    const nextButton = page.getByText('下一章')
    await expect(prevButton).toBeVisible()
    await expect(nextButton).toBeVisible()

    // 测试字体大小调整按钮
    const fontDecreaseBtn = page.getByText('A-')
    const fontIncreaseBtn = page.getByText('A+')
    await expect(fontDecreaseBtn).toBeVisible()
    await expect(fontIncreaseBtn).toBeVisible()

    console.log('阅读器功能按钮测试通过')
  })

  test('阅读器夜间模式切换', async ({ page }) => {
    await page.goto('http://localhost:3004/reader/1', {
      waitUntil: 'networkidle'
    })

    await page.waitForLoadState('domcontentloaded')

    // 点击夜间模式按钮
    const nightModeBtn = page.locator('.floating-toolbar .el-button').first()
    await nightModeBtn.click()

    // 验证夜间模式类名已添加
    const container = page.locator('.reader-container')
    await expect(container).toHaveClass(/night-mode/)

    console.log('夜间模式切换测试通过')
  })

  test('阅读器进度条显示', async ({ page }) => {
    await page.goto('http://localhost:3004/reader/1', {
      waitUntil: 'networkidle'
    })

    await page.waitForLoadState('domcontentloaded')

    // 验证进度条存在
    const progressSlider = page.locator('.progress-slider')
    await expect(progressSlider).toBeVisible()

    // 验证章节信息显示
    const chapterInfo = page.locator('.chapter-info')
    await expect(chapterInfo).toBeVisible()

    // 验证进度百分比显示
    const progressPercent = page.locator('.progress-percent')
    await expect(progressPercent).toBeVisible()

    console.log('阅读器进度条测试通过')
  })
})
