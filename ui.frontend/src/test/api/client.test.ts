import { describe, it, expect, vi, beforeEach } from 'vitest';

global.fetch = vi.fn();

describe('API client', () => {
  beforeEach(() => { vi.clearAllMocks(); });

  it('throws a normalized ApiError on non-ok response', async () => {
    (global.fetch as ReturnType<typeof vi.fn>)
      .mockResolvedValueOnce({ ok: false, status: 404, statusText: 'Not Found',
        json: async () => ({ code: 'TICKET_NOT_FOUND', message: 'Ticket not found' }) });

    const { get } = await import('../../main/webpack/ticketing/api/client');
    await expect(get('/test')).rejects.toMatchObject({ status: 404, code: 'TICKET_NOT_FOUND' });
  });

  it('returns parsed JSON on ok response', async () => {
    (global.fetch as ReturnType<typeof vi.fn>)
      .mockResolvedValueOnce({ ok: true, status: 200, json: async () => ({ id: '123' }) });

    const { get } = await import('../../main/webpack/ticketing/api/client');
    const result = await get<{ id: string }>('/test');
    expect(result.id).toBe('123');
  });

  it('falls back to UNKNOWN_ERROR code when body has no code', async () => {
    (global.fetch as ReturnType<typeof vi.fn>)
      .mockResolvedValueOnce({ ok: false, status: 500, statusText: 'Server Error',
        json: async () => ({}) });

    const { get } = await import('../../main/webpack/ticketing/api/client');
    await expect(get('/fail')).rejects.toMatchObject({ code: 'UNKNOWN_ERROR' });
  });
});
