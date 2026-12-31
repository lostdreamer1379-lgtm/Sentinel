import { describe, expect, it } from "vitest";
import { scenarioLabel, SCENARIO_OPTIONS } from "@/components/simulator/scenario-meta";

describe("scenarioLabel", () => {
  it("returns the human-readable label for a known scenario", () => {
    expect(scenarioLabel("TEMPERATURE_SPIKE")).toBe("Temperature Spike");
  });

  it("returns the human-readable label for NORMAL_OPERATION", () => {
    expect(scenarioLabel("NORMAL_OPERATION")).toBe("Normal Operation");
  });
});

describe("SCENARIO_OPTIONS", () => {
  it("includes all 8 built-in scenarios", () => {
    expect(SCENARIO_OPTIONS).toHaveLength(8);
  });

  it("every option has a non-empty label and description", () => {
    for (const option of SCENARIO_OPTIONS) {
      expect(option.label.length).toBeGreaterThan(0);
      expect(option.description.length).toBeGreaterThan(0);
    }
  });
});
