import { Card } from "@/components/ui/Card";
import type { AnomalyRuleSetting } from "@/types/incident";

interface DetectionRulesPanelProps {
  rules: AnomalyRuleSetting[];
  canManage: boolean;
  isPending: boolean;
  updateError?: string;
  onToggle: (rule: AnomalyRuleSetting["rule"], enabled: boolean) => void;
}

export function DetectionRulesPanel({
  rules,
  canManage,
  isPending,
  updateError,
  onToggle,
}: DetectionRulesPanelProps) {
  return (
    <div>
      <p className="mb-3 text-xs text-text-secondary">
        Changes take effect on the next telemetry reading or scheduled health sweep. Rule choices reset to the application configuration after a backend restart.
      </p>
      {updateError && <p role="alert" className="mb-3 text-xs text-critical">{updateError}</p>}
      <div className="grid gap-3 md:grid-cols-2">
        {rules.map((rule) => {
          const label = formatRuleLabel(rule.rule);
          return (
            <Card key={rule.rule} className="bg-bg-elevated/40 p-4">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-text-primary">{label}</p>
                  <p className="mt-1 text-xs text-text-secondary">{ruleDescription(rule.rule)}</p>
                </div>
                <div className="flex shrink-0 flex-col items-end gap-1">
                  <span className={rule.enabled ? "text-xs font-medium text-success" : "text-xs font-medium text-text-secondary"}>
                    {rule.enabled ? "Enabled" : "Disabled"}
                  </span>
                  <button
                    type="button"
                    role="switch"
                    aria-label={`${rule.enabled ? "Disable" : "Enable"} ${label}`}
                    aria-checked={rule.enabled}
                    disabled={!canManage || isPending}
                    onClick={() => onToggle(rule.rule, !rule.enabled)}
                    className={`relative inline-flex h-6 w-11 items-center rounded-full border transition-colors disabled:cursor-not-allowed disabled:opacity-50 ${
                      rule.enabled
                        ? "border-accent-primary bg-accent-primary/80"
                        : "border-border bg-bg-main"
                    }`}
                  >
                    <span className={`inline-block h-4 w-4 rounded-full bg-white transition-transform ${
                      rule.enabled ? "translate-x-6" : "translate-x-1"
                    }`} />
                  </button>
                </div>
              </div>
              <dl className="mt-3 space-y-1 border-t border-border pt-3">
                {Object.entries(rule.parameters).map(([key, value]) => (
                  <div key={key} className="flex justify-between gap-3 text-xs">
                    <dt className="text-text-secondary">{formatRuleLabel(key)}</dt>
                    <dd className="text-right text-text-primary">{value}</dd>
                  </div>
                ))}
              </dl>
            </Card>
          );
        })}
      </div>
      {!canManage && (
        <p className="mt-3 text-[10px] text-text-secondary">Only administrators and operators can change detection rules.</p>
      )}
    </div>
  );
}

function formatRuleLabel(value: string): string {
  return value
    .split("_")
    .map((part) => part.charAt(0) + part.slice(1).toLowerCase())
    .join(" ");
}

function ruleDescription(rule: AnomalyRuleSetting["rule"]): string {
  switch (rule) {
    case "THRESHOLD_VIOLATION":
      return "Detects readings outside configured warning or critical sensor thresholds.";
    case "SPIKE":
      return "Detects sudden changes from the previous sensor reading.";
    case "SUSTAINED_VIOLATION":
      return "Detects repeated readings beyond a configured threshold.";
    case "MISSING_HEARTBEAT":
      return "Detects devices that miss their expected heartbeat window.";
    case "STALE_TELEMETRY":
      return "Detects sensors that stop sending telemetry.";
    case "SENSOR_MALFUNCTION":
      return "Detects readings outside the sensor's configured operating range.";
    case "BATTERY_DEPLETION":
      return "Detects battery readings at or below the critical percentage.";
  }
}
