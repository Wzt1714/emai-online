<script setup>
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, default: 'mail' },
  size: { type: [Number, String], default: 20 },
})

const iconPaths = {
  mail: [
    'M3 7.5A2.5 2.5 0 0 1 5.5 5h13A2.5 2.5 0 0 1 21 7.5v9a2.5 2.5 0 0 1-2.5 2.5h-13A2.5 2.5 0 0 1 3 16.5v-9Z',
    'm3.5 7 8.5 6 8.5-6',
  ],
  inbox: ['M4 13h4l2 3h4l2-3h4', 'M5 5h14l2 8v5a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-5l2-8Z'],
  compose: ['M4 20h4l10-10-4-4L4 16v4Z', 'm14 6 4 4', 'm13 7 4 4'],
  settings: [
    'M12 8.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7Z',
    'M4 12h2M18 12h2M12 4v2M12 18v2M6.3 6.3l1.4 1.4M16.3 16.3l1.4 1.4M17.7 6.3l-1.4 1.4M7.7 16.3l-1.4 1.4',
  ],
  bell: ['M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9Z', 'M10 21h4'],
  webhook: [
    'M9 7a3 3 0 1 1 4.9 2.3L17 15a3 3 0 1 1-1.7 2.7L12 14l-3.3 3.7A3 3 0 1 1 7 15l3.1-5.7A3 3 0 0 1 9 7Z',
  ],
  logout: ['M15 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4', 'm10 8-4 4 4 4', 'M6 12h10'],
  plus: ['M12 5v14M5 12h14'],
  back: ['M19 12H5', 'm11 18-6-6 6-6'],
  paperclip: ['M20 11.5 12 19a5 5 0 0 1-7-7l8-8a3.5 3.5 0 0 1 5 5l-8 8a2 2 0 0 1-3-3l7-7'],
  trash: ['M4 7h16', 'M9 7V4h6v3', 'M6 7l1 13h10l1-13', 'M10 11v5', 'M14 11v5'],
  refresh: ['M20 12a8 8 0 1 1-2.3-5.7', 'M20 4v5h-5'],
  check: ['m5 12 4 4L19 6'],
  alert: ['M12 3 2 21h20L12 3Z', 'M12 9v5', 'M12 18h.01'],
  info: ['M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Z', 'M12 11v6', 'M12 7h.01'],
  spinner: ['M12 3a9 9 0 1 0 9 9'],
  user: ['M20 21a8 8 0 0 0-16 0', 'M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z'],
  eye: ['M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z', 'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z'],
  send: ['m22 2-7 20-4-9-9-4 20-7Z', 'M22 2 11 13'],
}

const paths = computed(() => iconPaths[props.name] || iconPaths.mail)
</script>

<template>
  <svg
    :class="{ spin: name === 'spinner' }"
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path v-for="(path, index) in paths" :key="index" :d="path" />
  </svg>
</template>
