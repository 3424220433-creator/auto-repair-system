import { test, expect } from '@playwright/test'
import { submitSignIn } from './signin.js'

test('the public site preserves the film, form and locale across its account routes', async ({ page }) => {
  await page.goto('/')
  const video = page.locator('video')
  await expect(page.locator('html')).toHaveAttribute('lang', 'en')
  await expect(page.locator('h1')).toContainText('Back on')
  await expect(page.getByRole('dialog')).toHaveCount(0)
  await expect(video).toHaveJSProperty('paused', false)
  await page.getByRole('button', { name: 'Pause film' }).click()
  await expect(video).toHaveJSProperty('paused', true)
  await page.getByRole('link', { name: 'Sign In' }).click()
  const modal = page.getByRole('dialog')
  await modal.getByLabel('Username').fill('demo')
  await modal.locator('.locale-switch').click()
  await expect(modal.getByLabel('用户名')).toHaveValue('demo')
  await page.keyboard.press('Escape')
  await expect(modal).toHaveCount(0)
  await expect(page.locator('.sign-link')).toBeFocused()
  await expect(video).toHaveJSProperty('paused', true)
  await page.reload()
  await expect(page.getByText('探索服务', { exact: true })).toBeVisible()
  await page.locator('.mast .locale-switch').click()
  await page.locator('.explore').first().click()
  await expect(page.locator('.studio')).toBeInViewport({ ratio: 0.8 })
  await expect(video).toHaveJSProperty('paused', true)
  await expect(page.locator('.shot')).toHaveCount(4)
  const mast = page.locator('.mast')
  await expect(mast).not.toBeInViewport()
  await expect.poll(() => page.locator('#services').evaluate((el) => Math.abs(el.getBoundingClientRect().top))).toBeLessThan(2)
  await page.mouse.wheel(0, -90)
  await expect(mast).toBeInViewport({ ratio: 0.99 })
  await page.locator('nav a[href="#process"]').click()
  await expect(page.locator('.journey')).toBeInViewport()
  await expect(page.locator('.journey li')).toHaveCount(5)
  await page.locator('.finish .explore').click()
  await expect(page).toHaveURL(/login\?redirect=/)
  await modal.getByRole('link', { name: 'Create an account' }).click()
  await expect(modal.getByLabel('Full name')).toBeVisible()
  const name = 'revline_' + Date.now()
  await modal.getByLabel('Username').fill(name)
  await modal.getByLabel('Full name').fill('New Owner')
  await modal.locator('[type=password]').first().fill('Revline123')
  await modal.locator('[type=password]').last().fill('Revline123')
  await modal.locator('button[type=submit]').click()
  await expect(modal.locator('.form-success')).toBeVisible()
  await submitSignIn(page, name, 'Revline123')
  await expect(page).toHaveURL(/\/appointments$/)
  await expect(page.locator('h1')).toHaveText('Appointments')
  await expect(page.locator('.workspace-nav a[href="/users"]')).toHaveCount(0)
  await page.goto('/users')
  await expect(page).toHaveURL(/\/403$/)
  await page.getByRole('link', { name: 'Back to dashboard' }).click()
  await expect(page).toHaveURL(/\/dashboard$/)
  await page.locator('.workspace-brand').click()
  await expect(page.locator('.sign-link')).toHaveText('Dashboard')
  await page.locator('.sign-link').click()
  await page.getByRole('button', { name: 'Quick settings' }).click()
  await page.getByRole('button', { name: 'Sign out' }).click()
  await expect(page).toHaveURL(/\/$/)
})

test('reduced motion, direct links and mobile layout', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.setViewportSize({ width: 390, height: 844 })
  await page.goto('/')
  await expect(page.locator('video')).toHaveJSProperty('paused', true)
  await expect(page.locator('.site')).not.toHaveClass(/cinematic/)
  await page.getByLabel('Open menu').click()
  await page.getByRole('link', { name: 'Services' }).click()
  await expect(page.locator('#services')).toBeInViewport({ ratio: 0.8 })
  await page.goto('/work-orders?from=home')
  await submitSignIn(page, 'owner', 'Owner123')
  await expect(page).toHaveURL(/\/work-orders\?from=home$/)
  await page.getByLabel('Open menu').click()
  await page
    .locator('.workspace-nav')
    .getByRole('button', { name: /service/i })
    .click()
  await page.locator('.workspace-nav a[href="/vehicles"]').click()
  await expect(page.locator('tbody')).toContainText('沪DEMO01')
  await expect(page.getByRole('heading', { name: 'Vehicles', exact: true, level: 1 })).toBeVisible()
  await page.getByRole('button', { name: 'Add vehicle' }).click()
  const modal = page.getByRole('dialog')
  await modal.locator('input').first().fill('沪DEMO99')
  await modal.locator('.locale-switch').click()
  await expect(modal.locator('input').first()).toHaveValue('沪DEMO99')
  await expect(modal).toContainText('保存车辆')
  await page.keyboard.press('Escape')
  await expect(modal).toHaveCount(0)
  await page.getByLabel('快捷设置').click()
  await page.getByRole('button', { name: '退出' }).click()
  await expect(page).toHaveURL(/\/$/)
})

