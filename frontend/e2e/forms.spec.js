import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { test, expect } from '@playwright/test'
import { submitSignIn } from './signin.js'
import { formScenes } from '../src/components/formScenes.js'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const mediaRoot = path.resolve(__dirname, '../public/media')
const formsDir = path.join(mediaRoot, 'forms')

test('all 24 form scenes are unique local WebP assets without collisions', async () => {
  const entries = Object.entries(formScenes)
  expect(entries).toHaveLength(24)

  const seenFiles = new Set()
  const existingOther = new Set()
  for (const sub of ['.', 'workspace', 'studies']) {
    for (const file of fs.readdirSync(path.join(mediaRoot, sub))) {
      if (file.endsWith('.webp')) existingOther.add(`${sub}/${file}`)
    }
  }

  for (const [key, scene] of entries) {
    expect(scene.src).toBe(`/media/forms/${key}.webp`)
    expect(['photo', 'sketch']).toContain(scene.kind)
    expect(seenFiles.has(scene.src)).toBe(false)
    seenFiles.add(scene.src)
    const diskPath = path.join(formsDir, `${key}.webp`)
    expect(fs.existsSync(diskPath), `missing ${diskPath}`).toBe(true)
    expect(fs.statSync(diskPath).size).toBeGreaterThan(4096)
    expect(existingOther.has(`forms/${key}.webp`)).toBe(false)
  }

  const diskFiles = fs.readdirSync(formsDir).filter((f) => f.endsWith('.webp'))
  expect(diskFiles).toHaveLength(24)
})

