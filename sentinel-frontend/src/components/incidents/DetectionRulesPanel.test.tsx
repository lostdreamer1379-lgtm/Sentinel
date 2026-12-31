import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { DetectionRulesPanel } from "@/components/incidents/DetectionRulesPanel";
import type { AnomalyRuleSetting } from "@/types/incident";

const rules: AnomalyRuleSetting[] = [
  {
    rule: "THRESHOLD_VIOLATION",
    enabled: true,
    parameters: { thresholds: "Configured per sensor" },
  },
  {
    rule: "SPIKE",
    enabled: false,
    parameters: { absoluteDelta: "10" },
  },
];

describe("DetectionRulesPanel", () => {
  it("shows each rule state and sends the requested toggle", () => {
    const onToggle = vi.fn();
    render(
      <DetectionRulesPanel
        rules={rules}
        canManage
        isPending={false}
        onToggle={onToggle}
      />,
    );

    expect(screen.getByRole("switch", { name: "Disable Threshold Violation" })).toHaveAttribute("aria-checked", "true");
    fireEvent.click(screen.getByRole("switch", { name: "Enable Spike" }));

    expect(onToggle).toHaveBeenCalledWith("SPIKE", true);
  });

  it("does not allow viewers to change rules", () => {
    render(
      <DetectionRulesPanel
        rules={rules}
        canManage={false}
        isPending={false}
        onToggle={vi.fn()}
      />,
    );

    expect(screen.getByRole("switch", { name: "Disable Threshold Violation" })).toBeDisabled();
    expect(screen.getByText("Only administrators and operators can change detection rules.")).toBeInTheDocument();
  });
});
