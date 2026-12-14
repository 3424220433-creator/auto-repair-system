import { onBeforeUnmount, onMounted, ref } from 'vue'

// Accumulate movement from the last turning point so trackpad jitter and
// iOS overscroll don't continually toggle the header.
export function useHeaderScroll() {
  const scrolled = ref(false)
  const hidden = ref(false)
  let anchor = 0
  function position() {
    return Math.max(0, Math.min(window.scrollY, document.documentElement.scrollHeight - window.innerHeight))
  }
  function reveal() {
    anchor = position()
    scrolled.value = anchor > 32
    hidden.value = false
  }
  function update() {
    const y = position()
    scrolled.value = y > 32
    if (y <= 32) return reveal()
    if (hidden.value) {
      anchor = Math.max(anchor, y)
      if (anchor - y >= 10) reveal()
    } else {
      anchor = Math.min(anchor, y)
      if (y > 80 && y - anchor >= 24) {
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
  return { scrolled, hidden, reveal }
}
