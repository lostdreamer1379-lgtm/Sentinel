import { useEffect, useId, useLayoutEffect, useRef, useState, type KeyboardEvent } from "react";
import { createPortal } from "react-dom";
import { ChevronDown } from "lucide-react";
import clsx from "clsx";

export interface DropdownOption {
  value: string;
  label: string;
}

interface DropdownSelectProps {
  id?: string;
  ariaLabel: string;
  value: string;
  options: DropdownOption[];
  onValueChange: (value: string) => void;
  className?: string;
}

export function DropdownSelect({
  id,
  ariaLabel,
  value,
  options,
  onValueChange,
  className,
}: DropdownSelectProps) {
  const [open, setOpen] = useState(false);
  const [activeIndex, setActiveIndex] = useState(() =>
    Math.max(0, options.findIndex((option) => option.value === value)),
  );
  const rootRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const menuRef = useRef<HTMLDivElement>(null);
  const optionRefs = useRef<Array<HTMLButtonElement | null>>([]);
  const listboxId = useId();
  const [menuPosition, setMenuPosition] = useState<{ top: number; left: number; width: number; maxHeight: number } | null>(null);
  const selectedLabel = options.find((option) => option.value === value)?.label ?? value;

  useLayoutEffect(() => {
    if (!open) {
      setMenuPosition(null);
      return;
    }

    function updatePosition() {
      const bounds = triggerRef.current?.getBoundingClientRect();
      if (!bounds) return;

      const menuHeight = Math.max(0, Math.min(256, window.innerHeight - 16));
      const availableBelow = window.innerHeight - bounds.bottom - 8;
      const availableAbove = bounds.top - 8;
      const openAbove = availableBelow < Math.min(menuHeight, options.length * 40) && availableAbove > availableBelow;
      const maxHeight = Math.max(0, Math.min(menuHeight, openAbove ? availableAbove : availableBelow));
      const left = Math.max(8, Math.min(bounds.left, window.innerWidth - bounds.width - 8));
      setMenuPosition({
        top: openAbove ? bounds.top - maxHeight - 8 : bounds.bottom + 8,
        left,
        width: bounds.width,
        maxHeight,
      });
    }

    updatePosition();
    window.addEventListener("resize", updatePosition);
    window.addEventListener("scroll", updatePosition, true);
    return () => {
      window.removeEventListener("resize", updatePosition);
      window.removeEventListener("scroll", updatePosition, true);
    };
  }, [open, options.length]);

  useEffect(() => {
    if (!open) return;
    const selectedIndex = options.findIndex((option) => option.value === value);
    setActiveIndex(Math.max(0, selectedIndex));
    optionRefs.current[Math.max(0, selectedIndex)]?.focus();
  }, [open, options, value]);

  useEffect(() => {
    if (!open) return;
    function closeOnOutsidePointer(event: PointerEvent) {
      if (
        event.target instanceof Node &&
        !rootRef.current?.contains(event.target) &&
        !menuRef.current?.contains(event.target)
      ) {
        setOpen(false);
      }
    }
    document.addEventListener("pointerdown", closeOnOutsidePointer);
    return () => document.removeEventListener("pointerdown", closeOnOutsidePointer);
  }, [open]);

  function selectOption(option: DropdownOption) {
    onValueChange(option.value);
    setOpen(false);
    triggerRef.current?.focus();
  }

  function moveActiveOption(index: number) {
    const nextIndex = Math.max(0, Math.min(options.length - 1, index));
    setActiveIndex(nextIndex);
    optionRefs.current[nextIndex]?.focus();
  }

  function openAt(index: number) {
    setActiveIndex(Math.max(0, Math.min(options.length - 1, index)));
    setOpen(true);
  }

  function handleTriggerKeyDown(event: KeyboardEvent<HTMLButtonElement>) {
    if (event.key === "ArrowDown" || event.key === "ArrowUp") {
      event.preventDefault();
      openAt(Math.max(0, options.findIndex((option) => option.value === value)));
    } else if (event.key === "Home") {
      event.preventDefault();
      openAt(0);
    } else if (event.key === "End") {
      event.preventDefault();
      openAt(options.length - 1);
    } else if (event.key === "Escape") {
      setOpen(false);
    }
  }

  function handleOptionKeyDown(event: KeyboardEvent<HTMLButtonElement>, index: number) {
    if (event.key === "ArrowDown") {
      event.preventDefault();
      moveActiveOption(index + 1);
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      moveActiveOption(index - 1);
    } else if (event.key === "Home") {
      event.preventDefault();
      moveActiveOption(0);
    } else if (event.key === "End") {
      event.preventDefault();
      moveActiveOption(options.length - 1);
    } else if (event.key === "Escape") {
      event.preventDefault();
      setOpen(false);
      triggerRef.current?.focus();
    }
  }

  return (
    <div ref={rootRef} className={clsx("relative", className)}>
      <button
        id={id}
        ref={triggerRef}
        type="button"
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-controls={listboxId}
        onClick={() => setOpen((isOpen) => !isOpen)}
        onKeyDown={handleTriggerKeyDown}
        className={clsx(
          "flex w-full items-center justify-between gap-3 rounded-lg border bg-bg-main px-3 py-2 text-left text-sm text-text-primary outline-none transition-colors focus:border-accent-primary focus:ring-1 focus:ring-accent-primary",
          open ? "border-accent-primary" : "border-border",
        )}
      >
        <span className="truncate">{selectedLabel}</span>
        <ChevronDown
          aria-hidden="true"
          size={16}
          className={clsx("shrink-0 text-text-secondary transition-transform", open && "rotate-180")}
        />
      </button>
      {open && options.length > 0 && menuPosition && createPortal(
        <div
          ref={menuRef}
          id={listboxId}
          role="listbox"
          aria-label={ariaLabel}
          className="fixed z-[70] overflow-y-auto rounded-lg border border-border bg-bg-card p-1 shadow-xl"
          style={{
            top: menuPosition.top,
            left: menuPosition.left,
            width: menuPosition.width,
            maxHeight: menuPosition.maxHeight,
          }}
        >
          {options.map((option, index) => {
            const selected = option.value === value;
            const active = index === activeIndex;
            return (
              <button
                key={option.value}
                ref={(element) => { optionRefs.current[index] = element; }}
                type="button"
                role="option"
                aria-selected={selected}
                tabIndex={active ? 0 : -1}
                onFocus={() => setActiveIndex(index)}
                onMouseEnter={() => setActiveIndex(index)}
                onClick={() => selectOption(option)}
                onKeyDown={(event) => handleOptionKeyDown(event, index)}
                className={clsx(
                  "block w-full rounded-md px-3 py-2 text-left text-sm transition-colors",
                  selected
                    ? "bg-accent-primary/15 text-accent-primary"
                    : "text-text-primary hover:bg-bg-elevated hover:text-text-primary",
                  active && !selected && "bg-bg-elevated",
                )}
              >
                {option.label}
              </button>
            );
          })}
        </div>,
        document.body,
      )}
    </div>
  );
}
