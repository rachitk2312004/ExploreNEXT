"use client";

import { Label } from "@/components/ui/label";
import { FieldError } from "@/components/auth/field-error";
import { INDIAN_STATES, getCitiesForState } from "@/lib/constants/india-locations";
import { cn } from "@/lib/utils";

export const selectFieldClassName =
  "input-glow block h-11 w-full cursor-pointer appearance-auto rounded-xl border border-white/10 bg-white/5 px-4 py-2 text-sm text-text-primary backdrop-blur-sm transition-all duration-300 focus-visible:border-cyan-400/40 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-cyan-400/20";

export type IndiaLocationValue = {
  state: string;
  city: string;
};

type IndiaLocationFieldsProps = {
  state: string;
  city: string;
  onChange: (value: IndiaLocationValue) => void;
  stateError?: string;
  cityError?: string;
  className?: string;
  stateLabel?: string;
  cityLabel?: string;
};

export function IndiaLocationFields({
  state,
  city,
  onChange,
  stateError,
  cityError,
  className,
  stateLabel = "State",
  cityLabel = "City",
}: IndiaLocationFieldsProps) {
  const cities = getCitiesForState(state);

  const handleStateChange = (nextState: string) => {
    const nextCities = getCitiesForState(nextState);
    const nextCity = nextCities.includes(city) ? city : "";
    onChange({ state: nextState, city: nextCity });
  };

  const handleCityChange = (nextCity: string) => {
    onChange({ state, city: nextCity });
  };

  return (
    <div className={cn("grid gap-4 sm:grid-cols-2", className)}>
      <div className="space-y-2">
        <Label htmlFor="india-state">{stateLabel}</Label>
        <select
          id="india-state"
          className={selectFieldClassName}
          value={state}
          onChange={(e) => handleStateChange(e.target.value)}
        >
          <option value="">Select state</option>
          {INDIAN_STATES.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </select>
        <FieldError message={stateError} />
      </div>
      <div className="space-y-2">
        <Label htmlFor="india-city">{cityLabel}</Label>
        <select
          id="india-city"
          className={selectFieldClassName}
          value={city}
          onChange={(e) => handleCityChange(e.target.value)}
          disabled={!state}
        >
          <option value="">{state ? "Select city" : "Select state first"}</option>
          {cities.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </select>
        <FieldError message={cityError} />
      </div>
    </div>
  );
}
