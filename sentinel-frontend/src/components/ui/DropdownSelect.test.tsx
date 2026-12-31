import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { DropdownSelect } from "@/components/ui/DropdownSelect";

const options = [
  { value: "", label: "All status" },
  { value: "OPEN", label: "Open" },
  { value: "RESOLVED", label: "Resolved" },
];

describe("DropdownSelect", () => {
  it("uses the dark menu style and updates its selection", () => {
    const onValueChange = vi.fn();
    render(
      <DropdownSelect
        ariaLabel="Filter incident status"
        value=""
        options={options}
        onValueChange={onValueChange}
      />,
    );

    fireEvent.click(screen.getByRole("button", { name: "Filter incident status" }));
    const menu = screen.getByRole("listbox", { name: "Filter incident status" });
    expect(menu).toHaveClass("bg-bg-card");
    expect(menu.parentElement).toBe(document.body);
    expect(screen.getByRole("option", { name: "All status" })).toHaveClass("bg-accent-primary/15");

    fireEvent.click(screen.getByRole("option", { name: "Open" }));

    expect(onValueChange).toHaveBeenCalledWith("OPEN");
    expect(screen.queryByRole("listbox")).not.toBeInTheDocument();
  });

  it("closes on Escape and returns focus to the trigger", () => {
    render(
      <DropdownSelect
        ariaLabel="Filter incident status"
        value=""
        options={options}
        onValueChange={vi.fn()}
      />,
    );

    const trigger = screen.getByRole("button", { name: "Filter incident status" });
    fireEvent.click(trigger);
    fireEvent.keyDown(screen.getByRole("option", { name: "All status" }), { key: "Escape" });

    expect(screen.queryByRole("listbox")).not.toBeInTheDocument();
    expect(trigger).toHaveFocus();
  });
});
