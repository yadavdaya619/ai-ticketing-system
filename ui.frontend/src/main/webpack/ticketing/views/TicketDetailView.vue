<template>
  <div class="max-w-3xl mx-auto px-4 py-8">
    <div class="mb-6 flex items-center gap-3">
      <router-link to="/tickets" class="text-blue-600 hover:underline text-sm">← Back to list</router-link>
    </div>

    <LoadingSpinner v-if="loading" />
    <ErrorBanner v-else-if="loadError" :title="loadError.message" :onRetry="load" @retry="load" />

    <template v-else-if="ticket">
      <!-- Header -->
      <div class="bg-white border border-gray-200 rounded-lg p-6 mb-6">
        <div class="flex items-start justify-between gap-3 mb-4">
          <h1 class="text-xl font-bold text-gray-900 flex-1">{{ ticket.title }}</h1>
          <div class="flex gap-2 shrink-0">
            <PriorityBadge :priority="ticket.priority" />
            <StatusBadge   :status="ticket.status" />
          </div>
        </div>

        <!-- 409 conflict banner -->
        <ErrorBanner v-if="conflictError" variant="warning"
          title="This ticket was updated by someone else."
          message="Reload the page to see the latest version before saving." />

        <!-- Status transitions -->
        <div v-if="!isTerminal && ticket.allowedTransitions.length" class="mb-4">
          <p class="text-sm font-medium text-gray-600 mb-2">Move to:</p>
          <div class="flex flex-wrap gap-2">
            <button v-for="t in ticket.allowedTransitions" :key="t"
              @click="doTransition(t)"
              :disabled="transitioning"
              class="px-3 py-1 text-xs border border-blue-300 text-blue-700 rounded hover:bg-blue-50 disabled:opacity-50">
              {{ statusLabel(t) }}
            </button>
          </div>
          <ErrorBanner v-if="transitionError" :title="transitionError.message" class="mt-2" />
        </div>

        <!-- Edit form (hidden for Closed/Cancelled) -->
        <template v-if="!isTerminal">
          <ErrorBanner v-if="saveError && saveError.code !== 'TICKET_VERSION_CONFLICT'"
            :title="saveError.message" />

          <form @submit.prevent="onSave" novalidate class="space-y-4 border-t border-gray-100 pt-4">
            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">Title</label>
              <input v-model="editForm.title" type="text" maxlength="150"
                class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                :class="{ 'border-red-400': saveFieldError('title') }" />
              <p v-if="saveFieldError('title')" class="mt-1 text-xs text-red-600">{{ saveFieldError('title') }}</p>
            </div>

            <div>
              <label class="block text-sm font-medium text-gray-700 mb-1">Description</label>
              <textarea v-model="editForm.description" rows="5" maxlength="4000"
                class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
                :class="{ 'border-red-400': saveFieldError('description') }"/>
              <p v-if="saveFieldError('description')" class="mt-1 text-xs text-red-600">{{ saveFieldError('description') }}</p>
            </div>

            <div class="flex gap-4">
              <div class="flex-1">
                <label class="block text-sm font-medium text-gray-700 mb-1">Priority</label>
                <select v-model="editForm.priority"
                  class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm">
                  <option value="LOW">Low</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="HIGH">High</option>
                  <option value="CRITICAL">Critical</option>
                </select>
              </div>
              <div class="flex-1">
                <label class="block text-sm font-medium text-gray-700 mb-1">Assignee</label>
                <select v-model="editForm.assignee"
                  class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm">
                  <option value="">Unassigned</option>
                  <option v-for="u in users" :key="u.id" :value="u.id">{{ u.displayName }}</option>
                </select>
              </div>
            </div>

            <div class="flex gap-3">
              <button type="submit" :disabled="saving"
                class="px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 disabled:opacity-50">
                {{ saving ? 'Saving…' : 'Save Changes' }}
              </button>
            </div>
          </form>
        </template>

        <!-- Read-only info for terminal tickets -->
        <template v-else>
          <div class="space-y-3 text-sm text-gray-700 border-t border-gray-100 pt-4">
            <p><span class="font-medium">Priority:</span> {{ ticket.priority }}</p>
            <p><span class="font-medium">Assigned to:</span> {{ ticket.assignee ?? 'Unassigned' }}</p>
            <p class="text-gray-500">{{ ticket.description }}</p>
          </div>
        </template>

        <div class="mt-4 text-xs text-gray-400 flex gap-4">
          <span>Created by {{ ticket.createdBy }}</span>
          <span>Updated {{ formatDate(ticket.updatedAt) }}</span>
        </div>
      </div>

      <!-- Comments -->
      <div class="bg-white border border-gray-200 rounded-lg p-6">
        <h2 class="text-lg font-semibold text-gray-900 mb-4">Comments</h2>

        <LoadingSpinner v-if="commentsLoading" label="Loading comments…" />
        <ErrorBanner v-else-if="commentsError" :title="commentsError.message" />
        <EmptyState v-else-if="!comments.length" title="No comments yet" />

        <ul v-else class="space-y-4 mb-6">
          <li v-for="c in comments" :key="c.id" class="border-b border-gray-100 pb-4 last:border-0 last:pb-0">
            <div class="flex items-center justify-between mb-1">
              <span class="text-sm font-medium text-gray-800">{{ c.author }}</span>
              <span class="text-xs text-gray-400">{{ formatDate(c.createdAt) }}</span>
            </div>
            <p class="text-sm text-gray-700 whitespace-pre-wrap">{{ c.text }}</p>
          </li>
        </ul>

        <!-- Add comment (hidden if Cancelled) -->
        <template v-if="ticket.status !== 'CANCELLED'">
          <ErrorBanner v-if="commentError" :title="commentError.message" class="mb-3" />
          <form @submit.prevent="onAddComment" novalidate class="border-t border-gray-100 pt-4">
            <label class="block text-sm font-medium text-gray-700 mb-1">Add a comment</label>
            <textarea v-model="commentText" rows="3" maxlength="2000"
              placeholder="Write your comment…"
              class="w-full border border-gray-300 rounded-md px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
              :class="{ 'border-red-400': commentFieldError }"/>
            <p v-if="commentFieldError" class="mt-1 text-xs text-red-600">{{ commentFieldError }}</p>
            <button type="submit" :disabled="addingComment"
              class="mt-2 px-4 py-2 bg-blue-600 text-white rounded-md text-sm font-medium hover:bg-blue-700 disabled:opacity-50">
              {{ addingComment ? 'Posting…' : 'Post Comment' }}
            </button>
          </form>
        </template>
      </div>
    </template>
  </div>
