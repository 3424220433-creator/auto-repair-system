import { test, expect } from '@playwright/test'
import { submitSignIn } from './signin.js'

const staff = ['vehicles', 'work-orders', 'requisitions']
const service = [...staff, 'appointments', 'quality']
const roles = [
  [
    'admin',
    'Admin123',
    [...service, 'settlements', 'parts', 'inventory', 'users', 'roles', 'audit-logs'],
    'work-orders',
    true,
  ],
  ['owner', 'Owner123', [...service, 'settlements'], 'appointments?create=1', false],
  ['advisor', 'Advisor123', [...service, 'settlements', 'parts', 'users'], 'appointments', true],
  ['technician', 'Tech123', [...service, 'parts'], 'work-orders', false],
  ['parts', 'Parts123', [...staff, 'inventory', 'parts'], 'requisitions', true],
  ['inspector', 'Quality123', [...staff, 'quality'], 'quality', false],
  ['cashier', 'Cashier123', [...staff, 'quality', 'settlements'], 'settlements', true],
]

for (const [user, password, allowed, target, summary] of roles) {
  test('permitted modules, first action and metrics for ' + user, async ({ page }) => {
    const media = new Set()
    page.on('request', (request) => {
      if (request.url().includes('/media/workspace/')) media.add(new URL(request.url()).pathname)
    })
    await page.goto('/login')
    await submitSignIn(page, user, password)
    await expect(page).toHaveURL('/dashboard')
    const photo = page.locator('.workspace-photo img')
    await expect(photo).toBeVisible()
    await photo.evaluate((el) => el.decode())
    expect([...media]).toEqual(['/media/workspace/dashboard.webp'])
    const nav = page.locator('.workspace-nav')
    const paths = await nav.locator('.subnav a').evaluateAll((links) => links.map((link) => link.pathname.slice(1)))
    expect(paths.sort()).toEqual([...allowed].sort())
    await expect(nav.locator('.nav-category:not(:has(a))')).toHaveCount(0)
    await expect(page.locator('.metric')).toHaveCount(summary ? 4 : 0)
    if (!summary) await expect(page.locator('.personal-links a')).toHaveCount(4)
    const action = page.locator('.lead-action')
    await expect(action).toHaveAttribute('href', '/' + target)
    await expect(action).toBeInViewport()
    if (user === 'technician') {
      await page.locator('.personal-links a[href="/requisitions?create=1"]').click()
      await expect(page.getByRole('dialog')).toBeVisible()
      return
    }
    await action.click()
    if (user === 'owner') {
      await expect(page.getByRole('dialog')).toBeVisible()
      await page.keyboard.press('Escape')
      await expect(page).toHaveURL('/appointments')
    } else await expect(page).toHaveURL('/' + target)
  })
}

test('hover, keyboard, dismiss and compact navigation', async ({ page }) => {
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  const service = page.locator('.nav-category button').first()
  const link = page.locator('.workspace-nav a[href="/vehicles"]')
  await service.hover()
  await expect(link).toBeVisible()
  await page.mouse.move(5, 360)
  await expect(link).toBeHidden()
  await service.focus()
  await page.keyboard.press('ArrowDown')
  await expect(link).toBeFocused()
  await page.keyboard.press('Escape')
  await expect(link).toBeHidden()
  await expect(service).toBeFocused()
  await page.getByRole('button', { name: 'Quick settings' }).click()
  await expect(page.getByRole('link', { name: 'Profile' })).toBeVisible()
  await page.locator('.workspace-shade').click({ position: { x: 12, y: 400 } })
  await expect(page.locator('.account-panel')).toBeHidden()
  await page.locator('.below').click()
  const bar = page.locator('.topbar')
  await expect(bar).not.toBeInViewport()
  await expect(page.locator('.overview h2').first()).toBeInViewport()
  await page.evaluate(() => window.scrollBy(0, -80))
  await expect(bar).toBeInViewport({ ratio: 0.99 })
  for (const width of [1440, 1280, 820, 390, 320]) {
    await page.setViewportSize({ width, height: 800 })
    if (width <= 820) {
      await page.getByLabel('Open menu').click()
      await service.click()
      await expect(link).toBeVisible()
      await page.keyboard.press('Escape')
      await expect(link).toBeHidden()
      await page.keyboard.press('Escape')
      await expect(page.getByLabel('Open menu')).toBeFocused()
    }
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(width)
  }
})

