export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED' | 'CANCELLED';
export type TicketPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface Ticket {
  id: string;
  title: string;
  description: string;
  status: TicketStatus;
  priority: TicketPriority;
  assignee: string | null;
  createdBy: string;
  createdAt: string;
  updatedAt: string;
  revision: number;
  allowedTransitions: TicketStatus[];
}

export interface Comment {
  id: string;
  ticketId: string;
  text: string;
  author: string;
  createdAt: string;
}

export interface User {
  id: string;
  displayName: string;
}

export interface PagedResult<T> {
  items: T[];
  page: number;
  pageSize: number;
  hasMore: boolean;
}

export interface ApiError {
  status: number;
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
}

export interface TicketListParams {
  page?: number;
  pageSize?: number;
  status?: TicketStatus;
  keyword?: string;
}

export interface CreateTicketRequest {
  title: string;
  description: string;
  priority: TicketPriority;
  assignee?: string;
}

export interface UpdateTicketRequest {
  title?: string;
  description?: string;
  priority?: TicketPriority;
  assignee?: string;
  revision: number;
}

export interface StatusTransitionRequest {
  targetStatus: TicketStatus;
  revision: number;
}

export interface AddCommentRequest {
  text: string;
}
