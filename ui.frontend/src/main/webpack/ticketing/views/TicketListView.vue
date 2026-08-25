<template>
  <div class="max-w-5xl mx-auto px-4 py-8">
    <div class="flex items-center justify-between mb-6">
      <h1 class="text-2xl font-bold text-gray-900">Support Tickets</h1>
      <router-link to="/tickets/new"
        class="inline-flex items-center px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700">
        + New Ticket
      </router-link>
    </div>

    <!-- Filters -->
    <div class="flex flex-col sm:flex-row gap-3 mb-6">
      <input
        v-model="keyword"
        @input="onSearch"
        type="text"
        placeholder="Search by title…"
        class="flex-1 border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        maxlength="200"
      />
      <select v-model="statusFilter" @change="onFilterChange"
        class="border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500">
        <option value="">All statuses</option>
        <option value="OPEN">Open</option>
        <option value="IN_PROGRESS">In Progress</option>
        <option value="RESOLVED">Resolved</option>
        <option value="CLOSED">Closed</option>
        <option value="CANCELLED">Cancelled</option>
      </select>
    </div>

    <LoadingSpinner v-if="loading" />
    <ErrorBanner v-else-if="error" :title="error.message" :onRetry="load" @retry="load" />
    <EmptyState v-else-if="!result || result.items.length === 0"
      title="No tickets found"
      subtitle="Try adjusting your filters or create the first ticket." />

    <template v-else>
      <ul class="space-y-3">
        <li v-for="ticket in result.items" :key="ticket.id"
          class="bg-white border border-gray-200 rounded-lg p-4 hover:shadow-sm transition-shadow">
          <router-link :to="`/tickets/${ticket.id}`" class="block">
            <div class="flex items-start justify-between gap-2">
              <span class="font-medium text-gray-900 truncate">{{ ticket.title }}</span>
              <div class="flex gap-2 shrink-0">
                <PriorityBadge :priority="ticket.priority" />
                <StatusBadge   :status="ticket.status" />
              </div>
            </div>
            <p class="mt-1 text-sm text-gray-500 line-clamp-2">{{ ticket.description }}</p>
            <div class="mt-2 flex items-center gap-4 text-xs text-gray-400">
              <span>By {{ ticket.createdBy }}</span>
              <span v-if="ticket.assignee">Assigned: {{ ticket.assignee }}</span>
              <span>{{ formatDate(ticket.updatedAt) }}</span>
            </div>
          </router-link>
        </li>
      </ul>

            <!-- Pagination -->
             <div v-if="result.hasMore || result.page > 1" class="flex items-center justify-center gap-2 mt-8">
               <button :disabled="result.page <= 1" @click="goPage(result.page - 1)"
                 class="px-3 py-1 text-sm border rounded disabled:opacity-40">← Prev</button>
               <span class="text-sm text-gray-600">Page {{ result.page }}</span>
               <button :disabled="!result.hasMore" @click="goPage(result.page + 1)"
                 class="px-3 py-1 text-sm border rounded disabled:opacity-40">Next →</button>
             </div>
    </template>
  </div>
</template>

<script lang="ts">
import { defineComponent, ref, onMounted } from 'vue';
import { listTickets } from '../api/tickets';
import { PagedResult, Ticket, TicketStatus, ApiError } from '../api/types';
import LoadingSpinner  from '../components/LoadingSpinner.vue';
import EmptyState      from '../components/EmptyState.vue';
import ErrorBanner     from '../components/ErrorBanner.vue';
import StatusBadge     from '../components/StatusBadge.vue';
import PriorityBadge   from '../components/PriorityBadge.vue';

export default defineComponent({
  name: 'TicketListView',
  components: { LoadingSpinner, EmptyState, ErrorBanner, StatusBadge, PriorityBadge },
  setup() {
    const loading      = ref(false);
    const error        = ref<ApiError | null>(null);
    const result       = ref<PagedResult<Ticket> | null>(null);
    const keyword      = ref('');
    const statusFilter = ref('');
    const currentPage  = ref(1);
    let   searchTimer: ReturnType<typeof setTimeout> | null = null;

    async function load(page = 1): Promise<void> {
      loading.value = true;
      error.value   = null;
      currentPage.value = page;
      try {
        result.value = await listTickets({
          page,
          pageSize: 20,
          keyword:  keyword.value || undefined,
          status:   (statusFilter.value as TicketStatus) || undefined
        });
      } catch (err) {
        error.value = err as ApiError;
      } finally {
        loading.value = false;
      }
    }

    function onSearch(): void {
      if (searchTimer) { clearTimeout(searchTimer); }
      searchTimer = setTimeout(() => load(1), 300);
    }

    function onFilterChange(): void { load(1); }
    function goPage(page: number): void { load(page); }

    function formatDate(iso: string): string {
      try { return new Date(iso).toLocaleDateString(); } catch { return iso; }
    }

    onMounted(() => load(1));
    return { loading, error, result, keyword, statusFilter, load, onSearch, onFilterChange, goPage, formatDate };
  }
});
</script>
