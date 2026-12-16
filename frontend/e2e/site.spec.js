import { test, expect } from '@playwright/test'
import { submitSignIn } from './signin.js'

test('the public site preserves the film, form and locale across its account routes', async ({ page }) => {
  await page.goto('/')
  const video = page.locator('video')
  await expect(page.locator('html')).toHaveAttribute('lang', 'en')
  await expect(page.locator('h1')).toContainText('Back on')
  await expect(page.getByRole('dialog')).toHaveCount(0)
  await expect(video).toHaveJSProperty('paused', false)
  await expect(page.locator('h1')).toContainText('the road.')
  const form = page.locator('#account')
  const gear = page.locator('.mast .settings-toggle')
  const language = page.locator('.mast .locale-switch')
  await expect(form).not.toBeInViewport()
  await expect(form.locator('.captcha-image')).toHaveCount(0)
  await expect(language).toBeHidden()
  await expect(page.locator('.mast nav a').last()).toHaveText('Sign In')
  await page.getByRole('link', { name: 'Sign In' }).click()
  await expect(page).toHaveURL('/login')
  await expect(form).toBeInViewport({ ratio: 0.98 })
  await expect(page.getByRole('dialog')).toHaveCount(0)
  await expect(video).toHaveJSProperty('paused', true)
  await expect(form.locator('.captcha-image')).toBeVisible()
  await form.getByLabel('Username').fill('demo')
  await gear.hover()
  await expect(language).toBeVisible()
  await language.click()
  await expect(form.getByLabel('用户名')).toHaveValue('demo')
  await expect(page.locator('body')).not.toContainText('。')
  await expect(page.locator('h1')).toContainText('公路')
  await page.reload()
  await expect(form).toBeInViewport({ ratio: 0.98 })
  await expect(page.getByText('探索服务', { exact: true })).toBeVisible()
  await gear.press('ArrowDown')
  await expect(language).toBeFocused()
  await page.keyboard.press('Escape')
  await expect(gear).toBeFocused()
  await gear.click()
  await language.click()
  await page.locator('.mast nav a[href="#overview"]').click()
  await expect(page.locator('#overview')).toBeInViewport({ ratio: 0.99 })
  await expect(video).toHaveJSProperty('paused', false)
  await page.locator('.explore').first().click()
  await expect(page.locator('.studio')).toBeInViewport({ ratio: 0.8 })
  await expect(video).toHaveJSProperty('paused', true)
  await expect(page.locator('.shot')).toHaveCount(4)
  const mast = page.locator('.mast')
  await expect(mast).not.toBeInViewport()
  await expect
    .poll(() => page.locator('#services').evaluate((el) => Math.abs(el.getBoundingClientRect().top)))
    .toBeLessThan(2)
  await page.mouse.wheel(0, -90)
  await expect(mast).toBeInViewport({ ratio: 0.99 })
  await page.locator('nav a[href="#process"]').click()
  await expect(page.locator('.journey')).toBeInViewport()
  await expect(page.locator('.journey li')).toHaveCount(5)
  await page.locator('.finish .explore').click()
  await expect(page).toHaveURL(/login\?redirect=/)
  await expect(form).toBeInViewport({ ratio: 0.98 })
  await form.getByRole('link', { name: 'Create an account' }).click()
  await expect(page).toHaveURL(/register\?redirect=/)
  await expect(form.getByLabel('Full name')).toBeVisible()
  const name = 'revline_' + Date.now()
  await form.getByLabel('Username').fill(name)
  await form.getByLabel('Full name').fill('New Owner')
  await form.locator('[type=password]').first().fill('Revline123')
  await form.locator('[type=password]').last().fill('Revline123')
  await form.locator('button[type=submit]').click()
  await expect(form.locator('.form-success')).toBeVisible()
  await submitSignIn(page, name, 'Revline123')
  await expect(page).toHaveURL(/\/appointments$/)
  await expect(page.locator('h1')).toHaveText('Appointments')
  await expect(page.locator('.workspace-nav a[href="/users"]')).toHaveCount(0)
  await page.goto('/users')
  await expect(page).toHaveURL(/\/403$/)
  await page.getByRole('link', { name: 'Back to dashboard' }).click()
  await expect(page).toHaveURL(/\/dashboard$/)
  await page.locator('.workspace-brand').click()
  await expect(form).toHaveCount(0)
  await expect(page.locator('.sign-link')).toHaveText('Dashboard')
  await page.locator('.sign-link').click()
  await page.getByRole('button', { name: 'Quick settings' }).click()
  await page.getByRole('button', { name: 'Sign out' }).click()
  await expect(page).toHaveURL(/\/$/)
  await expect(page.locator('.toast')).toHaveCount(0)
  await expect(page.locator('#overview')).toBeInViewport()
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
  await expect(page).toHaveURL('/work-orders?from=home')
  await page.locator('.topbar').getByLabel('Open menu').click()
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
  await expect(page.locator('.toast')).toHaveCount(0)
  await expect(page.locator('#overview')).toBeInViewport()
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
    await expect(page.locator('body')).not.toContainText('。')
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
  await expect(page.locator('.toast')).toHaveCount(0)
  await expect(page.locator('#overview')).toBeInViewport()
  expect(photos.size).toBe(urls.length)
  expect(problems).toEqual([])
})

