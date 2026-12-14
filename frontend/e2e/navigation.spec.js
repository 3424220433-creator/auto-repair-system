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
    vehicles: 'silhouette', appointments: 'cockpit', 'work-orders': 'engine', quality: 'brakes',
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
