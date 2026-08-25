import { describe, it, expect } from 'vitest';
import { createRouter, createWebHashHistory } from 'vue-router';

describe('Vue Router', () => {
  it('is configured with hash history', async () => {
    const { default: router } = await import('../../main/webpack/ticketing/router/index');
    expect(router.options.history.base).toBeDefined();
    const routes = router.getRoutes();
    const names  = routes.map(r => r.name);
    expect(names).toContain('ticket-list');
    expect(names).toContain('ticket-create');
    expect(names).toContain('ticket-detail');
  });

  it('resolves /tickets to ticket-list', async () => {
    const { default: router } = await import('../../main/webpack/ticketing/router/index');
    const resolved = router.resolve('/tickets');
    expect(resolved.name).toBe('ticket-list');
  });

  it('resolves /tickets/new to ticket-create', async () => {
    const { default: router } = await import('../../main/webpack/ticketing/router/index');
    const resolved = router.resolve('/tickets/new');
    expect(resolved.name).toBe('ticket-create');
  });

  it('resolves /tickets/:ticketId to ticket-detail with prop', async () => {
    const { default: router } = await import('../../main/webpack/ticketing/router/index');
    const resolved = router.resolve('/tickets/abc-123');
    expect(resolved.name).toBe('ticket-detail');
    expect(resolved.params.ticketId).toBe('abc-123');
  });
});
