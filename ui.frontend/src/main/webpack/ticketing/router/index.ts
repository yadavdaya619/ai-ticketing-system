import { createRouter, createWebHashHistory, RouteRecordRaw } from 'vue-router';
import TicketListView   from '../views/TicketListView.vue';
import TicketCreateView from '../views/TicketCreateView.vue';
import TicketDetailView from '../views/TicketDetailView.vue';

const routes: RouteRecordRaw[] = [
  { path: '/',                  redirect: '/tickets' },
  { path: '/tickets',           component: TicketListView,   name: 'ticket-list' },
  { path: '/tickets/new',       component: TicketCreateView, name: 'ticket-create' },
  { path: '/tickets/:ticketId', component: TicketDetailView, name: 'ticket-detail', props: true }
];

export default createRouter({
  history: createWebHashHistory(),
  routes
});
