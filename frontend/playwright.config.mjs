import fs from 'node:fs'
import { defineConfig, chromium } from '@playwright/test'

process.env.NO_PROXY = [process.env.NO_PROXY, '127.0.0.1', 'localhost'].filter(Boolean).join(',')
process.env.no_proxy = process.env.NO_PROXY

function resolveBrowserOptions() {
  if (process.env.PLAYWRIGHT_CHROME_PATH && fs.existsSync(process.env.PLAYWRIGHT_CHROME_PATH)) {
    return { executablePath: process.env.PLAYWRIGHT_CHROME_PATH }
  }
  if (fs.existsSync(chromium.executablePath())) {
    return {}
  }
  const macChrome = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
  if (fs.existsSync(macChrome)) {
    return { channel: 'chrome' }
  }
  return {}
}

export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  expect: {
    timeout: 10_000,
  },
  fullyParallel: false,
  workers: 1,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: 'http://127.0.0.1:15173',
    headless: true,
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
    ...resolveBrowserOptions(),
  },
  webServer: [
    {
      command: 'node ./e2e/start-backend.mjs',
      gracefulShutdown: { signal: 'SIGTERM', timeout: 5000 },
      url: 'http://127.0.0.1:18080/api/auth/captcha',
      reuseExistingServer: false,
      timeout: 60_000,
    },
    {
      command: 'VITE_PORT=15173 VITE_API_TARGET=http://127.0.0.1:18080 VITE_WS_TARGET=ws://127.0.0.1:18080 npm run dev -- --port 15173',
      url: 'http://127.0.0.1:15173/login',
      reuseExistingServer: false,
      timeout: 30_000,
    },
  ],
})
