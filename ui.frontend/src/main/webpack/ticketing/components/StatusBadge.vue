<template>
  <span :class="['inline-flex items-center px-2 py-0.5 rounded text-xs font-medium', statusClass]">
    {{ label }}
  </span>
</template>

<script lang="ts">
import { defineComponent, computed } from 'vue';
import { TicketStatus } from '../api/types';

const STATUS_CONFIG: Record<TicketStatus, { label: string; cls: string }> = {
  OPEN:        { label: 'Open',        cls: 'bg-blue-100 text-blue-800' },
  IN_PROGRESS: { label: 'In Progress', cls: 'bg-yellow-100 text-yellow-800' },
  RESOLVED:    { label: 'Resolved',    cls: 'bg-green-100 text-green-800' },
  CLOSED:      { label: 'Closed',      cls: 'bg-gray-100 text-gray-700' },
  CANCELLED:   { label: 'Cancelled',   cls: 'bg-red-100 text-red-700' }
};

export default defineComponent({
  name: 'StatusBadge',
  props: {
    status: { type: String as () => TicketStatus, required: true }
  },
  setup(props) {
    const cfg = computed(() => STATUS_CONFIG[props.status] ?? { label: props.status, cls: 'bg-gray-100 text-gray-700' });
    const label = computed(() => cfg.value.label);
    const statusClass = computed(() => cfg.value.cls);
    return { label, statusClass };
  }
});
</script>
