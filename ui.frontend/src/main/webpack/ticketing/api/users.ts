import { get } from './client';
import { User } from './types';

const base = (): string =>
  document.getElementById('ticket-app')?.dataset.apiBase ?? '/content/ai-ticketing-system/api';

export function listUsers(): Promise<User[]> {
  return get<User[]>(`${base()}/users.list.json`);
}
