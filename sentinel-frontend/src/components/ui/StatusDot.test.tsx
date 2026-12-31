import { render } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { StatusDot } from "@/components/ui/StatusDot";

describe("StatusDot", () => {
  it("applies the success tone class", () => {
    const { container } = render(<StatusDot tone="success" />);
    const dot = container.querySelector("span.bg-success");
    expect(dot).not.toBeNull();
  });

  it("applies the critical tone class", () => {
    const { container } = render(<StatusDot tone="critical" />);
    const dot = container.querySelector("span.bg-critical");
    expect(dot).not.toBeNull();
  });

  it("renders a pulsing ping element when pulse is true", () => {
    const { container } = render(<StatusDot tone="success" pulse />);
    expect(container.querySelector(".animate-ping")).not.toBeNull();
  });

  it("omits the ping element when pulse is false", () => {
    const { container } = render(<StatusDot tone="success" pulse={false} />);
    expect(container.querySelector(".animate-ping")).toBeNull();
  });
});
