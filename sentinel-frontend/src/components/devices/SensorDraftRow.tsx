import { Trash2 } from "lucide-react";
import { DropdownSelect } from "@/components/ui/DropdownSelect";
import { inputClassName } from "@/components/ui/FormField";
import { METRIC_TYPE_DEFAULT_UNITS, METRIC_TYPE_OPTIONS, type SensorDraft } from "@/components/devices/sensor-draft";
import type { MetricType, SensorDataType } from "@/types/device";

interface SensorDraftRowProps {
  draft: SensorDraft;
  onChange: (updated: SensorDraft) => void;
  onRemove: () => void;
}

export function SensorDraftRow({ draft, onChange, onRemove }: SensorDraftRowProps) {
  function update<K extends keyof SensorDraft>(key: K, value: SensorDraft[K]) {
    onChange({ ...draft, [key]: value });
  }

  function handleMetricTypeChange(metricType: MetricType) {
    onChange({ ...draft, metricType, unit: METRIC_TYPE_DEFAULT_UNITS[metricType] });
  }

  return (
    <div className="rounded-lg border border-border bg-bg-main/40 p-3">
      <div className="mb-3 flex items-center justify-between">
        <input
          value={draft.name}
          onChange={(e) => update("name", e.target.value)}
          placeholder="Sensor name (e.g. Cabin Temperature)"
          className={inputClassName}
        />
        <button
          type="button"
          onClick={onRemove}
          className="ml-2 shrink-0 rounded-lg p-2 text-text-secondary transition-colors hover:bg-critical/10 hover:text-critical"
          aria-label="Remove sensor"
        >
          <Trash2 size={16} />
        </button>
      </div>

      <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
        <DropdownSelect
          value={draft.metricType}
          onValueChange={(value) => handleMetricTypeChange(value as MetricType)}
          className="w-full"
          ariaLabel="Metric type"
          options={METRIC_TYPE_OPTIONS.map((option) => ({ value: option.value, label: option.label }))} />

        <input
          value={draft.unit}
          onChange={(e) => update("unit", e.target.value)}
          placeholder="Unit"
          className={inputClassName}
          aria-label="Unit"
        />

        <DropdownSelect
          value={draft.dataType}
          onValueChange={(value) => update("dataType", value as SensorDataType)}
          className="w-full"
          ariaLabel="Data type"
          options={[
            { value: "NUMERIC", label: "Numeric" },
            { value: "INTEGER", label: "Integer" },
            { value: "BOOLEAN", label: "Boolean" },
          ]} />

        <div />

        <input
          value={draft.minimumValue}
          onChange={(e) => update("minimumValue", e.target.value)}
          placeholder="Min value"
          type="number"
          className={inputClassName}
          aria-label="Minimum value"
        />
        <input
          value={draft.maximumValue}
          onChange={(e) => update("maximumValue", e.target.value)}
          placeholder="Max value"
          type="number"
          className={inputClassName}
          aria-label="Maximum value"
        />
        <input
          value={draft.warningThreshold}
          onChange={(e) => update("warningThreshold", e.target.value)}
          placeholder="Warning threshold"
          type="number"
          className={inputClassName}
          aria-label="Warning threshold"
        />
        <input
          value={draft.criticalThreshold}
          onChange={(e) => update("criticalThreshold", e.target.value)}
          placeholder="Critical threshold"
          type="number"
          className={inputClassName}
          aria-label="Critical threshold"
        />
      </div>
    </div>
  );
}
