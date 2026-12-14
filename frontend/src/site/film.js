import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue'

export function useFilm(hero, video, route) {
  const portrait = matchMedia('(max-aspect-ratio: 1/1)')
  const motion = matchMedia('(prefers-reduced-motion: reduce)')
  const limited = navigator.connection?.saveData || navigator.deviceMemory <= 2
  const reduced = ref(motion.matches || limited)
  const small = ref(portrait.matches)
  const paused = ref(reduced.value)
  const progress = ref(0)
  const visible = ref(!document.hidden)
  const failed = ref(false)
  const onScreen = ref(true)
  const base = computed(() => '/media/drive-' + (small.value ? 'mobile' : 'wide'))
  const poster = computed(() => base.value + '.jpg')
  const road = ref(false)
  function onTime({ target }) {
    progress.value = target.currentTime / target.duration || 0
    // Both 25 fps edits open to the wider tracking shots at frames 216–409.
    road.value = target.currentTime >= 8.64 && target.currentTime < 16.4
  }
  function orient() {
    small.value = portrait.matches
  }
  function motionChange() {
    paused.value = reduced.value = motion.matches || limited
  }
  function visibility() {
    visible.value = !document.hidden
  }
  const observer = new IntersectionObserver(
    ([entry]) => {
      onScreen.value = entry.intersectionRatio > 0.05
    },
    { threshold: 0.05 },
  )
  onMounted(() => {
    observer.observe(hero.value)
    portrait.addEventListener('change', orient)
    motion.addEventListener('change', motionChange)
    document.addEventListener('visibilitychange', visibility)
  })
  // Never re-enable playback after a manual pause, including after auth or a tab switch.
  watch(
    [video, base, paused, onScreen, visible, () => route.meta.panel],
    () => {
      const el = video.value
      if (!el) return
      const src = base.value + '.mp4'
      const current = el.getAttribute('src')
      if (current && current !== src) {
        // The other cut has different framing. Display the new poster even while paused.
        el.removeAttribute('src')
        el.load()
        progress.value = 0
        road.value = false
        failed.value = false
      }
      if (paused.value || route.meta.panel || !visible.value || !onScreen.value) {
        el.pause()
        return
      }
      if (current !== src) {
        el.src = src
        el.muted = true
      }
      el.play().catch((e) => {
        if (e.name !== 'AbortError') paused.value = true
      })
    },
    { flush: 'post' },
  )
  onBeforeUnmount(() => {
    observer.disconnect()
    portrait.removeEventListener('change', orient)
    motion.removeEventListener('change', motionChange)
    document.removeEventListener('visibilitychange', visibility)
  })
  return { poster, paused, progress, onTime, failed, reduced, road }
}
