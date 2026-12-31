/**
 * Minimal typed wrapper around fetch for calling the Sentinel backend.
 *
 * Deliberately small for Phase 1: there is exactly one real endpoint
 * (/api/v1/status) to call. As Phase 2 onward adds devices, sensors,
 * simulations, telemetry, incidents and commands, each domain gets its own
 * module under src/lib/ (e.g. devices.ts) built on this same `apiFetch`
 * helper rather than each page rolling its own fetch logic.
 */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  constructor(
    public readonly status: number,
    message: string,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

export async function apiFetch<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    headers: {
      "Content-Type": "application/json",
      ...init?.headers,
    },
    ...init,
  });

  if (!response.ok) {
    let message = `Request to ${path} failed with status ${response.status}`;
    try {
      const body = await response.json();
      if (body?.message) {
        message = body.message;
      }
    } catch {
      // Response body wasn't JSON; fall back to the generic message above.
    }
    throw new ApiError(response.status, message);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}
