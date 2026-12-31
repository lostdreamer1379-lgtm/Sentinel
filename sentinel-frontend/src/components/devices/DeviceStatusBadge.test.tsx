import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { DeviceStatusBadge } from "@/components/devices/DeviceStatusBadge";

describe("DeviceStatusBadge", () => {
  it("renders the Online label with a pulsing dot", () => {
    const { container } = render(<DeviceStatusBadge status="ONLINE" />);
    expect(screen.getByText("Online")).toBeInTheDocument();
    expect(container.querySelector(".animate-ping")).not.toBeNull();
  });

  it("renders the Offline label without a pulsing dot", () => {
    const { container } = render(<DeviceStatusBadge status="OFFLINE" />);
    expect(screen.getByText("Offline")).toBeInTheDocument();
    expect(container.querySelector(".animate-ping")).toBeNull();
  });

  it("renders the Archived label", () => {
    render(<DeviceStatusBadge status="ARCHIVED" />);
    expect(screen.getByText("Archived")).toBeInTheDocument();
  });

  it("renders the Pending label", () => {
    render(<DeviceStatusBadge status="PENDING" />);
    expect(screen.getByText("Pending")).toBeInTheDocument();
  });

  it("renders the Disabled label", () => {
    render(<DeviceStatusBadge status="DISABLED" />);
    expect(screen.getByText("Disabled")).toBeInTheDocument();
  });
});
