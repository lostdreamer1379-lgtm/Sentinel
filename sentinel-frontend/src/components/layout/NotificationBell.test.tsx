import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";
import { NotificationBell } from "@/components/layout/NotificationBell";

const mockState = vi.hoisted(() => ({
  anomalies: [] as Array<{
    id: string;
    correlationKey: string;
    deviceId: string;
    sensorId: string | null;
    rule: "THRESHOLD_VIOLATION";
    severity: "CRITICAL";
    observedValue: number | null;
    expectedRange: string | null;
    firstDetectedAt: string;
    lastDetectedAt: string;
    explanation: string;
    occurrenceCount: number;
    eventIds: string[];
    active: boolean;
    resolvedAt: string | null;
  }>,
  devices: [] as Array<{
    id: string;
    name: string;
    sensors: Array<{ id: string; name: string; unit: string | null }>;
  }>,
}));

vi.mock("@/hooks/useIncidents", () => ({
  useAnomalies: () => ({ data: mockState.anomalies, isError: false }),
}));

vi.mock("@/hooks/useDevices", () => ({
  useDevices: () => ({ data: mockState.devices }),
}));

describe("NotificationBell", () => {
  beforeEach(() => {
    localStorage.clear();
    sessionStorage.clear();
    mockState.anomalies = [];
    mockState.devices = [{
      id: "device-12345678",
      name: "North gateway",
      sensors: [{ id: "sensor-12345678", name: "Ambient temperature", unit: "C" }],
    }];
  });

  it("shows a detailed notification for a new anomaly outside the Incidents view", async () => {
    const view = renderBell(false);
    mockState.anomalies = [anomaly()];
    view.rerender(
      <MemoryRouter>
        <NotificationBell username="operator" suppressAnomalyNotifications={false} />
      </MemoryRouter>,
    );

    fireEvent.click(await screen.findByRole("button", { name: /Notifications/ }));
    expect(await screen.findByText("Threshold Violation anomaly on North gateway")).toBeInTheDocument();
    expect(screen.getByText(/Ambient temperature · Observed 42 C; expected 35-45/)).toBeInTheDocument();
    expect(screen.getByText(/Temperature exceeded the critical threshold/)).toBeInTheDocument();
  });

  it("suppresses notifications while an Incidents view is focused in another window", async () => {
    localStorage.setItem("sentinel.active-view.other-window", `incidents|1|${Date.now()}`);
    const view = renderBell(false);
    mockState.anomalies = [anomaly()];
    view.rerender(
      <MemoryRouter>
        <NotificationBell username="operator" suppressAnomalyNotifications={false} />
      </MemoryRouter>,
    );

    fireEvent.click(await screen.findByRole("button", { name: /Notifications/ }));
    expect(screen.getByText("No anomaly notifications yet.")).toBeInTheDocument();
  });

  it("suppresses notifications in the current Incidents view", async () => {
    const view = renderBell(true);
    mockState.anomalies = [anomaly()];
    view.rerender(
      <MemoryRouter>
        <NotificationBell username="operator" suppressAnomalyNotifications />
      </MemoryRouter>,
    );

    fireEvent.click(await screen.findByRole("button", { name: /Notifications/ }));
    expect(screen.getByText("No anomaly notifications yet.")).toBeInTheDocument();
  });
});

function renderBell(suppressAnomalyNotifications: boolean) {
  return render(
    <MemoryRouter>
      <NotificationBell username="operator" suppressAnomalyNotifications={suppressAnomalyNotifications} />
    </MemoryRouter>,
  );
}

function anomaly() {
  return {
    id: "anomaly-1",
    correlationKey: "device-sensor-rule",
    deviceId: "device-12345678",
    sensorId: "sensor-12345678",
    rule: "THRESHOLD_VIOLATION" as const,
    severity: "CRITICAL" as const,
    observedValue: 42,
    expectedRange: "35-45",
    firstDetectedAt: "2026-12-31T12:00:00Z",
    lastDetectedAt: "2026-12-31T12:01:00Z",
    explanation: "Temperature exceeded the critical threshold",
    occurrenceCount: 1,
    eventIds: ["event-1"],
    active: true,
    resolvedAt: null,
  };
}
