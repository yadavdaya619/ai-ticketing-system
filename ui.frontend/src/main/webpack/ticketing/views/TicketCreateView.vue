<template>
  <div class="max-w-2xl mx-auto px-4 py-8">
    <div class="mb-6 flex items-center gap-3">
      <router-link to="/tickets" class="text-blue-600 hover:underline text-sm">← Back</router-link>
      <h1 class="text-2xl font-bold text-gray-900">New Ticket</h1>
    </div>

    <ErrorBanner v-if="submitError" :title="submitError.message"
      :message="submitError.code !== 'VALIDATION_FAILED' ? submitError.code : ''" />

    <form @submit.prevent="onSubmit" novalidate class="space-y-5 bg-white border border-gray-200 rounded-lg p-6">
      <!-- Title -->
      <div>
        <label class="block text-sm font-medium text-gray-700 mb-1">Title <span class="text-red-500">*</span></label>
        <input v-model="form.title" type="text" maxlength="150"
          class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
          :class="{ 'border-red-400': fieldError('title') }" />
        <p v-if="fieldError('title')" class="mt-1 text-xs text-red-600">{{ fieldError('title') }}</p>
      </div>

      <!-- Description -->
      <div>
        <label class="block text-sm font-medium text-gray-700 mb-1">Description <span class="text-red-500">*</span></label>
        <textarea v-model="form.description" rows="5" maxlength="4000"
          class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
          :class="{ 'border-red-400': fieldError('description') }"/>
        <p v-if="fieldError('description')" class="mt-1 text-xs text-red-600">{{ fieldError('description') }}</p>
      </div>

      <!-- Priority -->
      <div>
        <label class="block text-sm font-medium text-gray-700 mb-1">Priority <span class="text-red-500">*</span></label>
        <select v-model="form.priority"
          class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
          :class="{ 'border-red-400': fieldError('priority') }">
          <option value="">Select…</option>
          <option value="LOW">Low</option>
          <option value="MEDIUM">Medium</option>
          <option value="HIGH">High</option>
          <option value="CRITICAL">Critical</option>
        </select>
        <p v-if="fieldError('priority')" class="mt-1 text-xs text-red-600">{{ fieldError('priority') }}</p>
      </div>

      <!-- Assignee -->
      <div>
        <label class="block text-sm font-medium text-gray-700 mb-1">Assignee (optional)</label>
        <select v-model="form.assignee"
          class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
          <option value="">Unassigned</option>
          <option v-for="u in users" :key="u.id" :value="u.id">{{ u.displayName }}</option>
        </select>
      </div>

      <div class="flex gap-3 pt-2">
        <button type="submit" :disabled="submitting"
          class="px-5 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 disabled:opacity-50">
          {{ submitting ? 'Creating…' : 'Create Ticket' }}
        </button>
        <router-link to="/tickets"
          class="px-5 py-2 border border-gray-300 text-gray-700 rounded-md text-sm hover:bg-gray-50">
          Cancel
        </router-link>
      </div>
    </form>
  </div>
</template>

<script lang="ts">
import { defineComponent, reactive, ref, onMounted } from 'vue';
import { useRouter } from 'vue-router';
import { createTicket } from '../api/tickets';
import { ApiError } from '../api/types';
import { useUsers } from '../composables/useUsers';
import ErrorBanner from '../components/ErrorBanner.vue';

export default defineComponent({
  name: 'TicketCreateView',
  components: { ErrorBanner },
  setup() {
    const router      = useRouter();
    const { users, fetchUsers } = useUsers();
    const submitting  = ref(false);
    const submitError = ref<ApiError | null>(null);

    const form = reactive({ title: '', description: '', priority: '', assignee: '' });

    function fieldError(field: string): string | undefined {
      return submitError.value?.fieldErrors?.[field];
    }

    async function onSubmit(): Promise<void> {
      submitting.value  = true;
      submitError.value = null;
      try {
        const ticket = await createTicket({
          title:       form.title,
          description: form.description,
          priority:    form.priority as 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL',
          assignee:    form.assignee || undefined
        });
        router.push(`/tickets/${ticket.id}`);
      } catch (err) {
        submitError.value = err as ApiError;
      } finally {
        submitting.value = false;
      }
    }

    onMounted(() => fetchUsers());
    return { form, users, submitting, submitError, fieldError, onSubmit };
  }
});
</script>
