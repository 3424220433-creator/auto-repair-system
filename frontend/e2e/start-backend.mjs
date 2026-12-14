import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { spawn } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const repoRoot = path.resolve(__dirname, '../..')
const backendDir = path.join(repoRoot, 'backend')
const jarPath = path.join(backendDir, 'target/auto-repair-backend-1.0.0.jar')
const bundledJava = path.resolve(repoRoot, '../../env/jdk-17/Contents/Home/bin/java')
const javaExe = process.platform === 'win32' ? 'bin/java.exe' : 'bin/java'
const javaBin = process.env.JAVA_HOME
  ? path.join(process.env.JAVA_HOME, javaExe)
  : (fs.existsSync(bundledJava) ? bundledJava : 'java')

if (!fs.existsSync(jarPath)) {
  console.error(`Backend jar not found at ${jarPath}. Run "mvn -DskipTests package" in backend/ first.`)
  process.exit(1)
}

const dbPath = path.join(os.tmpdir(), 'autorepair-e2e.db')
for (const suffix of ['', '-wal', '-shm']) {
  const target = `${dbPath}${suffix}`
  if (fs.existsSync(target)) {
    fs.rmSync(target, { force: true })
  }
}

const child = spawn(javaBin, ['-jar', jarPath], {
  cwd: backendDir,
  stdio: 'inherit',
  env: {
    ...process.env,
    SERVER_PORT: '18080',
    AUTO_REPAIR_DB_PATH: dbPath,
    JWT_SECRET: 'e2e-test-jwt-secret-key-at-least-32-bytes',
    REDIS_ENABLED: 'false',
    CORS_ALLOWED_ORIGINS: 'http://127.0.0.1:15173,http://localhost:15173',
  },
})

const stop = () => {
  if (!child.killed) {
    child.kill('SIGTERM')
  }
}

process.on('SIGINT', stop)
process.on('SIGTERM', stop)
child.on('exit', (code) => process.exit(code ?? 0))
