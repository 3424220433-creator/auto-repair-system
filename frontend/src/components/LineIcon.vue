<template>
  <svg
    class="line-icon"
    width="21"
    height="21"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.65"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path :d="icons[name]" />
  </svg>
</template>
<script setup>
defineProps({ name: { type: String, required: true } })
const icons = {
  '/dashboard': 'M3 3h7v10H3z M14 3h7v6h-7z M3 17h7v4H3z M14 13h7v8h-7z',
  '/profile': 'M16 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M4 21c0-8 16-8 16 0',
  '/vehicles': 'M2 17v-5l2-2 2-5h12l2 5 2 2v5H2z M4 10h16 M5 13.5h2m10 0h2 M4 17v2m16-2v2',
  '/appointments': 'M3 5h18v16H3z M7 3v4m10-4v4 M3 10h18 M7 15l3 3 6-5',
  '/work-orders': 'M8 5H4v16h16V5h-4 M8 3h8v4H8z M8 12h8m-8 4h5',
  '/parts': 'M12 2 3 7v10l9 5 9-5V7z M3 7l9 5 9-5 M12 12v10 M7 5l9 5',
  '/inventory': 'M3 3v18h18 M7 16l4-5 4 2 6-8 M16 5h5v5',
  '/requisitions': 'M3 5h18v4H3z M5 9v10h7 M9 12h5 M15 18h7m-3-3 3 3-3 3',
  '/quality': 'M12 2 4 5v7c0 4 4 8 8 10 4-2 8-6 8-10V5z M8 12l3 3 5-6',
  '/settlements': 'M3 5h18v14H3z M3 10h18M7 15h3',
  '/users': 'M13 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M2 20c0-7 14-7 14 0 M16 5a3 3 0 0 1 0 6m2 4q4 1 4 5',
  '/roles': 'M3 14 13 4l5-1 3 3-1 5-4 4-4-1v3H9v3H3z M16 8h.2',
  '/audit-logs': 'M11 20H4V3h14v7 M7 7h8m-8 4h3m9 5a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0m-1 3 3 3',
  settings: 'M9.9 2.5h4.2l.6 2.2a8 8 0 0 1 2.1 1.2l2.2-.6 2.1 3.6-1.6 1.7a8 8 0 0 1 0 2.8l1.6 1.7-2.1 3.6-2.2-.6a8 8 0 0 1-2.1 1.2l-.6 2.2H9.9l-.6-2.2a8 8 0 0 1-2.1-1.2l-2.2.6-2.1-3.6 1.6-1.7a8 8 0 0 1 0-2.8L2.9 8.9 5 5.3l2.2.6a8 8 0 0 1 2.1-1.2z M15.5 12a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0',
  globe: 'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0 M2 12h20 M12 2c-5.5 5-5.5 15 0 20 5.5-5 5.5-15 0-20Z',
  bell: 'M4 17c4-5-1-13 8-13s4 8 8 13z M10 20q2 2 4 0M12 2v2',
  logout: 'M10 3H4v18h6M9 12h12m-5-5 5 5-5 5',
  eye: 'M2 12q4-7 10-7t10 7q-4 7-10 7T2 12 M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0',
  eyeOff: 'M3 3l18 18 M9 5.5q8-2.5 13 6.5l-3 4 M15 18.5q-8 2.5-13-6.5l3-4 M10 10q-2 5 4 4',
  arrow: 'M4 12h16m-6-6 6 6-6 6',
}
</script>
