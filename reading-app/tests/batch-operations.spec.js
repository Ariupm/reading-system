import { test, expect } from '@playwright/test'

test.describe('批量操作功能测试', () => {
  test.beforeEach(async ({ page }) => {
    // 访问管理后台用户管理页面
    await page.goto('http://localhost:5173/admin/users')

    // 等待页面加载
    await page.waitForLoadState('networkidle')
  })

  test('批量启用/禁用用户', async ({ page }) => {
    // 等待表格加载
    await page.waitForSelector('.el-table', { timeout: 10000 })

    // 选择前两个用户
    const checkboxes = page.locator('.el-table__body .el-checkbox')
    await checkboxes.nth(1).click() // 第一行（跳过表头）
    await checkboxes.nth(2).click() // 第二行

    // 点击批量启用/禁用按钮
    await page.getByText('批量启用/禁用').click()

    // 选择"批量禁用"
    await page.getByText('批量禁用').click()

    // 确认操作
    const confirmButton = page.locator('.el-message-box__btns button:nth-child(2)')
    await confirmButton.click()

    // 等待成功提示
    await expect(page.locator('.el-message--success')).toBeVisible({ timeout: 5000 })

    console.log('批量禁用用户测试通过')
  })

  test('批量删除用户', async ({ page }) => {
    // 等待表格加载
    await page.waitForSelector('.el-table', { timeout: 10000 })

    // 选择一个用户
    const checkboxes = page.locator('.el-table__body .el-checkbox')
    await checkboxes.nth(1).click()

    // 点击批量删除按钮
    await page.getByText('批量删除').click()

    // 确认删除
    const confirmButton = page.locator('.el-message-box__btns button:nth-child(2)')
    await confirmButton.click()

    // 等待成功提示
    await expect(page.locator('.el-message--success')).toBeVisible({ timeout: 5000 })

    console.log('批量删除用户测试通过')
  })

  test('选择用户时显示选中数量', async ({ page }) => {
    // 等待表格加载
    await page.waitForSelector('.el-table', { timeout: 10000 })

    // 选择一个用户
    const checkboxes = page.locator('.el-table__body .el-checkbox')
    await checkboxes.nth(1).click()

    // 验证批量删除按钮显示 (1)
    const batchDeleteBtn = page.getByText(/批量删除 \(\d+\)/)
    await expect(batchDeleteBtn).toBeVisible()

    // 再选择一个用户
    await checkboxes.nth(2).click()

    // 验证数量更新为 (2)
    await expect(page.getByText('批量删除 (2)')).toBeVisible()

    console.log('选中数量显示测试通过')
  })

  test('未选择用户时批量操作按钮禁用', async ({ page }) => {
    // 等待表格加载
    await page.waitForSelector('.el-table', { timeout: 10000 })

    // 验证批量删除按钮被禁用
    const batchDeleteBtn = page.getByText('批量删除')
    await expect(batchDeleteBtn).toBeDisabled()

    // 验证批量启用/禁用按钮被禁用
    const batchStatusBtn = page.getByText('批量启用/禁用')
    await expect(batchStatusBtn).toBeDisabled()

    console.log('批量操作按钮禁用状态测试通过')
  })
})
