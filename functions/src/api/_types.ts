import type { IncomingHttpHeaders } from 'node:http';

/**
 * Runtime-agnostic HTTP request/response types compatible with
 * Firebase Cloud Functions Gen 2 (`onRequest`) and Express.
 */
export interface ApiRequest {
  method?: string;
  url?: string;
  path?: string;
  originalUrl?: string;
  headers: IncomingHttpHeaders;
  query: Record<string, string | string[] | undefined>;
  body: any;
  rawBody?: Buffer;
  ip?: string;
  socket?: { remoteAddress?: string };
}

export interface ApiResponse {
  status(code: number): this;
  json(payload: unknown): this;
  send(payload: unknown): this;
  setHeader(name: string, value: string | string[]): this;
  end(): this;
}

export type ApiHandler = (req: ApiRequest, res: ApiResponse) => Promise<unknown> | unknown;
