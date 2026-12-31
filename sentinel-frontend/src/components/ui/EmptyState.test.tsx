import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Server } from "lucide-react";
import { EmptyState } from "@/components/ui/EmptyState";

describe("EmptyState", () => {
  it("renders the title and description", () => {
    render(
      <EmptyState
        icon={Server}
        title="No devices registered"
        description="Device registration ships in Phase 2."
      />,
    );

    expect(screen.getByText("No devices registered")).toBeInTheDocument();
    expect(screen.getByText("Device registration ships in Phase 2.")).toBeInTheDocument();
  });

  it("renders the optional action when provided", () => {
    render(
      <EmptyState
        icon={Server}
        title="No devices"
        description="desc"
        action={<button type="button">Register device</button>}
      />,
    );

    expect(screen.getByRole("button", { name: "Register device" })).toBeInTheDocument();
  });

  it("omits the action slot when none is provided", () => {
    render(<EmptyState icon={Server} title="No devices" description="desc" />);

    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });
});
