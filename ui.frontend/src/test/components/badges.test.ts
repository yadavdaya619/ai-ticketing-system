import { describe, it, expect } from 'vitest';
import { mount } from '@vue/test-utils';
import StatusBadge from '../../main/webpack/ticketing/components/StatusBadge.vue';
import PriorityBadge from '../../main/webpack/ticketing/components/PriorityBadge.vue';

describe('StatusBadge', () => {
  it('renders OPEN with correct label and class', () => {
    const w = mount(StatusBadge, { props: { status: 'OPEN' } });
    expect(w.text()).toBe('Open');
    expect(w.classes()).toContain('bg-blue-100');
  });

  it('renders CANCELLED with correct label', () => {
    const w = mount(StatusBadge, { props: { status: 'CANCELLED' } });
    expect(w.text()).toBe('Cancelled');
  });

  it('renders CLOSED with grey class', () => {
    const w = mount(StatusBadge, { props: { status: 'CLOSED' } });
    expect(w.classes()).toContain('bg-gray-100');
  });
});

describe('PriorityBadge', () => {
  it('renders CRITICAL with red class', () => {
    const w = mount(PriorityBadge, { props: { priority: 'CRITICAL' } });
    expect(w.text()).toBe('Critical');
    expect(w.classes()).toContain('bg-red-100');
  });

  it('renders LOW with grey class', () => {
    const w = mount(PriorityBadge, { props: { priority: 'LOW' } });
    expect(w.text()).toBe('Low');
  });
});