</template>

<script lang="ts">
import { defineComponent, ref, reactive, computed, onMounted } from 'vue';
import { getTicket, updateTicket, changeStatus, listComments, addComment } from '../api/tickets';
import { Ticket, Comment, ApiError, TicketStatus } from '../api/types';
import { useUsers } from '../composables/useUsers';
import LoadingSpinner from '../components/LoadingSpinner.vue';
import EmptyState     from '../components/EmptyState.vue';
import ErrorBanner    from '../components/ErrorBanner.vue';
import StatusBadge    from '../components/StatusBadge.vue';
import PriorityBadge  from '../components/PriorityBadge.vue';

const STATUS_LABELS: Record<TicketStatus, string> = {
  OPEN: 'Open', IN_PROGRESS: 'In Progress', RESOLVED: 'Resolved', CLOSED: 'Closed', CANCELLED: 'Cancelled'
};

export default defineComponent({
  name: 'TicketDetailView',
  components: { LoadingSpinner, EmptyState, ErrorBanner, StatusBadge, PriorityBadge },
  props: { ticketId: { type: String, required: true } },
  setup(props) {
    const { users, fetchUsers } = useUsers();

    const loading     = ref(false);
    const loadError   = ref<ApiError | null>(null);
    const ticket      = ref<Ticket | null>(null);
    const editForm    = reactive({ title: '', description: '', priority: '', assignee: '' });

    const saving       = ref(false);
    const saveError    = ref<ApiError | null>(null);
    const conflictError = ref(false);

    const transitioning  = ref(false);
    const transitionError = ref<ApiError | null>(null);

    const commentsLoading = ref(false);
    const commentsError   = ref<ApiError | null>(null);
    const comments        = ref<Comment[]>([]);

    const commentText       = ref('');
    const addingComment     = ref(false);
    const commentError      = ref<ApiError | null>(null);
    const commentFieldError = computed(() => commentError.value?.fieldErrors?.['text']);

    const isTerminal = computed(() =>
      ticket.value?.status === 'CLOSED' || ticket.value?.status === 'CANCELLED');

    function syncEditForm(t: Ticket): void {
      editForm.title       = t.title;
      editForm.description = t.description;
      editForm.priority    = t.priority;
      editForm.assignee    = t.assignee ?? '';
    }

    async function load(): Promise<void> {
      loading.value   = true;
      loadError.value = null;
      try {
        ticket.value = await getTicket(props.ticketId);
        syncEditForm(ticket.value);
      } catch (err) {
        loadError.value = err as ApiError;
      } finally {
        loading.value = false;
      }
    }

    async function loadComments(): Promise<void> {
      commentsLoading.value = true;
      commentsError.value   = null;
      try {
        comments.value = await listComments(props.ticketId);
      } catch (err) {
        commentsError.value = err as ApiError;
      } finally {
        commentsLoading.value = false;
      }
    }

    async function onSave(): Promise<void> {
      if (!ticket.value) { return; }
      saving.value       = true;
      saveError.value    = null;
      conflictError.value = false;
      try {
        ticket.value = await updateTicket(props.ticketId, {
          title:       editForm.title,
          description: editForm.description,
          priority:    editForm.priority as 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL',
          assignee:    editForm.assignee || undefined,
          revision:    ticket.value.revision
        });
        syncEditForm(ticket.value);
      } catch (err) {
        const apiErr = err as ApiError;
        saveError.value = apiErr;
        if (apiErr.code === 'TICKET_VERSION_CONFLICT') { conflictError.value = true; }
      } finally {
        saving.value = false;
      }
    }

    async function doTransition(target: TicketStatus): Promise<void> {
      if (!ticket.value) { return; }
      transitioning.value  = true;
      transitionError.value = null;
      try {
        ticket.value = await changeStatus(props.ticketId, {
          targetStatus: target,
          revision:     ticket.value.revision
        });
        syncEditForm(ticket.value);
      } catch (err) {
        transitionError.value = err as ApiError;
      } finally {
        transitioning.value = false;
      }
    }

    async function onAddComment(): Promise<void> {
      commentError.value  = null;
      addingComment.value = true;
      try {
        const c = await addComment(props.ticketId, { text: commentText.value });
        comments.value = [...comments.value, c];
        commentText.value = '';
        // Adding a comment increments the ticket revision in JCR. Reload the
        // ticket so subsequent edits and status changes use the new revision.
        await load();
      } catch (err) {
        commentError.value = err as ApiError;
      } finally {
        addingComment.value = false;
      }
    }

    function statusLabel(s: TicketStatus): string { return STATUS_LABELS[s] ?? s; }
    function saveFieldError(field: string): string | undefined { return saveError.value?.fieldErrors?.[field]; }
    function formatDate(iso: string): string { try { return new Date(iso).toLocaleDateString(); } catch { return iso; } }

    onMounted(() => {
      load();
      loadComments();
      fetchUsers();
    });

    return {
      loading, loadError, ticket, editForm, users,
      saving, saveError, conflictError, isTerminal,
      transitioning, transitionError,
      commentsLoading, commentsError, comments,
      commentText, addingComment, commentError, commentFieldError,
      load, onSave, doTransition, onAddComment,
      statusLabel, saveFieldError, formatDate
    };
  }
});
</script>
