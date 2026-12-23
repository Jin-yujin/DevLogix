<script setup>
defineProps({ name: { type: String, required: true } })
const paths = {
  why: 'M9 18v-1c0-3-4-4-4-9a7 7 0 0 1 14 0c0 5-4 6-4 9v1zM10 21h4M12 17v-6m-2-2 2 2 2-2',
  mail: 'M3 5h18v14H3z M3 6l9 7 9-7',
  lock: 'M5 10h14v11H5z M8 10V7a4 4 0 0 1 8 0v3 M12 14v3',
  user: 'M16 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M4 21v-2a8 6 0 0 1 16 0v2',
  eye: 'M2 12Q12-3 22 12 12 27 2 12Z M15 12a3 3 0 1 1-6 0 3 3 0 1 1 6 0',
  hidden: 'M3 3l18 18 M9 5Q17 3 22 12l-3 4 M6 6l-4 6q6 10 15 6 M10 10a3 3 0 0 0 4 4',
  arrow: 'M4 12h16m-6-6 6 6-6 6',
  grid: 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  code: 'M7 6l-6 6 6 6m10-12 6 6-6 6M14 3l-4 18',
  bug: 'M7 9h10v7a5 5 0 0 1-10 0zM9 9V7a3 3 0 0 1 6 0v2M8 3l2 2m6-2-2 2M3 7l4 4m14-4-4 4M3 14h4m10 0h4M3 21l4-4m14 4-4-4M12 13v7',
  star: 'M12 2l3 6.6 7 1-5 5 .95 7L12 18l-6 3.6 1-7-5-5 7-1z',
  logout: 'M10 4H4v16h6m-1-8h12m-5-5 5 5-5 5',
  menu: 'M3 5h18M3 12h18M3 19h18',
  close: 'M5 5l14 14M19 5 5 19',
  trash: 'M3 6h18M9 6V3h6v3M6 6l1 15h10l1-15M10 10v7m4-7v7',
  growth: 'M3 3v18h18M6 15l4-4 4 2 6-7m-4 0h4v4',
  warning: 'M12 3 2 21h20L12 3zm0 6v5m0 3h.01',
  'chevron-left': 'm15 5-7 7 7 7',
  'chevron-right': 'm9 5 7 7-7 7',
  'chevron-up': 'm5 15 7-7 7 7',
}
</script>

<template>
  <svg
    width="20"
    height="20"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path :d="paths[name]" />
  </svg>
</template>
