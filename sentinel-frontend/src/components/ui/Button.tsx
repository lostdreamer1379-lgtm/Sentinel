import type { ButtonHTMLAttributes } from "react";
import clsx from "clsx";

type Variant = "primary" | "secondary" | "danger" | "ghost";

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant;
  loading?: boolean;
}

const VARIANT_CLASSES: Record<Variant, string> = {
  primary: "bg-accent-primary text-bg-main hover:bg-accent-primary/90",
  secondary: "border border-border bg-bg-elevated text-text-primary hover:bg-bg-elevated/70",
  danger: "bg-critical/15 text-critical hover:bg-critical/25",
  ghost: "text-text-secondary hover:bg-bg-elevated hover:text-text-primary",
};

export function Button({ variant = "primary", loading, disabled, className, children, ...rest }: ButtonProps) {
  return (
    <button
      type="button"
      disabled={disabled || loading}
      className={clsx(
        "inline-flex items-center justify-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition-colors disabled:cursor-not-allowed disabled:opacity-50",
        VARIANT_CLASSES[variant],
        className,
      )}
      {...rest}
    >
      {loading ? "Working..." : children}
    </button>
  );
}
