<template>
  <div class="site" ref="site">
    <a href="#overview" class="skip-link">{{ $t('跳转到主要内容') }}</a>
    <header
      class="mast"
      :class="{ 'nav-away': hidden && !menu }"
      @focusin="reveal"
      @keydown.esc="menu = false"
    >
      <a href="#overview" @click.prevent="jump('overview')" aria-label="REVLINE"><Wordmark /></a>
      <nav :class="{ expanded: menu }" id="sections" :aria-label="$t('主导航')">
        <a
          v-for="(label, id) in sections"
          :key="id"
          :href="'#' + id"
          :aria-current="active === id ? 'location' : null"
          @click.prevent="jump(id)"
          >{{ $t(label) }}</a
        >
      </nav>
      <div class="mast-actions">
        <LocaleSwitch />
        <RouterLink :to="auth.token ? '/dashboard' : '/login'" class="sign-link" @click="menu = false">
          {{ $t(auth.token ? '工作台' : '登录') }}
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="7.5" r="4" />
            <path d="M4 21a8 7 0 0 1 16 0" />
          </svg>
        </RouterLink>
        <button
          class="mobile-menu"
          type="button"
          aria-controls="sections"
          :aria-expanded="menu"
          :aria-label="$t(menu ? '关闭导航' : '打开导航')"
          @click="menu = !menu"
        >
          <i /><i />
        </button>
      </div>
    </header>
    <main @click="menu = false">
      <section id="overview" class="opening" ref="hero">
        <div class="film" :class="{ road }">
          <video
            ref="video"
            :poster="poster"
            muted
            playsinline
            loop
            preload="none"
            aria-hidden="true"
            @timeupdate="onTime"
            @error="failed = true"
          ></video>
        </div>
        <div class="opening-copy">
          <h1>{{ $t('重返') }}<br />{{ $t('公路。') }}</h1>
          <p>{{ $t('用心养护，尽享每一程。') }}</p>
          <a href="#services" class="explore" @click.prevent="jump('services')"
            >{{ $t('探索服务') }}<svg viewBox="0 0 24 24"><path d="M3 12h17m-7-7 7 7-7 7" /></svg
          ></a>
        </div>
        <a href="#services" class="scroll-cue" :aria-label="$t('向下浏览')" @click.prevent="jump('services')">
          <svg viewBox="0 0 28 18"><path d="m4 4 10 9L24 4" /></svg>
        </a>
        <div v-if="!failed" class="transport">
          <button type="button" :aria-label="$t(paused ? '播放视频' : '暂停视频')" @click="paused = !paused">
            <svg viewBox="0 0 20 20">
              <path v-if="paused" d="m6 4 10 6-10 6z" />
              <path v-else d="M6 5h2v10H6zm6 0h2v10h-2z" />
            </svg>
          </button>
        </div>
      </section>
      <section id="services" class="studio">
        <div class="studio-art">
          <img loading="lazy" src="/media/silver.webp" alt="" />
        </div>
        <div class="scene-copy">
          <p class="caption">{{ $t('维修与养护') }}</p>
          <h2>{{ $t('精于') }}<br />{{ $t('每一处细节。') }}</h2>
        </div>
      </section>
      <section class="reel" :aria-label="$t('服务项目')">
        <div class="reel-stage">
          <article v-for="(scene, i) in scenes" :key="scene[0]" class="shot" :class="scene[0]">
            <img loading="lazy" :src="'/media/' + scene[0] + '.webp'" alt="" />
            <div class="scene-copy">
              <p class="caption">0{{ i + 1 }} / 04</p>
              <h2>{{ $t(scene[1]) }}</h2>
              <p class="scene-description">{{ $t(scene[2]) }}</p>
            </div>
          </article>
        </div>
      </section>
      <section id="process" class="journey">
        <div class="journey-intro">
          <div>
            <p class="caption">{{ $t('服务流程') }}</p>
            <h2>{{ $t('从预约到交车。') }}</h2>
          </div>
          <WorkshopDrawing plate="silhouette" />
        </div>
        <ol>
          <li v-for="(step, i) in steps" :key="step[0]">
            <span>0{{ i + 1 }}</span>
            <h3>{{ $t(step[0]) }}</h3>
            <p>{{ $t(step[1]) }}</p>
          </li>
        </ol>
      </section>
      <section class="finish">
        <img loading="lazy" src="/media/finish.webp" alt="" />
        <div class="scene-copy">
          <h2>{{ $t('准备好出发了吗？') }}</h2>
          <RouterLink class="explore" :to="booking"
            >{{ $t(canBook ? '预约服务' : '进入工作台') }}<svg viewBox="0 0 24 24"><path d="M3 12h17m-7-7 7 7-7 7" /></svg
          ></RouterLink>
        </div>
      </section>
    </main>
    <footer>
      <a href="#overview" @click.prevent="jump('overview')"><Wordmark /></a><span>© {{ year }} REVLINE · 驰修</span
      ><a href="#overview" @click.prevent="jump('overview')">{{ $t('回到顶部') }} ↑</a>
    </footer>
    <AppModal
      v-if="route.meta.panel"
      class="auth-overlay"
      eyebrow="REVLINE"
      :title="$t(route.meta.title)"
      @close="router.replace('/')"
    >
      <RouterView />
    </AppModal>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { auth } from '../store/auth.js'
