import { onMounted, onBeforeUnmount, watch } from 'vue'
import { gsap } from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'

gsap.registerPlugin(ScrollTrigger)

export function useScenes(site, reduced) {
  let context
  function setup() {
    context?.revert()
    const root = site.value
    if (!root) return
    root.classList.toggle('cinematic', !reduced.value)
    if (reduced.value) return
    context = gsap.context(() => {
      gsap.to('.film', {
        opacity: 0.08,
        yPercent: 14,
        ease: 'none',
        scrollTrigger: { trigger: '.opening', start: 'top top', end: 'bottom 10%', scrub: true },
      })
      const unveil = gsap.timeline({
        scrollTrigger: { trigger: '.studio', start: 'top 93%', end: 'bottom 25%', scrub: 0.35 },
      })
      unveil
        .from('.studio-art img', { opacity: 0.45, scale: 1.045, duration: 1 }, 0)
        .from('.studio .scene-copy', { opacity: 0, y: 40, duration: 0.47 }, 0.08)
      // The CSS sticky stage stays in normal document flow, including on resize.
      const shots = gsap.utils.toArray('.shot', root)
      const story = gsap.timeline({
        defaults: { ease: 'none' },
        scrollTrigger: {
          trigger: '.reel',
          start: 'top top',
          end: 'bottom bottom',
          scrub: 0.3,
        },
      })
      shots.forEach((shot, i) => {
        const at = i * 1.25
        const words = shot.querySelector('.scene-copy')
        if (i) {
          story.from(shot, { opacity: 0, duration: 0.52 }, at - 0.52)
          story.from(words, { opacity: 0, y: 32, duration: 0.35 }, at - 0.31)
        }
        story.fromTo(shot.querySelector('img'), { scale: 1 }, { scale: 1.052, duration: 1.4 }, Math.max(0, at - 0.42))
        if (i < shots.length - 1) story.to(words, { opacity: 0, y: -18, duration: 0.25 }, at + 0.62)
      })
      gsap.fromTo(
        '.finish img',
        { scale: 1.105, yPercent: -4 },
        {
          scale: 1,
          yPercent: 0,
          ease: 'none',
          scrollTrigger: { trigger: '.finish', start: 'top bottom', end: 'bottom bottom', scrub: 0.35 },
        },
      )
      const cabin = root.querySelector('.account-art img')
      if (cabin) {
        gsap.from(cabin, {
          scale: 1.045,
          opacity: 0.52,
          ease: 'none',
          scrollTrigger: { trigger: '#account', start: 'top bottom', end: 'top 6%', scrub: 0.25 },
        })
      }
      const car = root.querySelector('.journey .drawing-silhouette')
      const mm = gsap.matchMedia()
      mm.add(
        { desktop: '(min-width: 791px)', mobile: '(max-width: 790px)' },
        ({ conditions }) => {
          if (car) {
            const arrival = gsap.timeline({
              scrollTrigger: conditions.desktop
                ? {
                    trigger: '.journey-intro',
                    start: 'top 76%',
                    endTrigger: '.journey',
                    end: 'center center',
                    scrub: 0.45,
                  }
                : { trigger: '.journey-intro', start: 'top 86%', end: 'center 36%', scrub: 0.4 },
            })
            arrival
              .from(car, { xPercent: 100, ease: 'none', duration: 1 }, 0)
              .from(car, { opacity: 0.12, ease: 'power1.out', duration: 0.35 }, 0)
          }
          gsap.from('.journey li', {
            opacity: 0.36,
            y: 15,
            stagger: 0.15,
            ease: 'none',
            duration: 0.2,
            scrollTrigger: conditions.desktop
              ? { trigger: '.journey ol', start: 'top 88%', endTrigger: '.journey', end: 'center center', scrub: 0.25 }
              : { trigger: '.journey ol', start: 'top 92%', end: 'bottom 88%', scrub: 0.25 },
          })
        },
        root,
      )
      return () => mm.revert()
    }, root)
  }
  onMounted(setup)
  watch(reduced, setup)
  onBeforeUnmount(() => context?.revert())
}
