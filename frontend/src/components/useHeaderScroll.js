import { onBeforeUnmount, onMounted, ref } from 'vue'

// Accumulate movement from the last turning point so trackpad jitter and
// iOS overscroll don't continually toggle the header.
export function useHeaderScroll() {
  const hidden = ref(false)
  let anchor = 0
  function position() {
    return Math.max(0, Math.min(window.scrollY, document.documentElement.scrollHeight - window.innerHeight))
  }
  function reveal() {
    anchor = position()
    hidden.value = false
  }
  function update() {
    const y = position()
    if (y <= 12) return reveal()
    if (hidden.value) {
      anchor = Math.max(anchor, y)
      if (anchor - y >= 10) reveal()
    } else {
      anchor = Math.min(anchor, y)
      if (y >= 48 && y - anchor >= 22) {
        hidden.value = true
        anchor = y
      }
    }
  }
  onMounted(() => {
    reveal()
    window.addEventListener('scroll', update, { passive: true })
  })
  onBeforeUnmount(() => window.removeEventListener('scroll', update))
  return { hidden, reveal }
}
