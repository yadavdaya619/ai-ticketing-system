<template>
  <span :class="['inline-flex items-center px-2 py-0.5 rounded text-xs font-medium', priorityClass]">
    {{ label }}
  </span>
</template>

<script lang="ts">
import { defineComponent, computed } from 'vue';
import { TicketPriority } from '../api/types';

const PRIORITY_CONFIG: Record<TicketPriority, { label: string; cls: string }> = {
  LOW:      { label: 'Low',      cls: 'bg-gray-100 text-gray-600' },
  MEDIUM:   { label: 'Medium',   cls: 'bg-blue-100 text-blue-700' },
  HIGH:     { label: 'High',     cls: 'bg-orange-100 text-orange-700' },
  CRITICAL: { label: 'Critical', cls: 'bg-red-100 text-red-700' }
};

export default defineComponent({
  name: 'PriorityBadge',
  props: {
    priority: { type: String as () => TicketPriority, required: true }
  },
  setup(props) {
    const cfg = computed(() => PRIORITY_CONFIG[props.priority] ?? { label: props.priority, cls: 'bg-gray-100 text-gray-600' });
    const label = computed(() => cfg.value.label);
    const priorityClass = computed(() => cfg.value.cls);
    return { label, priorityClass };
  }
});
</script>
