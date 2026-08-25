<template>
  <ul v-if="errors && Object.keys(errors).length" class="mt-1 list-none space-y-1">
    <li v-for="(msg, field) in errors" :key="field" class="text-sm text-red-600">
      {{ msg }}
    </li>
  </ul>
</template>

<script lang="ts">
import { defineComponent } from 'vue';
export default defineComponent({
  name: 'ValidationErrors',
  props: {
    errors: { type: Object as () => Record<string, string> | undefined, default: undefined }
  }
});
</script>
