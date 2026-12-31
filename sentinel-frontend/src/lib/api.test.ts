import { afterEach, describe, expect, it, vi } from "vitest";
import { apiFetch, setAccessToken } from "@/lib/api";

describe("apiFetch authentication", () => {
  afterEach(() => {
    setAccessToken(null);
    vi.unstubAllGlobals();
  });

  it("adds a bearer token without replacing caller headers", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), { status: 200, headers: { "Content-Type": "application/json" } }),
    );
    vi.stubGlobal("fetch", fetchMock);
    setAccessToken("session-token");

    await apiFetch<{ ok: boolean }>("/api/v1/test", { headers: { "X-Request-Id": "request-1" } });

    const request = fetchMock.mock.calls[0][1] as RequestInit;
    const headers = new Headers(request.headers);
    expect(headers.get("Authorization")).toBe("Bearer session-token");
    expect(headers.get("X-Request-Id")).toBe("request-1");
    expect(headers.get("Content-Type")).toBe("application/json");
  });

  it("does not add bearer credentials after sign-out", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ ok: true }), { status: 200, headers: { "Content-Type": "application/json" } }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await apiFetch<{ ok: boolean }>("/api/v1/test");

    const request = fetchMock.mock.calls[0][1] as RequestInit;
    expect(new Headers(request.headers).has("Authorization")).toBe(false);
  });
});
