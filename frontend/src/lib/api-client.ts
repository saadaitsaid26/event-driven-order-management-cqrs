import type { QueryClient, QueryKey } from "@tanstack/react-query";

export class ApiError extends Error {
  status: number;
  title: string;
  fieldErrors?: Record<string, string>;

  constructor(
    status: number,
    title: string,
    message: string,
    fieldErrors?: Record<string, string>
  ) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.title = title;
    this.fieldErrors = fieldErrors;
  }
}

type TokenProvider = () => Promise<string | undefined>;

let tokenProvider: TokenProvider | null = null;

export function registerTokenProvider(provider: TokenProvider | null): void {
  tokenProvider = provider;
}

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || "").replace(/\/$/, "");

export async function apiFetch<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const headers = new Headers(options.headers);
  if (!headers.has("Accept")) {
    headers.set("Accept", "application/json");
  }
  if (options.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  if (tokenProvider) {
    const token = await tokenProvider();
    if (token) {
      headers.set("Authorization", `Bearer ${token}`);
    }
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    let title = `Erreur HTTP ${response.status}`;
    let detail = response.statusText || "La requête a échoué";
    let fieldErrors: Record<string, string> | undefined;

    try {
      const payload = (await response.json()) as {
        title?: string;
        detail?: string;
        message?: string;
        errors?: Record<string, string>;
      };
      if (payload.title) title = payload.title;
      if (payload.detail) detail = payload.detail;
      else if (payload.message) detail = payload.message;
      if (payload.errors) fieldErrors = payload.errors;
    } catch {
      // Ignore non-JSON error payloads
    }

    if (response.status === 401) {
      detail = "Session expirée ou authentification requise.";
    } else if (response.status === 403) {
      detail = "Vous ne disposez pas des droits nécessaires pour cette action.";
    }

    throw new ApiError(response.status, title, detail, fieldErrors);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

/**
 * Invalidates query caches immediately and performs a short follow-up invalidation
 * so async Axon TrackingEventProcessor MySQL projections appear smoothly.
 */
export async function invalidateAfterCommand(
  queryClient: QueryClient,
  keys: QueryKey[]
): Promise<void> {
  await Promise.all(keys.map((key) => queryClient.invalidateQueries({ queryKey: key })));
  window.setTimeout(() => {
    void Promise.all(keys.map((key) => queryClient.invalidateQueries({ queryKey: key })));
  }, 350);
}
