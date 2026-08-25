<template>
  <div :class="['rounded-md p-4 mb-4', variantClass]" role="alert">
    <p class="font-medium">{{ title }}</p>
    <p v-if="message" class="mt-1 text-sm">{{ message }}</p>
    <button v-if="onRetry" @click="$emit('retry')"
      class="mt-2 text-sm underline">Try again</button>
  </div>
</template>

<script lang="ts">
import { defineComponent, computed } from 'vue';
export default defineComponent({
  name: 'ErrorBanner',
  emits: ['retry'],
  props: {
    title:   { type: String, required: true },
    message: { type: String, default: '' },
    variant: { type: String, default: 'error' },
    onRetry: { type: Function, default: null }
  },
  setup(props) {
    const variantClass = computed(() => {
      if (props.variant === 'warning') { return 'bg-yellow-50 text-yellow-800 border border-yellow-200'; }
      if (props.variant === 'info')    { return 'bg-blue-50 text-blue-800 border border-blue-200'; }
      return 'bg-red-50 text-red-800 border border-red-200';
    });
    return { variantClass };
  }
});
</script>