test('every form scene image decodes cleanly, registration swaps art, and staged modals respond cleanly', async ({
  page,
}) => {
  test.setTimeout(90000)

  // Public login vs register background switch
  await page.setViewportSize({ width: 1440, height: 900 })
  await page.goto('/login')
  const loginImg = page.locator('#account .account-art img')
  await expect(loginImg).toHaveAttribute('src', '/media/cockpit.webp')
  await loginImg.evaluate((img) => img.decode())

  await page.goto('/register')
  const regImg = page.locator('#account .account-art img')
  await expect(regImg).toHaveAttribute('src', '/media/forms/register.webp')
  await regImg.evaluate((img) => img.decode())

  // Batch decode check for all 24 WebP assets served by Vite/Nginx
  const srcs = Object.values(formScenes).map((s) => s.src)
  const decoded = await page.evaluate(async (urls) => {
    const results = []
    for (const url of urls) {
      const img = new Image()
      img.src = url
      try {
        await img.decode()
        results.push({ url, w: img.naturalWidth, h: img.naturalHeight })
      } catch (err) {
        results.push({ url, error: String(err) })
      }
    }
    return results
  }, srcs)
  for (const item of decoded) {
    expect(item.error, `failed to decode ${item.url}`).toBeUndefined()
    expect(item.w).toBeGreaterThan(400)
    expect(item.h).toBeGreaterThan(400)
  }

  // Sign in as admin to check split, compact, wide banner, sketch, profile inline, and parens fixes
  await page.goto('/login')
  await submitSignIn(page, 'admin', 'Admin123')
  await expect(page).toHaveURL(/\/dashboard$/)

  const checkModal = async (expectedSrc, { wide = false, compact = false, kind = 'photo' } = {}) => {
    const dialog = page.getByRole('dialog')
    await expect(dialog).toBeVisible()
    await expect(dialog).toHaveClass(/modal-staged/)
    if (wide) await expect(dialog).toHaveClass(/modal-wide/)
    if (compact) await expect(dialog).toHaveClass(/modal-compact/)
    const stage = dialog.locator('.modal-stage')
    await expect(stage).toHaveClass(new RegExp(`modal-stage-${kind}`))
    const img = stage.locator('img')
    await expect(img).toHaveAttribute('src', expectedSrc)
    await img.evaluate((el) => el.decode())

    const overflowDesktop = await dialog.evaluate((el) => el.scrollWidth - el.clientWidth)
    expect(overflowDesktop).toBeLessThanOrEqual(1)

    const rects = await dialog.evaluate((el) => {
      const s = el.querySelector('.modal-stage').getBoundingClientRect()
      const m = el.querySelector('.modal-main').getBoundingClientRect()
      return { sx: s.x, sy: s.y, sw: s.width, sh: s.height, mx: m.x, my: m.y }
    })
    if (wide) {
      expect(rects.my).toBeGreaterThanOrEqual(rects.sy + rects.sh - 2)
    } else {
      expect(rects.mx).toBeGreaterThanOrEqual(rects.sx + rects.sw - 2)
    }

    // Verify mobile stacks cleanly with zero horizontal overflow
    await page.setViewportSize({ width: 390, height: 844 })
    const mRects = await dialog.evaluate((el) => {
      const s = el.querySelector('.modal-stage').getBoundingClientRect()
      const m = el.querySelector('.modal-main').getBoundingClientRect()
      return { sy: s.y, sh: s.height, my: m.y }
    })
    expect(mRects.my).toBeGreaterThanOrEqual(mRects.sy + mRects.sh - 2)
    const overflowMobile = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
    expect(overflowMobile).toBeLessThanOrEqual(1)
    await page.setViewportSize({ width: 1280, height: 720 })
  }

  // Split photo: vehicle modal & wide banner: vehicle history
  await page.goto('/vehicles')
  await page.getByRole('button', { name: 'Add vehicle' }).click()
  await checkModal('/media/forms/vehicle.webp', { kind: 'photo' })
  await page.keyboard.press('Escape')

  await page.getByRole('button', { name: 'Service history' }).first().click()
  await checkModal('/media/forms/vehicle-history.webp', { wide: true, kind: 'photo' })
  await page.keyboard.press('Escape')

  // Split sketch: user modal & wide sketch: permissions modal
  await page.goto('/users')
  await page.getByRole('button', { name: 'New user' }).click()
  await checkModal('/media/forms/user.webp', { kind: 'sketch' })
  await page.keyboard.press('Escape')

  await page.goto('/roles')
  await page.getByRole('button', { name: 'Edit permissions' }).first().click()
  await checkModal('/media/forms/permissions.webp', { wide: true, kind: 'sketch' })
  // Non-text modal should focus the dialog container itself rather than a checkbox with a harsh red ring
  const permDialog = page.getByRole('dialog')
  await expect(permDialog.locator('input[type="checkbox"]').first()).not.toBeFocused()
  await expect(permDialog.locator('.locale-switch')).not.toBeFocused()
  await expect(permDialog).toHaveCSS('outline-style', 'none')
  await page.keyboard.press('Escape')

  // Reject appointment modal uses natural English "Booking" and clean container
  await page.goto('/appointments')
  await page.getByRole('button', { name: 'Decline' }).first().click()
  await expect(page.getByRole('dialog')).toContainText('Booking APPT-DEMO-001 will be declined.')
  await page.keyboard.press('Escape')

  // Compact photo + parens check: stock-in modal
  await page.goto('/parts')
  await page.getByRole('button', { name: 'Stock in' }).first().click()
  await checkModal('/media/forms/stock-in.webp', { compact: true, kind: 'photo' })
  await expect(page.getByRole('dialog')).toContainText(/Quantity \([^)]+\)/)
  await page.getByRole('dialog').locator('.locale-switch').click()
  await expect(page.getByRole('dialog')).toContainText(/入库数量（[^）]+）/)
  await page.getByRole('dialog').locator('.locale-switch').click()
  await page.keyboard.press('Escape')

  // Work orders dropdown owner name + parens check
  await page.goto('/work-orders')
  await page.getByRole('button', { name: 'New walk-in' }).click()
  await checkModal('/media/forms/work-order.webp', { kind: 'photo' })
  const optionText = await page.getByRole('dialog').locator('select').first().textContent()
  expect(optionText).toContain('Owner:')
  expect(optionText).not.toContain('Owner #')
  await page.keyboard.press('Escape')

  // Profile inline form cards (photo + sketch)
  await page.goto('/profile')
  const profileImgs = page.locator('.profile-form-stage img')
  await expect(profileImgs).toHaveCount(2)
  await expect(profileImgs.nth(0)).toHaveAttribute('src', '/media/forms/profile-info.webp')
  await expect(profileImgs.nth(1)).toHaveAttribute('src', '/media/forms/profile-password.webp')
  await profileImgs.nth(0).evaluate((img) => img.decode())
  await profileImgs.nth(1).evaluate((img) => img.decode())
})

test('reduced motion disables staged modal entrance animations', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto('/login')
  await submitSignIn(page, 'owner', 'Owner123')
  await expect(page).toHaveURL(/\/dashboard$/)
  await page.goto('/vehicles')
  await page.getByRole('button', { name: 'Add vehicle' }).click()
  const dialog = page.getByRole('dialog')
  await expect(dialog).toHaveCSS('animation-name', 'none')
  await expect(dialog.locator('.modal-stage img')).toHaveCSS('animation-name', 'none')
})
