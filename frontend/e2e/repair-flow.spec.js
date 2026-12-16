import { expect, test } from '@playwright/test'

import { submitSignIn } from './signin.js'

function futureInputDateTime(daysAhead = 2) {
  const date = new Date(Date.now() + daysAhead * 24 * 60 * 60 * 1000)
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}

async function loginThroughUi(page, username, password) {
  await page.goto('/login')
  if ((await page.locator('html').getAttribute('lang')) === 'en') {
    await page.locator('.mast .settings-toggle').click()
    await page.locator('.mast .locale-switch').click()
  }
  await submitSignIn(page, username, password)
  await expect(page).toHaveURL(/\/dashboard$/)
}

async function logoutThroughUi(page) {
  await page.evaluate(() => window.scrollTo(0, 0))
  await page.getByRole('button', { name: '快捷设置' }).click()
  await page.getByRole('button', { name: '退出' }).click()
  await expect(page).toHaveURL(/\/$/)
}

test('full repair flow with captcha, AI precheck/summary, keyboard modal, WebSocket push, and logout', async ({
  browser,
  page,
}) => {
  test.setTimeout(120_000)
  page.on('dialog', (dialog) => dialog.accept())

  // 1. Owner logs in with real SVG captcha & checks vehicle history modal via keyboard Esc
  await loginThroughUi(page, 'owner', 'Owner123')
  const mainNav = page.getByRole('navigation', { name: '主导航' })
  await mainNav.getByRole('button', { name: '客户服务' }).click()
  await mainNav.getByRole('link', { name: /车辆管理/ }).click()
  await expect(page.locator('tbody').getByText('沪DEMO01')).toBeVisible()
  await expect(page.locator('tbody').getByText('演示车主')).toBeVisible()

  const historyButton = page.getByRole('button', { name: '维保履历' }).first()
  await historyButton.click()
  const dialog = page.getByRole('dialog')
  await expect(dialog).toBeVisible()
  await page.keyboard.press('Escape')
  await expect(dialog).toBeHidden()
  await expect(historyButton).toBeFocused()

  // 2. Owner creates an appointment and uses AI fault precheck
  await mainNav.getByRole('button', { name: '客户服务' }).click()
  await mainNav.getByRole('link', { name: /预约管理/ }).click()
  await page.getByRole('button', { name: '新建预约' }).click()
  const apptDialog = page.getByRole('dialog')
  await apptDialog.locator('select').selectOption({ index: 1 })
  await apptDialog.locator('input[type="datetime-local"]').fill(futureInputDateTime(2))
  await apptDialog.locator('textarea').fill('刹车踩下去异响明显，请检查前轮制动片')
  await apptDialog.getByRole('button', { name: 'AI 故障预检' }).click()
  await expect(apptDialog.getByText('制动与安全系统')).toBeVisible()
  await expect(apptDialog.locator('.ai-panel')).not.toContainText('。')
  await apptDialog.getByRole('button', { name: '提交预约' }).click()
  await expect(apptDialog).toBeHidden()
  await expect(page.getByText('刹车踩下去异响明显，请检查前轮制动片').first()).toBeVisible()
  await logoutThroughUi(page)

  // 3. Advisor logs in, verifies dashboard stats, accepts & converts appointment, receives vehicle, assigns technician, submits quote
  // Keep a second authenticated owner session open to verify real-time WebSocket push on quote submission
  const ownerContext = await browser.newContext()
  const liveOwnerPage = await ownerContext.newPage()
  await loginThroughUi(liveOwnerPage, 'owner', 'Owner123')
  await liveOwnerPage.locator('.settings-toggle').click()
  await expect(liveOwnerPage.locator('.ws-dot.online')).toBeVisible()
  await liveOwnerPage.keyboard.press('Escape')

  await loginThroughUi(page, 'advisor', 'Advisor123')
  await expect(page.getByText('待处理预约')).toBeVisible()
  await mainNav.getByRole('button', { name: '客户服务' }).click()
  await mainNav.getByRole('link', { name: /预约管理/ }).click()

  const targetRow = page.locator('tbody tr', { hasText: '刹车踩下去异响明显' }).first()
  await targetRow.getByRole('button', { name: '受理' }).click()
  await expect(targetRow.locator('.badge', { hasText: '已受理' })).toBeVisible()
  await targetRow.getByRole('button', { name: '转工单' }).click()
  await expect(page).toHaveURL(/\/work-orders\/\d+$/)
  const orderUrl = page.url()

  await page.getByRole('button', { name: '确认接车' }).click()
  await expect(page.locator('.badge', { hasText: '检测中' }).first()).toBeVisible()

  await page.getByRole('button', { name: '指派技师' }).click()
  const assignDialog = page.getByRole('dialog')
  await assignDialog.locator('select').selectOption('4')
  await assignDialog.getByRole('button', { name: '确认指派' }).click()
  await expect(assignDialog).toBeHidden()

  await page.getByRole('button', { name: '提交检测与报价' }).click()
  const quoteDialog = page.getByRole('dialog')
  await quoteDialog.getByLabel('检测结果').fill('前刹车片接近磨损极限')
  await quoteDialog.getByLabel('项目名称').fill('更换前轮刹车片')
  await quoteDialog.getByLabel('单价（元）').fill('320.00')
  await quoteDialog.getByRole('button', { name: '提交报价供车主确认' }).click()
  await expect(quoteDialog).toBeHidden()
  await expect(page.locator('.badge', { hasText: '待车主确认报价' }).first()).toBeVisible()

  // Live owner page receives WebSocket push toast & unread badge without reloading
  await expect(liveOwnerPage.getByText(/检测报价待确认/).first()).toBeVisible()
  await expect(liveOwnerPage.locator('.settings-toggle .unread-dot')).toBeVisible()
  await liveOwnerPage.locator('.settings-toggle').click()
  await expect(liveOwnerPage.getByLabel(/消息通知/)).toContainText('1')
  await logoutThroughUi(page)

  // 4. Owner confirms quote, checks AI summary, then logs out cleanly
  await liveOwnerPage.getByLabel(/消息通知/).click()
  await liveOwnerPage.locator('#realtime-notice-panel a').first().click()
  await expect(liveOwnerPage).toHaveURL(orderUrl)
  await expect(liveOwnerPage.locator('.notice-badge, .unread-dot')).toHaveCount(0)
  await expect(liveOwnerPage.getByText('演示服务顾问').first()).toBeVisible()
  await expect(liveOwnerPage.getByText('演示维修技师').first()).toBeVisible()
  await liveOwnerPage.getByRole('button', { name: '生成智能摘要' }).click()
  await expect(liveOwnerPage.locator('.ai-panel')).toBeVisible()
  await expect(liveOwnerPage.locator('.ai-panel')).not.toContainText('。')
  await expect(liveOwnerPage.getByText(/320\.00/).first()).toBeVisible()

  liveOwnerPage.on('dialog', (d) => d.accept())
  await liveOwnerPage.getByRole('button', { name: '车主确认报价' }).click()
  await expect(liveOwnerPage.locator('.badge', { hasText: '维修中' }).first()).toBeVisible()
  await logoutThroughUi(liveOwnerPage)

  await liveOwnerPage.goto('/work-orders')
  await expect(liveOwnerPage).toHaveURL(/\/login/)
  await ownerContext.close()

  // Repair, parts issue, inspection, cash desk and delivery use the same order.
  const action = (name) => page.getByRole('button', { name, exact: true })
  const panel = page.getByRole('dialog')
  const openOrder = async (user, pass) => {
    await loginThroughUi(page, user, pass)
    await page.goto(orderUrl)
    await expect(page.locator('.order-strip')).toBeVisible()
  }
  await openOrder('technician', 'Tech123')
  await action('填写维修记录').click()
  await panel.locator('textarea').fill('检查前轮，更换制动片')
  await action('确认提交').click()
  await expect(panel).toBeHidden()
  await expect(page.locator('.timeline')).toContainText('检查前轮，更换制动片')
  await action('申请领料').click()
  await panel.locator('select').last().selectOption('2')
  await action('提交领料申请').click()
  await expect(page.locator('tbody')).toContainText('待发料')
  await logoutThroughUi(page)

  await loginThroughUi(page, 'parts', 'Parts123')
  await page.goto('/requisitions')
  await action('发料').click()
  await expect(page.locator('tbody .badge').first()).toHaveText('已发料')
  await page.goto('/inventory')
  await expect(page.locator('tbody')).toContainText('发料出库')
  await logoutThroughUi(page)

  await openOrder('technician', 'Tech123')
  await action('提交质检').click()
  await expect(page.locator('.order-strip')).toContainText('待质检')
  await logoutThroughUi(page)

  await openOrder('inspector', 'Quality123')
  await action('执行质检').click()
  await panel.locator('textarea').fill('质检合格')
  await action('提交质检结果').click()
  await expect(page.locator('tbody')).toContainText('质检通过')
  await logoutThroughUi(page)

  await openOrder('cashier', 'Cashier123')
  await action('生成结算单').click()
  await panel.locator('[type="submit"]').click()
  await expect(page.locator('tbody')).toContainText('648.00')
  await action('确认收款').click()
  await action('确认已收款').click()
  await expect(page.locator('tbody')).toContainText('已收款')
  await logoutThroughUi(page)

  await openOrder('advisor', 'Advisor123')
  await action('确认交车').click()
  await expect(page.locator('.order-strip')).toContainText('已交车')
  await logoutThroughUi(page)
})