import WorkshopDrawing from '../components/WorkshopDrawing.vue'
import Wordmark from '../components/Wordmark.vue'
import AppModal from '../components/AppModal.vue'
import LocaleSwitch from '../components/LocaleSwitch.vue'
import { useHeaderScroll } from '../components/useHeaderScroll.js'
import { useFilm } from '../site/film.js'
import { useScenes } from '../site/scenes.js'
import '../site/site.css'

const sections = { overview: '概览', services: '服务项目', process: '服务流程' }
const scenes = [
  ['diagnostics', '故障检测', '描述车辆症状，先做一次 AI 预检。到店后由技师检查，确认故障原因。'],
  ['repair', '专业维修', '逐项查看报价，确认后再开始维修。工单记录每个项目和所用配件。'],
  ['quality', '质量检查', '跟进维修记录和质检结果，了解车辆交付前的每一步。'],
  ['delivery', '整备交付', '核对结算明细，完成付款。下次保养时，维保履历随时可查。'],
]
const steps = [
  ['预约', '选择车辆和到店时间。'],
  ['检测', '查看检测结果和报价。'],
  ['维修', '确认报价，跟进维修。'],
  ['质检', '查看最终质检结果。'],
  ['交付', '核对费用，结算提车。'],
]
const site = ref(null)
const hero = ref(null)
const video = ref(null)
const route = useRoute()
const router = useRouter()
const year = new Date().getFullYear()
const { hidden, reveal } = useHeaderScroll()
const menu = ref(false)
const active = ref('overview')
const canBook = computed(() => !auth.token || auth.can('appointment:read'))
const booking = computed(() =>
  auth.token
    ? canBook.value
      ? '/appointments'
      : '/dashboard'
    : { path: '/login', query: { redirect: '/appointments' } },
)
const { poster, paused, onTime, failed, reduced, road } = useFilm(hero, video, route)
useScenes(site, reduced)

function jump(id) {
  menu.value = false
  document.getElementById(id)?.scrollIntoView({ behavior: reduced.value ? 'instant' : 'smooth' })
}
function updateNav() {
  active.value =
    Object.keys(sections)
      .filter((id) => document.getElementById(id).getBoundingClientRect().top <= innerHeight * 0.32)
      .at(-1) || 'overview'
}
onMounted(() => {
  updateNav()
  window.addEventListener('scroll', updateNav, { passive: true })
})
onBeforeUnmount(() => window.removeEventListener('scroll', updateNav))
</script>