test('translated labels, empty results and filters survive a language change on a small screen', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 720 })
  await page.goto('/vehicles')
  await submitSignIn(page, 'owner', 'Owner123')
  const field = page.locator('.filter-bar input')
  const plate = page.locator('.records tbody td').first()
  await expect(plate).toHaveAttribute('data-label', /VIN/)
  await field.fill('NO-RESULT')
  await page.locator('.settings-toggle').click()
  await page.locator('.topbar .locale-switch').click()
  await expect(field).toHaveValue('NO-RESULT')
  await expect(plate).toHaveAttribute('data-label', '车牌 / VIN')
  await page.getByRole('button', { name: '查询' }).click()
  await expect(page.locator('.table-card .state-panel')).toContainText('暂无数据')
  await page.getByRole('button', { name: '重置' }).click()
  await expect(plate).toBeVisible()
  await expect(page.locator('.table-card')).toBeInViewport()
  expect(await page.locator('.table-wrap').evaluate((el) => el.scrollWidth - el.clientWidth)).toBe(0)
})

test('photograph fills the dashboard and scroll direction controls the minimal navigation', async ({ page }) => {
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  await expect(page.locator('.metric')).toHaveCount(4)
  const header = page.locator('.topbar')
  const service = page.locator('.nav-category button').first()
  const photo = page.locator('.workspace-photo.dashboard img')
  await expect(page.locator('.greeting')).toHaveCount(0)
  await expect(page.locator('.dashboard-lead')).not.toContainText(/Good (morning|afternoon|evening)|演示管理员/)
  await service.hover()
  await expect(service).toHaveAttribute('aria-expanded', 'true')
  for (const item of ['.category.router-link-active', '.category[aria-expanded=true]', '.subnav a:visible']) {
    const link = header.locator(item).first()
    await expect(link).toHaveCSS('text-decoration-line', 'none')
    expect(await link.evaluate((el) => getComputedStyle(el, '::after').content)).toBe('none')
  }
  await page.mouse.wheel(0, 240)
  await expect(header).not.toBeInViewport()
  await expect(page.locator('.workspace-shade')).not.toHaveClass(/shown/)
  await page.keyboard.press('Tab')
  await page.keyboard.press('Tab')
  await expect(header).toBeInViewport({ ratio: 0.99 })
  await page.mouse.click(24, 170)
  for (const width of [1440, 390]) {
    await page.setViewportSize({ width, height: 800 })
    await page.evaluate(() => scrollTo(0, 0))
    await expect(header).toBeInViewport({ ratio: 0.99 })
    await expect(photo).toHaveCSS('mask-image', 'none')
    await expect(photo).toHaveCSS('width', width + 'px')
    await expect(photo).toHaveCSS('height', '800px')
    await expect(page.locator('.lead-action')).toBeInViewport({ ratio: 1 })
    await page.evaluate(() => scrollTo(0, 240))
    await expect(header).not.toBeInViewport()
    await page.evaluate(() => scrollBy(0, -4))
    await expect(header).not.toHaveCSS('pointer-events', 'auto')
    await page.evaluate(() => scrollBy(0, -30))
    await expect(header).toBeInViewport({ ratio: 0.99 })
    await page.locator('.settings-toggle').click()
    await page.evaluate(() => scrollBy(0, 150))
    await expect(page.locator('.account-panel')).toBeInViewport()
    await page.keyboard.press('Escape')
    await expect(page.locator('.settings-toggle')).toBeFocused()
    // Keep the keyboard target visible until Tab leaves the header.
    await page.evaluate(() => scrollBy(0, 100))
    await expect(header).toHaveClass(/nav-away/)
    await expect(header).toBeInViewport({ ratio: 0.99 })
    await page.keyboard.press('Tab')
    await expect(page.locator('.metric').first()).toBeFocused()
    await expect(header).not.toBeInViewport()
  }
})
