<script setup>
import AppIcon from './AppIcon.vue'

defineProps({
  icon: { type: String, default: 'info' },
  title: { type: String, default: '' },
  description: { type: String, default: '' },
  tone: { type: String, default: '' },
  actionLabel: { type: String, default: '' },
})

defineEmits(['action'])
</script>

<template>
  <div class="state-panel">
    <div class="state-icon" :class="tone">
      <slot name="icon">
        <AppIcon :name="icon" :size="28" />
      </slot>
    </div>
    <h3 v-if="title" class="state-title">{{ title }}</h3>
    <p v-if="description" class="state-text">{{ description }}</p>
    <slot />
    <button
      v-if="actionLabel"
      class="soft-button secondary small"
      type="button"
      @click="$emit('action')"
    >
      <AppIcon name="refresh" :size="18" />
      {{ actionLabel }}
    </button>
  </div>
</template>
