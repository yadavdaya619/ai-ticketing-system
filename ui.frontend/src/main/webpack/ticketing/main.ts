import { createApp, h } from 'vue';
import { RouterView } from 'vue-router';
import router from './router';
import './ticketing.css';

function mount(): void {
  const mountEl = document.getElementById('ticket-app');
  if (!mountEl) { return; }
  const app = createApp({ render: () => h(RouterView) });
  app.use(router);
  app.mount(mountEl);
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', mount);
} else {
  mount();
}
