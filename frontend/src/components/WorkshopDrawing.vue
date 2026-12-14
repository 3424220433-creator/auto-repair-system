<template>
  <div
    ref="drawing"
    class="drawing"
    :class="['drawing-' + plate, { studying: visible }]"
    :style="{ '--study': 'url(' + source + ')' }"
    aria-hidden="true"
  >
    <img
      @animationend="visible = false"
      :src="source"
      alt=""
      loading="lazy"
      decoding="async"
      width="1774"
      height="887"
    />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

const props = defineProps({ plate: { type: String, required: true } })
const source = computed(() => '/media/studies/' + props.plate + '.webp')
const drawing = ref(null)
const visible = ref(false)
let observer
onMounted(() => {
  // One brief movement per visit. Keep the artwork still while reading.
  let played = false
  observer = new IntersectionObserver(
    ([entry]) => {
      if (!entry.isIntersecting) {
        visible.value = false
        played = false
      } else if (!played && entry.intersectionRatio >= 0.36) {
        played = true
        visible.value = true
      }
    },
    { threshold: [0, 0.36] },
  )
  observer.observe(drawing.value)
})
onBeforeUnmount(() => observer?.disconnect())
</script>

<style>
.drawing {
  position: relative;
  min-width: 0;
  pointer-events: none;
  mix-blend-mode: screen;
  opacity: var(--ink-density, 0.72);
}
.drawing img {
  display: block;
  width: 100%;
  height: auto;
}
.drawing-silhouette,
.drawing-plan,
.drawing-cockpit {
  --ink-density: 0.96;
}
.drawing-chassis,
.drawing-bearing,
.drawing-gears {
  --ink-density: 0.63;
}

@media (prefers-reduced-motion: no-preference) {
  @supports (animation-timeline: view()) {
    .drawing {
      mask-image: linear-gradient(108deg, #000 39%, #0004 58%);
      mask-size: 270% 100%;
      animation: trace-drawing linear both;
      animation-timeline: view();
      animation-range: entry 0% entry 92%;
    }
    @keyframes trace-drawing {
      from {
        mask-position: 100% 0;
        translate: 0 18px;
      }
      to {
        mask-position: 0 0;
        translate: 0 0;
      }
    }
  }
  /* Vary the brightness of the pencil strokes only, leaving the page behind them clear. */
  .drawing.studying img {
    mask-image: linear-gradient(106deg, #000 30%, #000a 43%, #000 55%);
    mask-size: 340% 100%;
    animation: silver-light 4.6s ease-in-out;
  }
  @keyframes silver-light {
    from {
      mask-position: 100% 0;
    }
    to {
      mask-position: 0 0;
    }
  }

  /* The cut lines run through the empty space between components in each study.
     Each cut-out shares the single, already visible image. */
  .drawing-bearing {
    --away: -1.6% 0;
    --left: inset(0 61% 0 0);
    --center: inset(0 28.5% 0 39%);
    --right: inset(0 0 0 71.5%);
    --travel: 1.6% 0;
  }
  .drawing-key {
    --away: 0 -3.8%;
    --left: polygon(0 0, 100% 0, 100% 29%, 0 48%);
    --center: polygon(0 48%, 100% 29%, 100% 50%, 0 69%);
    --right: polygon(0 69%, 100% 50%, 100% 100%, 0 100%);
    --travel: 0 3.8%;
  }
  .drawing-damper {
    --away: -1.25% 0.8%;
    --left: polygon(0 0, 21.7% 0, 38% 100%, 0 100%);
    --center: polygon(21.7% 0, 49.7% 0, 66% 100%, 38% 100%);
    --right: polygon(49.7% 0, 100% 0, 100% 100%, 66% 100%);
    --travel: 1.25% -0.8%;
  }
  .drawing-engine {
    --away: -1.7% 0;
    --left: inset(0 74% 0 0);
    --center: inset(0 0 0 26%);
  }
  .drawing-brakes {
    --away: -1.45% 0;
    --left: inset(0 63.4% 0 0);
    --center: inset(0 34.9% 0 36.6%);
    --right: inset(0 0 0 65.1%);
    --travel: 1.45% 0;
  }
  .drawing.studying img {
    clip-path: var(--center, none);
  }
  .studying:is(.drawing-damper, .drawing-engine, .drawing-brakes, .drawing-bearing, .drawing-key)::before,
  .studying:is(.drawing-damper, .drawing-brakes, .drawing-bearing, .drawing-key)::after {
    content: '';
    position: absolute;
    inset: 0;
    background: var(--study) center / 100% 100% no-repeat;
    clip-path: var(--left);
    animation: separate-parts 4.6s ease-in-out;
  }
  .drawing.studying::after {
    clip-path: var(--right);
    animation-name: separate-far;
  }
  @keyframes separate-parts {
    50% {
      translate: var(--away);
    }
  }
  @keyframes separate-far {
    50% {
      translate: var(--travel);
    }
  }
}
</style>
