<template>
  <div class="drawing" :class="'drawing-' + plate" aria-hidden="true">
    <img :src="'/media/studies/' + plate + '.webp'" alt="" loading="lazy" decoding="async" width="1774" height="887" />
  </div>
</template>

<script setup>
defineProps({ plate: { type: String, required: true } })
</script>

<style>
.drawing {
  position: relative;
  isolation: isolate;
  min-width: 0;
  pointer-events: none;
  background: radial-gradient(ellipse closest-side, #c8d6ef0d, transparent), var(--canvas);
}
.drawing img {
  display: block;
  mix-blend-mode: screen;
  width: 100%;
  height: auto;
  opacity: .67;
}
.drawing-silhouette img,
.drawing-cockpit img {
  opacity: .88;
}

/* Only the silver strokes appear over the page. Trace them as the drawing enters. */
@supports (animation-timeline: view()) {
  @media (prefers-reduced-motion: no-preference) {
    .drawing img {
      mask-image: linear-gradient(108deg, #000 40%, #0003 58%);
      mask-size: 260% 100%;
      animation: trace-drawing linear both;
      animation-timeline: view();
      animation-range: entry 0% entry 88%;
    }
    @keyframes trace-drawing {
      from { mask-position: 100% 0; transform: translateY(14px); }
      to { mask-position: 0 0; transform: none; }
    }
  }
}
</style>
