import { test, expect } from '@playwright/test'
import { submitSignIn } from './signin.js'

async function checkTransparentScroll(page, header) {
  const start = await header.boundingBox()
  await page.evaluate(() => scrollTo(0, 38))
  await expect.poll(() => page.evaluate(() => scrollY)).toBe(38)
  await expect(header).toBeInViewport({ ratio: 0.99 })
  await expect(header).toHaveCSS('background-color', 'rgba(0, 0, 0, 0)')
  await expect(header).toHaveCSS('background-image', 'none')
  expect((await header.boundingBox()).height).toEqual(start.height)
  await page.evaluate(() => scrollTo(0, 64))
  await expect(header).not.toBeInViewport()
  await page.evaluate(() => scrollBy(0, -14))
  await expect(header).toBeInViewport({ ratio: 0.99 })
  await expect(header).toHaveCSS('background-color', 'rgba(0, 0, 0, 0)')
}

test('small scrolls keep both headers transparent until they retract', async ({ page }) => {
  await page.goto('/')
  await expect(page.locator('.mast')).toBeVisible()
  await checkTransparentScroll(page, page.locator('.mast'))
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  await expect(page.locator('.metric')).toHaveCount(4)
  await checkTransparentScroll(page, page.locator('.topbar'))
})

test('opening a category shades the links and leaves the lower photograph untouched', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  await page.locator('.workspace-photo.dashboard img').evaluate((image) => image.decode())
  await expect(page.locator('.metric')).toHaveCount(4)
  const { width, height } = page.viewportSize()
  const crop = () => page.screenshot({ clip: { x: 0, y: Math.floor(height / 2), width, height: 80 } })
  const original = await crop()
  await page.locator('.nav-category button').first().hover()
  await expect(page.locator('.subnav a:visible').first()).toBeVisible()
  const shade = page.locator('.workspace-shade.shown')
  expect(await shade.evaluate((el) => getComputedStyle(el, '::before').opacity)).toBe('1')
  expect((await crop()).equals(original)).toBe(true)
})

test('service drawings follow records and stay legible with motion disabled on mobile', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 })
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto('/vehicles')
  await submitSignIn(page, 'admin', 'Admin123')
  for (const [pageName, plate] of Object.entries({
    vehicles: 'plan',
    appointments: 'cockpit',
    'work-orders': 'engine',
    quality: 'brakes',
    requisitions: 'damper',
    settlements: 'key',
    parts: 'gears',
    inventory: 'bearing',
  })) {
    if (pageName !== 'vehicles') await page.goto('/' + pageName)
    const drawing = page.locator('.service-note img')
    await expect(drawing).toHaveAttribute('src', '/media/studies/' + plate + '.webp')
    await drawing.scrollIntoViewIfNeeded()
    await drawing.evaluate((image) => image.decode())
    await expect(drawing).toHaveCSS('animation-name', 'none')
    await expect(drawing).toHaveCSS('mask-image', 'none')
    const records = await page.locator('.table-card').first().boundingBox()
    expect((await drawing.boundingBox()).y).toBeGreaterThan(records.y + records.height)
  }
})

test('one settings button supports hover, keyboard, notifications and touch-sized layouts', async ({ page }) => {
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  const gear = page.getByRole('button', { name: 'Quick settings' })
  const panel = page.locator('#workspace-settings')
  await expect(page.locator('.user-area button:visible')).toHaveCount(1)
  await gear.hover()
  await expect(panel).toBeVisible()
  await panel.locator('.notifications').hover()
  await expect(panel.locator('.locale-switch')).toBeVisible()
  await page.mouse.move(0, 360)
  await expect(panel).toBeHidden()
  await gear.focus()
  await page.keyboard.press('ArrowDown')
  await expect(page.getByRole('link', { name: 'Profile' })).toBeFocused()
  await page.keyboard.press('Tab')
  await expect(panel.locator('.locale-switch')).toBeFocused()
  await page.keyboard.press('Tab')
  await page.keyboard.press('Enter')
  await expect(page.getByRole('button', { name: 'Back to settings' })).toBeFocused()
  await page.keyboard.press('Escape')
  await expect(panel.locator('.notifications')).toBeFocused()
  await page.keyboard.press('Escape')
  await expect(gear).toBeFocused()
  for (const width of [820, 390, 320]) {
    await page.setViewportSize({ width, height: 680 })
    await page.getByLabel('Open menu').click()
    await gear.click()
    await expect(page.locator('.workspace-nav')).toBeHidden()
    await expect(panel).toBeInViewport({ ratio: 0.99 })
    await panel.locator('.notifications').click()
    await expect(page.locator('.notice-panel')).toBeInViewport({ ratio: 0.99 })
    await page.mouse.click(12, 550)
    await expect(panel).toBeHidden()
  }
})

test('scroll changes the workshop light, then a drawing settles after one pass', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'no-preference' })
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  const photo = page.locator('.workspace-photo.dashboard img')
  await expect(photo).toBeVisible()
  const light = () => page.locator('.app-shell').evaluate((el) => getComputedStyle(el, '::before').opacity)
  const initial = await photo.evaluate((el) => getComputedStyle(el).transform)
  expect(Number(await light())).toBe(0)
  await page.evaluate(() => scrollTo(0, innerHeight * 0.55))
  await expect.poll(async () => Number(await light())).toBeGreaterThan(0)
  await expect(photo).not.toHaveCSS('transform', initial)
  await expect(page.locator('.process-body img')).toHaveAttribute('src', '/media/studies/chassis.webp')
  await page.goto('/inventory')
  const bearing = page.locator('.drawing-bearing')
  await bearing.scrollIntoViewIfNeeded()
  await expect(bearing).toHaveClass(/studying/)
  await expect
    .poll(() => bearing.evaluate((el) => getComputedStyle(el, '::before').translate))
    .not.toMatch(/^(none|0px|0%)$/)
  await expect(bearing).not.toHaveClass(/studying/)
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await expect(page.locator('.workspace-photo img')).toHaveCSS('transform', 'none')
  await expect(bearing).toHaveCSS('animation-name', 'none')
})