test('administrator navigation and system tools in both languages', async ({ page }) => {
  test.setTimeout(90000)
  const problems = []
  page.on('pageerror', (e) => problems.push(e.message))
  page.on('console', (m) => {
    if (m.type() === 'warning' && /intlify|Vue warn/.test(m.text())) problems.push(m.text())
  })
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  await expect(page).toHaveURL(/\/dashboard$/)
  const nav = page.getByRole('navigation', { name: 'Main navigation' })
  await expect(nav.locator('.category')).toHaveCount(5)
  await expect(nav.locator('.subnav a')).toHaveCount(11)
  const urls = [
    '/dashboard',
    '/profile',
    '/vehicles',
    '/appointments',
    '/work-orders',
    '/requisitions',
    '/quality',
    '/settlements',
    '/parts',
    '/inventory',
    '/users',
    '/roles',
    '/audit-logs',
  ]
  const photos = new Set()
  for (const url of urls) {
    if (url === '/profile') {
      await page.getByRole('button', { name: 'Quick settings' }).click()
      await page.locator('#workspace-account a').click()
    } else {
      const link = nav.locator('a[href="' + url + '"]')
      if (url !== '/dashboard')
        await nav
          .locator('.nav-category')
          .filter({ has: page.locator('a[href="' + url + '"]') })
          .locator('button')
          .click()
      await link.click()
    }
    await expect(page).toHaveURL(url)
    const photo = page.locator('.workspace-photo img[src="/media/workspace' + url + '.webp"]')
    await expect(photo).toBeVisible()
    await photo.evaluate((img) => img.decode())
    photos.add(await photo.getAttribute('src'))
    if (url === '/dashboard') await expect(page.getByRole('heading', { level: 1 })).toHaveText('Dashboard')
    else await expect(page.locator('h1')).toBeVisible()
    await expect(page.locator('.state-panel .spinner')).toHaveCount(0)
    await expect(page.locator('.state-error')).toHaveCount(0)
    await expect(page.locator('h1')).not.toContainText('undefined')
    await page.locator('.settings-toggle').click()
    await page.locator('.topbar .locale-switch').click()
    await expect(page.locator('html')).toHaveAttribute('lang', 'zh-CN')
    await expect(page.locator('h1')).toContainText(/[\u4e00-\u9fa5]/)
    await page.locator('.settings-toggle').click()
    await page.locator('.topbar .locale-switch').click()
    if (url === '/users') {
      await page.getByRole('button', { name: 'New user' }).click()
      await expect(page.getByRole('dialog')).toContainText('Initial password')
      await page.keyboard.press('Escape')
    } else if (url === '/roles') {
      await page.getByRole('button', { name: 'Edit permissions' }).first().click()
      await expect(page.getByRole('dialog')).toContainText('Save permissions')
      await page.keyboard.press('Escape')
    } else if (url === '/audit-logs') {
      await page.locator('.filter-bar select').first().selectOption({ label: 'Authentication' })
      await page.getByRole('button', { name: 'Search' }).click()
      await expect(page.locator('tbody')).toContainText('Sign-in')
    }
    await page.setViewportSize({ width: 390, height: 844 })
    expect(await page.evaluate(() => document.documentElement.scrollWidth), url).toBeLessThanOrEqual(390)
    await page.setViewportSize({ width: 1280, height: 820 })
  }
  await page.getByRole('button', { name: 'Quick settings' }).click()
  await page.getByRole('button', { name: 'Sign out' }).click()
  await expect(page).toHaveURL(/\/$/)
  expect(photos.size).toBe(urls.length)
  expect(problems).toEqual([])
})
