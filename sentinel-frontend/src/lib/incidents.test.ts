import { afterEach, describe, expect, it, vi } from "vitest";
import { addIncidentComment, fetchAnomalies, updateAnomalyRule } from "@/lib/incidents";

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

    await addIncidentComment("incident-123", "Investigating the alert");

    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toContain("/api/v1/incidents/incident-123/comments");
    expect(init.method).toBe("POST");
    expect(JSON.parse(String(init.body))).toEqual({
      message: "Investigating the alert",
    });
  });

  it("updates one anomaly rule through the runtime settings endpoint", async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({ rule: "SPIKE", enabled: false, parameters: {} }),
    });
    vi.stubGlobal("fetch", fetchMock);

    await updateAnomalyRule("SPIKE", false);

    const [url, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(url).toContain("/api/v1/anomaly-rules/SPIKE");
    expect(init.method).toBe("PUT");
    expect(JSON.parse(String(init.body))).toEqual({ enabled: false });
  });
});
