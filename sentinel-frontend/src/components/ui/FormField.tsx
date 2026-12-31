import type { ReactNode } from "react";

interface FormFieldProps {
  label: string;
  htmlFor: string;
  required?: boolean;
  hint?: string;
  error?: string;
  children: ReactNode;
}

export function FormField({ label, htmlFor, required, hint, error, children }: FormFieldProps) {
  return (
    <div>
      <label htmlFor={htmlFor} className="mb-1.5 block text-xs font-medium text-text-secondary">
        {label}
        {required && <span className="ml-0.5 text-critical">*</span>}
      </label>
      {children}
      {hint && !error && <p className="mt-1 text-[11px] text-text-secondary/70">{hint}</p>}
      {error && <p className="mt-1 text-[11px] text-critical">{error}</p>}
    </div>
  );
}

export const inputClassName =
  "w-full rounded-lg border border-border bg-bg-main px-3 py-2 text-sm text-text-primary placeholder:text-text-secondary/50 outline-none transition-colors focus:border-accent-primary focus:ring-1 focus:ring-accent-primary";
