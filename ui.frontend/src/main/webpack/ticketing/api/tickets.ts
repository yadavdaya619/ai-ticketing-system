import { get, mutate } from './client';
import {
  Ticket, Comment, PagedResult,
  TicketListParams, CreateTicketRequest,
  UpdateTicketRequest, StatusTransitionRequest, AddCommentRequest
} from './types';

const base = (): string =>
  document.getElementById('ticket-app')?.dataset.apiBase ?? '/content/ai-ticketing-system/api';

export function listTickets(params: TicketListParams = {}): Promise<PagedResult<Ticket>> {
  const qs = new URLSearchParams();
  if (params.page     !== undefined) { qs.set('page',     String(params.page)); }
  if (params.pageSize !== undefined) { qs.set('pageSize', String(params.pageSize)); }
  if (params.status)                 { qs.set('status',   params.status); }
  if (params.keyword)                { qs.set('keyword',  params.keyword); }
  const query = qs.toString() ? `?${qs.toString()}` : '';
  return get<PagedResult<Ticket>>(`${base()}/tickets.list.json${query}`);
}

export function createTicket(req: CreateTicketRequest): Promise<Ticket> {
  return mutate<Ticket>('POST', `${base()}/tickets.create.json`, req);
}

export function getTicket(ticketId: string): Promise<Ticket> {
  return get<Ticket>(`${base()}/tickets.item.json/${ticketId}`);
}

export function updateTicket(ticketId: string, req: UpdateTicketRequest): Promise<Ticket> {
  return mutate<Ticket>('PUT', `${base()}/tickets.item.json/${ticketId}`, req);
}

export function changeStatus(ticketId: string, req: StatusTransitionRequest): Promise<Ticket> {
  return mutate<Ticket>('POST', `${base()}/tickets.status.json/${ticketId}`, req);
}

export function listComments(ticketId: string): Promise<Comment[]> {
  return get<Comment[]>(`${base()}/tickets.comments.json/${ticketId}`);
}

export function addComment(ticketId: string, req: AddCommentRequest): Promise<Comment> {
  return mutate<Comment>('POST', `${base()}/tickets.comments.json/${ticketId}`, req);
}
