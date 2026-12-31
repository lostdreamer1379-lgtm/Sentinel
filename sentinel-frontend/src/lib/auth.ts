import { apiFetch } from "@/lib/api";
import type { AuditEvent, AuthResponse, AuthUser, UserRole } from "@/types/auth";

export function login(username: string, password: string): Promise<AuthResponse> {
  return apiFetch<AuthResponse>("/api/v1/auth/login", {
    method: "POST",
    body: JSON.stringify({ username, password }),
  });
}

export function bootstrapAdmin(username: string, password: string): Promise<AuthUser> {
  return apiFetch<AuthUser>("/api/v1/auth/bootstrap", {
    method: "POST",
    body: JSON.stringify({ username, password }),
  });
}

export function currentUser(): Promise<AuthUser> {
  return apiFetch<AuthUser>("/api/v1/auth/me");
}

export function listUsers(): Promise<AuthUser[]> {
  return apiFetch<AuthUser[]>("/api/v1/auth/users");
}

export function createUser(username: string, password: string, role: UserRole): Promise<AuthUser> {
  return apiFetch<AuthUser>("/api/v1/auth/users", {
    method: "POST",
    body: JSON.stringify({ username, password, role }),
  });
}

export function updateUser(id: string, changes: { role?: UserRole; enabled?: boolean }): Promise<AuthUser> {
  return apiFetch<AuthUser>(`/api/v1/auth/users/${id}`, {
    method: "PATCH",
    body: JSON.stringify(changes),
  });
}

export function fetchAuditEvents(limit = 50): Promise<AuditEvent[]> {
  return apiFetch<AuditEvent[]>(`/api/v1/audit-events?limit=${limit}`);
}
