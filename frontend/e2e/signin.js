import { expect } from '@playwright/test'

function extractCaptchaCode(dataUrl) {
  const prefix = 'data:image/svg+xml;base64,'
  if (!dataUrl || !dataUrl.startsWith(prefix)) {
    throw new Error(`Unexpected captcha image URL: ${dataUrl}`)
  }
  const svg = Buffer.from(dataUrl.slice(prefix.length), 'base64').toString('utf8')
  const chars = [...svg.matchAll(/<text[^>]*>([A-Za-z0-9])<\/text>/g)].map((m) => m[1])
  if (chars.length !== 4) {
    throw new Error(`Expected 4 captcha characters in SVG, found ${chars.length}`)
  }
  return chars.join('')
}

export async function submitSignIn(page, username, password) {
  const captchaImg = page.locator('img.captcha-image')
  await expect(captchaImg).toBeVisible()
  const src = await captchaImg.getAttribute('src')
  const captchaCode = extractCaptchaCode(src)

  const panel = page.getByRole('dialog')
  const zh = (await page.locator('html').getAttribute('lang')) === 'zh-CN'
  await panel.getByLabel(zh ? '用户名' : 'Username', { exact: true }).fill(username)
  await panel.getByLabel(zh ? '密码' : 'Password', { exact: true }).fill(password)
  await panel.getByRole('textbox', { name: zh ? '图形验证码' : 'Verification code' }).fill(captchaCode)
  await panel.getByRole('button', { name: zh ? '登录' : 'Sign In', exact: true }).click()
}