test('natural scroll reaches a working sign-in form with fresh codes and demo accounts', async ({ page }) => {
  await page.setViewportSize({ width: 1280, height: 720 })
  await page.goto('/')
  const account = page.locator('#account')
  const picture = account.locator('.captcha-image')
  await expect(account).toBeAttached()
  await expect(picture).toHaveCount(0)
  await page.evaluate(() => window.scrollTo(0, document.documentElement.scrollHeight))
  await expect(page).toHaveURL('/')
  await expect(account.locator('.auth-form')).toBeInViewport({ ratio: 1 })
  await expect(picture).toBeVisible()
  await expect(page.locator('.mast')).toBeInViewport()
  const header = await page.locator('.mast').boundingBox()
  expect((await page.locator('#account-title').boundingBox()).y).toBeGreaterThan(header.height)
  await account.locator('summary').click()
  await expect(account.locator('.demo-accounts button')).toHaveCount(7)
  await account.getByRole('button', { name: 'owner', exact: true }).click()
  await expect(account.getByLabel('Username')).toHaveValue('owner')
  await account.getByLabel('Password', { exact: true }).fill('example')
  await account.getByRole('button', { name: 'Show password' }).click()
  await expect(page.locator('#login-password')).toHaveAttribute('type', 'text')
  await account.getByRole('button', { name: 'Hide password' }).click()
  await expect(page.locator('#login-password')).toHaveAttribute('type', 'password')
  const firstCode = await picture.getAttribute('src')
  await page.locator('#login-captcha-code').fill('test')
  await account.getByRole('button', { name: 'Refresh verification image' }).click()
  await expect(picture).not.toHaveAttribute('src', firstCode)
  await expect(page.locator('#login-captcha-code')).toHaveValue('')
  await submitSignIn(page, 'owner', 'Owner123')
  await expect(page).toHaveURL('/dashboard')
})

test('mobile navigation, registration and settings share the last section', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 667 })
  await page.goto('/')
  await page.getByLabel('Open menu').click()
  await page.locator('.mast nav .sign-link').click()
  await expect(page).toHaveURL('/login')
  await expect(page.locator('.mast nav')).toBeHidden()
  await expect(page.locator('.captcha-image')).toBeInViewport()
  await page.getByRole('link', { name: 'Create an account' }).click()
  await expect(page).toHaveURL('/register')
  await page.getByLabel('Full name').fill('Test')
  await page.locator('.mast .settings-toggle').click()
  await page.locator('#site-settings .locale-switch').click()
  await expect(page.getByLabel('真实姓名')).toHaveValue('Test')
  await expect(page.locator('body')).not.toContainText('。')
  await page.getByRole('link', { name: '直接登录' }).click()
  await expect(page).toHaveURL('/login')
  await expect(page.locator('.auth-form')).toBeInViewport()
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(375)
})

test('process steps complete in view as the silhouette glides in from the right', async ({ page }) => {
  const readProcess = () =>
    page.evaluate(() => {
      const car = document.querySelector('#process .drawing-silhouette')
      const last = document.querySelector('.journey li:last-child')
      const carMatrix = new DOMMatrixReadOnly(getComputedStyle(car).transform)
      const lastStyle = getComputedStyle(last)
      const lastMatrix = new DOMMatrixReadOnly(lastStyle.transform)
      return {
        tx: carMatrix.m41,
        carTransform: getComputedStyle(car).transform,
        lastOpacity: Number(lastStyle.opacity),
        lastTy: lastMatrix.m42,
        overflowX: document.documentElement.scrollWidth - innerWidth,
      }
    })

  for (const viewport of [
    { width: 1280, height: 720 },
    { width: 1865, height: 928 },
  ]) {
    await page.setViewportSize(viewport)
    await page.goto('/')
    await page.evaluate(() => {
      const intro = document.querySelector('.journey-intro')
      window.scrollTo({ top: intro.getBoundingClientRect().top + scrollY - innerHeight * 0.65, behavior: 'instant' })
    })
    await expect.poll(async () => (await readProcess()).tx).toBeGreaterThan(40)
    expect((await readProcess()).overflowX).toBe(0)

    await page.evaluate(() => {
      const section = document.querySelector('#process')
      const rect = section.getBoundingClientRect()
      const centered = rect.top + scrollY + (rect.height - innerHeight) / 2
      window.scrollTo({ top: centered - 48, behavior: 'instant' })
    })
    await expect
      .poll(async () => {
        const s = await readProcess()
        return s.tx > 40 && s.lastOpacity < 0.9
      })
      .toBe(true)

    await page.evaluate(() => {
      const section = document.querySelector('#process')
      const rect = section.getBoundingClientRect()
      const centered = rect.top + scrollY + (rect.height - innerHeight) / 2
      window.scrollTo({ top: centered, behavior: 'instant' })
    })
    await expect
      .poll(async () => {
        const s = await readProcess()
        return Math.abs(s.tx) < 1 && s.lastOpacity === 1 && Math.abs(s.lastTy) < 1 && s.overflowX === 0
      })
      .toBe(true)
    await page.locator('#process .drawing-silhouette img').evaluate((img) => img.decode())
  }

  await page.setViewportSize({ width: 390, height: 844 })
  await page.goto('/')
  await page.evaluate(() => {
    const intro = document.querySelector('.journey-intro')
    window.scrollTo({ top: intro.getBoundingClientRect().top + scrollY - innerHeight * 0.65, behavior: 'instant' })
  })
  await expect.poll(async () => (await readProcess()).tx).toBeGreaterThan(20)
  expect((await readProcess()).overflowX).toBe(0)

  await page.emulateMedia({ reducedMotion: 'reduce' })
  await expect.poll(async () => (await readProcess()).carTransform).toBe('none')
  const reducedState = await readProcess()
  expect(reducedState.lastOpacity).toBe(1)
  expect(reducedState.overflowX).toBe(0)
})
