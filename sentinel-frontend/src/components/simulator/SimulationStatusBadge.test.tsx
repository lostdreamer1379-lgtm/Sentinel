import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { SimulationStatusBadge } from "@/components/simulator/SimulationStatusBadge";

describe("SimulationStatusBadge", () => {
  it("renders Running with a pulsing dot", () => {
    const { container } = render(<SimulationStatusBadge status="RUNNING" />);
    expect(screen.getByText("Running")).toBeInTheDocument();
    expect(container.querySelector(".animate-ping")).not.toBeNull();
  });

  it("renders Paused without a pulsing dot", () => {
    const { container } = render(<SimulationStatusBadge status="PAUSED" />);
    expect(screen.getByText("Paused")).toBeInTheDocument();
    expect(container.querySelector(".animate-ping")).toBeNull();
  });

  it("renders Failed", () => {
    render(<SimulationStatusBadge status="FAILED" />);
    expect(screen.getByText("Failed")).toBeInTheDocument();
  });

  it("renders Created", () => {
    render(<SimulationStatusBadge status="CREATED" />);
    expect(screen.getByText("Created")).toBeInTheDocument();
  });

  it("renders Stopped", () => {
    render(<SimulationStatusBadge status="STOPPED" />);
    expect(screen.getByText("Stopped")).toBeInTheDocument();
  });
});
