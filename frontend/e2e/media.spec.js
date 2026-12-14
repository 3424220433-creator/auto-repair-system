import { test, expect } from '@playwright/test'

test('GT3 RS film keeps its controls, mask and framing when the device rotates', async ({ page }) => {
  await page.setViewportSize({ width: 1440, height: 900 })
  await page.goto('/')
  const film = page.locator('.film')
  const video = film.locator('video')
  await expect(video).toHaveAttribute('poster', '/media/drive-wide.jpg')
  await expect(video).toHaveAttribute('src', '/media/drive-wide.mp4')
  await expect(video).toHaveJSProperty('muted', true)
  await expect(video).toHaveJSProperty('loop', true)
  await expect(video).toHaveJSProperty('duration', 18)
  await expect(video).toHaveJSProperty('videoWidth', 1920)
  await expect(page.locator('.transport > *')).toHaveCount(1)
  await expect(page.locator('.film-meter')).toHaveCount(0)
  await video.evaluate((el) => {
    el.currentTime = 17.75
  })
  await expect.poll(() => video.evaluate((el) => el.currentTime)).toBeLessThan(5)
  await page.getByRole('button', { name: 'Pause film' }).click()
  await video.evaluate((el) => (el.currentTime = 10))
  await expect(film).toHaveClass(/road/)
  await video.evaluate((el) => (el.currentTime = 17))
  await expect(film).not.toHaveClass(/road/)

  await page.setViewportSize({ width: 390, height: 844 })
  await expect(video).toHaveAttribute('poster', '/media/drive-mobile.jpg')
  await expect(video).not.toHaveAttribute('src', /.+/)
  await expect(video).toHaveJSProperty('paused', true)
  await page.getByRole('button', { name: 'Play film' }).click()
  await expect(video).toHaveAttribute('src', '/media/drive-mobile.mp4')
  await expect(video).toHaveJSProperty('duration', 18)
  await expect(video).toHaveJSProperty('videoWidth', 920)
  await expect(video).toHaveJSProperty('paused', false)
  await page.setViewportSize({ width: 1024, height: 768 })
  await expect(video).toHaveJSProperty('videoWidth', 1920)
  await expect(video).toHaveJSProperty('paused', false)
})

test('reduced motion uses only local stills on the public page', async ({ page }) => {
  const videos = []
  page.on('request', (request) => {
    if (request.resourceType() === 'media') videos.push(request.url())
  })
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.setViewportSize({ width: 820, height: 1180 })
  await page.goto('/')
  await expect(page.locator('video')).toHaveAttribute('poster', '/media/drive-mobile.jpg')
  const photos = page.locator('.site main img:not(.drawing img)')
  await expect(photos).toHaveCount(6)
  for (const photo of await photos.all()) {
    await photo.scrollIntoViewIfNeeded()
    await expect(photo).toHaveAttribute('src', /^\/media\/\w+\.webp$/)
    await photo.evaluate((el) => el.decode())
  }
  const illustration = page.locator('#process .drawing img')
  await expect(illustration).toHaveAttribute('src', '/media/studies/silhouette.webp')
  await illustration.scrollIntoViewIfNeeded()
  await illustration.evaluate((el) => el.decode())
  await expect(illustration).toHaveCSS('animation-name', 'none')
  expect(videos).toEqual([])
})
