import { describe, expect, it } from "vitest";
import { createEmptySensorDraft, parseOptionalNumber } from "@/components/devices/sensor-draft";

describe("parseOptionalNumber", () => {
  it("returns null for an empty string", () => {
    expect(parseOptionalNumber("")).toBeNull();
  });

  it("returns null for a whitespace-only string", () => {
    expect(parseOptionalNumber("   ")).toBeNull();
  });

  it("parses a valid number string", () => {
    expect(parseOptionalNumber("42.5")).toBe(42.5);
  });

  it("parses a negative number string", () => {
    expect(parseOptionalNumber("-10")).toBe(-10);
  });

  it("returns null for a non-numeric string", () => {
    expect(parseOptionalNumber("abc")).toBeNull();
  });
});

describe("createEmptySensorDraft", () => {
  it("produces sensible defaults", () => {
    const draft = createEmptySensorDraft();
    expect(draft.metricType).toBe("TEMPERATURE");
    expect(draft.dataType).toBe("NUMERIC");
    expect(draft.unit).toBe("°C");
    expect(draft.name).toBe("");
  });

  it("produces a unique draftId each time", () => {
    const a = createEmptySensorDraft();
    const b = createEmptySensorDraft();
    expect(a.draftId).not.toBe(b.draftId);
  });
});
