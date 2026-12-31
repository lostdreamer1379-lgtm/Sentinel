import { afterEach, describe, expect, it, vi } from "vitest";
import { addIncidentComment, fetchAnomalies } from "@/lib/incidents";

describe("incident API", () => {
  afterEach(() => vi.unstubAllGlobals());

  it("preserves false active filters when requesting resolved anomalies", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => [],
    });
    vi.stubGlobal("fetch", fetchMock);

    await fetchAnomalies({ active: false, severity: "CRITICAL" });

    const [url] = fetchMock.mock.calls[0] as [string];
    const query = new URL(url).searchParams;
    expect(query.get("active")).toBe("false");
    expect(query.get("severity")).toBe("CRITICAL");
  });

  it("posts incident comments using the backend action contract", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({}),
    });
    vi.stubGlobal("fetch", fetchMock);

    await addIncidentComment("incident-123", "Operator", "Investigating the alert");

    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toContain("/api/v1/incidents/incident-123/comments");
    expect(init.method).toBe("POST");
    expect(JSON.parse(String(init.body))).toEqual({
      author: "Operator",
      message: "Investigating the alert",
    });
  });
});
