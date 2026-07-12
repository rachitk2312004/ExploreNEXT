"use client";

import { useState, useMemo } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { motion, AnimatePresence } from "framer-motion";
import { IndiaLocationFields } from "@/components/forms/india-location-fields";
import { WizardProgress } from "@/components/trips/wizard-progress";
import { BudgetPiePreview } from "@/components/trips/budget-pie-preview";
import { TransportGrid } from "@/components/trips/transport-grid";
import { AiGenerationLoader } from "@/components/trips/ai-generation-loader";
import { TripPlacePicker } from "@/components/trips/trip-place-picker";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Button } from "@/components/ui/button";
import { FieldError } from "@/components/auth/field-error";
import { BUDGET_STYLE_OPTIONS } from "@/lib/constants/trip-transport";
import { PREFERENCE_OPTIONS } from "@/lib/api/trips";
import {
  createTrip,
  addMember,
  uploadMemberIdProof,
  saveTransport,
  generateItinerary,
  listTrips,
  listSavedMembers,
  type TransportType,
  type BudgetType,
  type IdProofType,
} from "@/lib/api/trips";
import { getCategories } from "@/lib/api/places";
import { tripDurationLabel, formatInr } from "@/lib/trips/format";
import { useAuthStore } from "@/store/auth-store";
import { isPremiumUser } from "@/lib/premium";
import { FREE_SAVED_TRIPS_LIMIT } from "@/lib/constants/subscription";
import { PremiumUpgradeModal } from "@/components/subscription/premium-upgrade-modal";
import { Minus, Plus, ChevronDown, Upload, Sparkles, Users, History, UserPlus, CheckCircle2, Users2, User, Lock, Map } from "lucide-react";
import type { SavedMember } from "@/lib/api/trips";
import { cn } from "@/lib/utils";
import { ensureAccessToken } from "@/lib/api/session";
import axios from "axios";

interface MemberDraft {
  tempId: string;
  fullName: string;
  age: string;
  idProofType: IdProofType;
  idNumber: string;
  file?: File;
  serverId?: string;
  expanded: boolean;
}

const slide = {
  initial: { opacity: 0, x: 40 },
  animate: { opacity: 1, x: 0 },
  exit: { opacity: 0, x: -40 },
};

type TripMode = "manual" | "ai";

export default function TripPlannerPage() {
  const router = useRouter();
  const user = useAuthStore((s) => s.user);
  const { isAuthenticated } = useAuthStore();
  const premium = isPremiumUser(user);
  const [mode, setMode] = useState<TripMode>(premium ? "ai" : "manual");
  const [upgradeOpen, setUpgradeOpen] = useState(false);
  const [manualTitle, setManualTitle] = useState("");
  const [manualSaving, setManualSaving] = useState(false);
  const [step, setStep] = useState(0);
  const [tripId, setTripId] = useState<string | null>(null);
  const [generating, setGenerating] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});

  const [city, setCity] = useState("Manali");
  const [state, setState] = useState("Himachal Pradesh");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [memberCount, setMemberCount] = useState(2);
  const [members, setMembers] = useState<MemberDraft[]>([
    { tempId: "1", fullName: "", age: "", idProofType: "AADHAAR", idNumber: "", expanded: true },
    { tempId: "2", fullName: "", age: "", idProofType: "AADHAAR", idNumber: "", expanded: false },
  ]);
  const [budget, setBudget] = useState("15000");
  const [budgetMode, setBudgetMode] = useState<"total" | "per-person">("total");
  const [budgetType, setBudgetType] = useState<BudgetType>("MEDIUM");
  const [prefs, setPrefs] = useState<string[]>(["treks", "snow-activities"]);
  const [transports, setTransports] = useState<TransportType[]>(["CAR_RENTAL"]);
  const [selectedPlaceIds, setSelectedPlaceIds] = useState<string[]>([]);

  const durationLabel = useMemo(
    () => tripDurationLabel(startDate, endDate),
    [startDate, endDate]
  );

  const { data: history } = useQuery({
    queryKey: ["trips"],
    queryFn: () => listTrips(),
    enabled: isAuthenticated,
    retry: false,         // don't hammer the server on 403
    throwOnError: false,  // silently degrade — history section just won't show
  });

  const { data: savedMembers } = useQuery({
    queryKey: ["saved-members"],
    queryFn: () => listSavedMembers(),
    enabled: isAuthenticated && step === 2,
    retry: false,
    throwOnError: false,
  });

  // Fetch categories available for the chosen city so we can filter interests
  const { data: cityCategories, isLoading: loadingCategories } = useQuery({
    queryKey: ["categories", city],
    queryFn: () => getCategories(city),
    enabled: step === 3 && !!city,
    staleTime: 5 * 60 * 1000,
  });

  // Derive the total budget regardless of mode
  const totalBudget = useMemo(() => {
    const raw = parseFloat(budget) || 0;
    return budgetMode === "per-person" ? raw * memberCount : raw;
  }, [budget, budgetMode, memberCount]);

  // Filter PREFERENCE_OPTIONS to only those present in the city's categories.
  // Falls back to showing all if the API returned nothing.
  const availablePrefs = useMemo(() => {
    const cats = cityCategories?.data;
    if (!cats || cats.length === 0) return PREFERENCE_OPTIONS;
    const citySlugs = new Set(cats.map((c) => c.slug.toLowerCase()));
    return PREFERENCE_OPTIONS.filter((p) => {
      const prefSlug = p.slug.toLowerCase();
      // exact match first
      if (citySlugs.has(prefSlug)) return true;
      // partial: city slug contains pref word or vice-versa
      return [...citySlugs].some(
        (cs) => cs.includes(prefSlug.split("-")[0]) || prefSlug.includes(cs.split("-")[0])
      );
    });
  }, [cityCategories]);

  const tripCount = history?.data?.content?.length ?? 0;
  const atFreeLimit = !premium && tripCount >= FREE_SAVED_TRIPS_LIMIT;

  const switchMode = (next: TripMode) => {
    if (next === "ai" && !premium) {
      setUpgradeOpen(true);
      return;
    }
    setMode(next);
    setErrors({});
  };

  const createManualTrip = async () => {
    const e: Record<string, string> = {};
    if (!state) e.state = "Select a state";
    if (!city) e.city = "Select a city";
    if (!startDate || !endDate) e.dates = "Select start and end dates";
    setErrors(e);
    if (Object.keys(e).length > 0) return;

    setManualSaving(true);
    setErrors({});
    try {
      const res = await createTrip({
        title: manualTitle.trim() || `${city} trip`,
        destinationCity: city,
        destinationState: state,
        destinationCountry: "India",
        startDate,
        endDate,
        budgetAmount: totalBudget > 0 ? totalBudget : undefined,
        budgetType: budgetType,
        memberCount,
      });
      const id = res.data?.id;
      if (id) router.push(`/trips/${id}`);
      else setErrors({ form: "Trip created but could not open it." });
    } catch (err) {
      const apiMsg =
        axios.isAxiosError(err) &&
        typeof err.response?.data === "object" &&
        err.response.data !== null &&
        "message" in err.response.data
          ? String((err.response.data as { message?: string }).message)
          : "";
      setErrors({ form: apiMsg || "Could not create trip. You may have reached the Free plan limit (3 trips)." });
    } finally {
      setManualSaving(false);
    }
  };

  if (!isAuthenticated) {
    return (
      <div className="flex min-h-[50vh] flex-col items-center justify-center text-center">
        <p className="text-primary">Log in to plan your smart trip.</p>
        <Link href="/login?redirect=/trips">
          <Button className="mt-4">Log in</Button>
        </Link>
      </div>
    );
  }

  const validate = (): boolean => {
    const e: Record<string, string> = {};
    if (step === 0) {
      if (!state) e.state = "Select a state";
      if (!city) e.city = "Select a city";
      if (!startDate || !endDate) e.dates = "Select start and end dates";
    }
    if (step === 2) {
      if (members.every((m) => !m.fullName.trim())) e.members = "Add at least one traveler";
    }
    if (step === 3) {
      if (!budget || Number(budget) <= 0) e.budget = "Enter a valid budget";
    }
    if (step === 4 && transports.length === 0) e.transport = "Select at least one transport mode";
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const syncMemberSlots = (count: number) => {
    setMembers((prev) => {
      const next = [...prev];
      while (next.length < count) {
        next.push({
          tempId: String(Date.now() + next.length),
          fullName: "",
          age: "",
          idProofType: "AADHAAR",
          idNumber: "",
          expanded: false,
        });
      }
      return next.slice(0, count);
    });
    setMemberCount(count);
  };

  const addFromSaved = (saved: SavedMember) => {
    setMembers((prev) => {
      const empty = prev.findIndex((m) => !m.fullName.trim());
      const draft: MemberDraft = {
        tempId: String(Date.now()),
        fullName: saved.fullName,
        age: saved.age != null ? String(saved.age) : "",
        idProofType: saved.idProofType ?? "AADHAAR",
        idNumber: saved.idNumber ?? "",
        expanded: false,
      };
      if (empty >= 0) {
        const copy = [...prev];
        copy[empty] = { ...draft, tempId: copy[empty].tempId, expanded: true };
        // Auto-expand to confirm the fill
        return copy;
      }
      // All slots filled — expand member count and append
      const newCount = prev.length + 1;
      setMemberCount(newCount);
      return [...prev, { ...draft, expanded: true }];
    });
  };

  const next = async () => {
    if (!validate()) return;
    setErrors({});

    if (step === 5) {
      setGenerating(true);
      setErrors({});
      try {
        const token = await ensureAccessToken(120);
        if (!token) {
          setErrors({
            form: "Your session expired. Please log in again, then retry Generate My Trip.",
          });
          setGenerating(false);
          return;
        }

        let id = tripId;
        if (!id) {
          const res = await createTrip({
            title: `${city} adventure`,
            destinationCity: city,
            destinationState: state,
            destinationCountry: "India",
            startDate,
            endDate,
            budgetAmount: totalBudget,
            budgetType,
            memberCount,
            preferenceSlugs: prefs,
          });
          id = res.data!.id;
          setTripId(id);
        }

        const filledMembers = members.filter((x) => x.fullName.trim());
        for (const m of filledMembers) {
          const ageNum = parseInt(m.age, 10);
          const added = await addMember(id!, {
            fullName: m.fullName,
            age: Number.isFinite(ageNum) && ageNum > 0 && ageNum < 120 ? ageNum : undefined,
            idProofType: m.idProofType,
            idNumber: m.idNumber || undefined,
          });
          const mid = added.data?.id;
          if (mid && m.file) {
            try {
              await uploadMemberIdProof(id!, mid, m.file);
            } catch {
              // optional — can upload later from trip detail
            }
          }
        }

        const primary = transports[0] ?? "CAR_RENTAL";
        try {
          await saveTransport(id!, {
            transportType: primary,
            preferred: true,
            estimatedCost: totalBudget * 0.28,
          });
        } catch {
          // optional preference
        }

        await generateItinerary(id!, {
          selectedPlaceIds: selectedPlaceIds.length > 0 ? selectedPlaceIds : undefined,
          searchRadiusKm: 100,
        });
        router.push(`/trips/${id}`);
      } catch (err) {
        const status = axios.isAxiosError(err) ? err.response?.status : undefined;
        const apiMsg =
          axios.isAxiosError(err) &&
          typeof err.response?.data === "object" &&
          err.response.data !== null &&
          "message" in err.response.data
            ? String((err.response.data as { message?: string }).message)
            : "";
        const msg = err instanceof Error ? err.message : "";

        if (status === 401 || apiMsg === "Authentication required") {
          setErrors({
            form: "Session could not be verified by the trip service. Log out and log in again, then restart trip-service with the same JWT_SECRET as auth-service (see README).",
          });
        } else if (msg.includes("date") || msg.includes("Date") || apiMsg.toLowerCase().includes("date")) {
          setErrors({ form: "Invalid dates — end date must be on or after start date." });
        } else if (apiMsg) {
          setErrors({ form: apiMsg });
        } else {
          setErrors({ form: "Trip generation failed. Please check your details and try again." });
        }
        setGenerating(false);
      }
      return;
    }

    if (step === 0 && !tripId) {
      try {
        const res = await createTrip({
          title: `${city} adventure`,
          destinationCity: city,
          destinationState: state,
          destinationCountry: "India",
          startDate,
          endDate,
          budgetAmount: totalBudget || 15000,
          budgetType,
          memberCount,
          preferenceSlugs: prefs,
        });
        setTripId(res.data!.id);
      } catch {
        setErrors({ form: "Could not save trip draft" });
        return;
      }
    }

    setStep((s) => s + 1);
  };

  return (
    <div className="flex flex-col">
      <AiGenerationLoader active={generating} />

      <div className="border-b border-border bg-surface/80 backdrop-blur-md">
        <div className="mx-auto flex max-w-3xl flex-col gap-3 px-4 py-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h1 className="font-display text-2xl font-semibold text-primary sm:text-3xl">Trips</h1>
            <p className="text-sm text-text-secondary">
              {premium
                ? "Create manual trips or use the smart trip planner for guided itineraries."
                : `Manual trips (${tripCount}/${FREE_SAVED_TRIPS_LIMIT} on Free)`}
            </p>
          </div>
          <div className="flex rounded-xl border border-border bg-background p-1">
            <button
              type="button"
              onClick={() => switchMode("manual")}
              className={cn(
                "flex items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium transition",
                mode === "manual" ? "bg-surface text-primary shadow-sm" : "text-text-secondary hover:text-primary"
              )}
            >
              <Map className="h-4 w-4" /> Manual
            </button>
            <button
              type="button"
              onClick={() => switchMode("ai")}
              className={cn(
                "flex items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium transition",
                mode === "ai" ? "bg-surface text-primary shadow-sm" : "text-text-secondary hover:text-primary"
              )}
            >
              <Sparkles className="h-4 w-4" />
              Smart planner
              {!premium && <Lock className="h-3.5 w-3.5 text-accent" />}
            </button>
          </div>
        </div>
      </div>

      {mode === "manual" ? (
        <div className="mx-auto flex w-full max-w-3xl flex-1 flex-col px-4 py-8">
          <div className="card-tactile space-y-5 p-6">
            <div>
              <h2 className="font-display text-lg font-semibold text-primary">Create a manual trip</h2>
              <p className="mt-1 text-sm text-text-secondary">
                Set destination and dates now. Add places, members, and details from your trip page later.
              </p>
            </div>
            <div>
              <Label htmlFor="trip-title">Trip name (optional)</Label>
              <Input
                id="trip-title"
                className="mt-1"
                placeholder={`e.g. ${city || "Weekend"} getaway`}
                value={manualTitle}
                onChange={(e) => setManualTitle(e.target.value)}
              />
            </div>
            <IndiaLocationFields
              state={state}
              city={city}
              onChange={({ state, city }) => {
                setState(state);
                setCity(city);
              }}
              stateError={errors.state}
              cityError={errors.city}
              cityLabel="City"
              stateLabel="State"
            />
            <div className="grid grid-cols-2 gap-4">
              <div>
                <Label>Start date</Label>
                <Input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
              </div>
              <div>
                <Label>End date</Label>
                <Input type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
              </div>
            </div>
            {durationLabel && (
              <p className="rounded-[12px] bg-primary/8 px-4 py-3 text-sm font-medium text-primary">{durationLabel}</p>
            )}
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <Label>Travelers</Label>
                <div className="mt-1 flex items-center gap-2 rounded-[12px] border border-border bg-surface px-2">
                  <button type="button" onClick={() => syncMemberSlots(Math.max(1, memberCount - 1))}>
                    <Minus className="h-4 w-4" />
                  </button>
                  <span className="font-mono-data w-8 text-center text-sm">{memberCount}</span>
                  <button type="button" onClick={() => syncMemberSlots(memberCount + 1)}>
                    <Plus className="h-4 w-4" />
                  </button>
                </div>
              </div>
              <div>
                <Label>Estimated budget (optional)</Label>
                <Input
                  type="number"
                  value={budget}
                  onChange={(e) => setBudget(e.target.value)}
                  placeholder="15000"
                />
              </div>
            </div>
            <FieldError message={errors.dates || errors.form} />
            {atFreeLimit ? (
              <p className="text-sm text-text-secondary">
                You&apos;ve reached the Free plan limit of {FREE_SAVED_TRIPS_LIMIT} saved trips.{" "}
                <button type="button" className="font-medium text-accent hover:underline" onClick={() => setUpgradeOpen(true)}>
                  Upgrade to Premium
                </button>{" "}
                for unlimited trips and AI planning.
              </p>
            ) : (
              <Button className="w-full" size="lg" disabled={manualSaving} onClick={createManualTrip}>
                {manualSaving ? "Creating…" : "Create trip"}
              </Button>
            )}
          </div>

          {history?.data?.content && history.data.content.length > 0 && (
            <div className="mt-8 border-t border-border pt-8">
              <h2 className="font-display text-lg font-semibold text-primary">Your trips</h2>
              <ul className="mt-4 space-y-2">
                {history.data.content.map((t) => (
                  <li key={t.id}>
                    <Link href={`/trips/${t.id}`} className="card-tactile block p-4 hover:border-accent/40">
                      {t.title || t.destinationCity} · {t.startDate} — {t.status}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      ) : (
        <>
      <WizardProgress step={step} />

      <div className="mx-auto flex w-full max-w-3xl flex-1 flex-col px-4 py-8">
        <div className="mb-6 flex items-center gap-3">
          <Sparkles className="h-8 w-8 text-accent" />
          <div>
            <h2 className="font-display text-2xl font-semibold text-primary sm:text-3xl">
              AI Trip Planner
            </h2>
            <p className="text-sm text-text-secondary">Premium · AI itineraries · Budget · Routes</p>
          </div>
        </div>

        <AnimatePresence mode="wait">
          {step === 0 && (
            <motion.div key="s0" {...slide} className="card-tactile space-y-5 p-6">
              <Label>Destination</Label>
              <IndiaLocationFields
                state={state}
                city={city}
                onChange={({ state, city }) => {
                  setState(state);
                  setCity(city);
                }}
                stateError={errors.state}
                cityError={errors.city}
                cityLabel="City"
                stateLabel="State"
              />
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <Label>Start date</Label>
                  <Input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} />
                </div>
                <div>
                  <Label>End date</Label>
                  <Input type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} />
                </div>
              </div>
              {durationLabel && (
                <p className="rounded-[12px] bg-primary/8 px-4 py-3 text-sm font-medium text-primary">
                  {durationLabel}
                </p>
              )}
              <FieldError message={errors.dates} />
            </motion.div>
          )}

          {step === 1 && city && startDate && endDate && (
            <motion.div key="s1-places" {...slide} className="card-tactile space-y-4 p-6">
              <div>
                <h2 className="font-display text-lg font-semibold text-primary">Places to visit</h2>
                <p className="mt-1 text-sm text-text-secondary">
                  Choose sites in {city} ({durationLabel}). Open any card for photos, videos & reviews.
                  Optional — skip to let AI suggest stops.
                </p>
              </div>
              <TripPlacePicker
                city={city}
                selectedIds={selectedPlaceIds}
                onSelectionChange={setSelectedPlaceIds}
              />
            </motion.div>
          )}

          {step === 2 && (
            <motion.div key="s2-members" {...slide} className="space-y-4">
              <div className="flex items-center justify-between">
                <Label className="flex items-center gap-2">
                  <Users className="h-4 w-4" /> Travel group
                </Label>
                <div className="flex items-center gap-2 rounded-[12px] border border-border bg-surface px-2">
                  <button type="button" onClick={() => syncMemberSlots(Math.max(1, memberCount - 1))}>
                    <Minus className="h-4 w-4" />
                  </button>
                  <span className="font-mono-data w-8 text-center text-sm">{memberCount}</span>
                  <button type="button" onClick={() => syncMemberSlots(memberCount + 1)}>
                    <Plus className="h-4 w-4" />
                  </button>
                </div>
              </div>

              {/* ── Previous trip members ─────────────────────── */}
              <div className="overflow-hidden rounded-2xl border border-white/8 bg-white/4">
                <div className="flex items-center gap-2 border-b border-white/8 px-4 py-3">
                  <History className="h-4 w-4 text-[#D4A853]" />
                  <span className="text-sm font-semibold text-white">Previous Trip Members</span>
                  <span className="ml-auto text-xs text-white/30">Click to auto-fill a slot</span>
                </div>

                {/* Loading */}
                {step === 2 && !savedMembers && (
                  <div className="flex items-center gap-2 px-4 py-4">
                    <div className="h-2 w-2 animate-pulse rounded-full bg-[#D4A853]" />
                    <span className="text-sm text-white/35">Loading previous members…</span>
                  </div>
                )}

                {/* Has members */}
                {savedMembers?.data && savedMembers.data.length > 0 && (
                  <div className="flex flex-wrap gap-2 p-4">
                    {savedMembers.data.map((s) => {
                      const alreadyAdded = members.some(
                        (m) => m.fullName.trim().toLowerCase() === s.fullName.trim().toLowerCase()
                      );
                      return (
                        <button
                          key={s.id}
                          type="button"
                          disabled={alreadyAdded}
                          onClick={() => addFromSaved(s)}
                          className={cn(
                            "flex items-center gap-2 rounded-xl border px-3 py-2 text-sm font-medium transition-all",
                            alreadyAdded
                              ? "cursor-not-allowed border-[#D4A853]/30 bg-[#D4A853]/10 text-[#D4A853]/60"
                              : "border-white/12 bg-white/6 text-white/80 hover:border-[#D4A853]/40 hover:bg-[#D4A853]/10 hover:text-white"
                          )}
                        >
                          {alreadyAdded ? (
                            <CheckCircle2 className="h-3.5 w-3.5 text-[#D4A853]" />
                          ) : (
                            <UserPlus className="h-3.5 w-3.5 text-white/40" />
                          )}
                          {s.fullName}
                          {s.idProofType && (
                            <span className="ml-1 rounded-full bg-white/8 px-1.5 py-0.5 text-[10px] text-white/40">
                              {s.idProofType === "AADHAAR" ? "Aadhaar" : "Passport"}
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>
                )}

                {/* Empty — no previous members */}
                {savedMembers?.data?.length === 0 && (
                  <div className="flex items-center gap-3 px-4 py-5">
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-white/6">
                      <History className="h-4 w-4 text-white/20" />
                    </div>
                    <div>
                      <p className="text-sm font-medium text-white/45">No previous trip members</p>
                      <p className="text-xs text-white/25">
                        Members you add on this trip will be saved for future trips.
                      </p>
                    </div>
                  </div>
                )}
              </div>

              {members.map((m, idx) => {
                const isFilled = !!m.fullName.trim();
                return (
                  <div
                    key={m.tempId}
                    className={cn(
                      "overflow-hidden rounded-2xl border transition-colors",
                      m.expanded
                        ? "border-[#D4A853]/25 bg-[#1C2340]/60"
                        : isFilled
                          ? "border-emerald-500/20 bg-emerald-500/5"
                          : "border-white/8 bg-white/4"
                    )}
                  >
                    <button
                      type="button"
                      className="flex w-full items-center justify-between p-4 text-left"
                      onClick={() =>
                        setMembers((prev) =>
                          prev.map((x) =>
                            x.tempId === m.tempId ? { ...x, expanded: !x.expanded } : x
                          )
                        )
                      }
                    >
                      <div className="flex items-center gap-3">
                        <div className={cn(
                          "flex h-7 w-7 shrink-0 items-center justify-center rounded-lg font-mono-data text-xs font-bold",
                          isFilled ? "bg-emerald-500/15 text-emerald-400" : "bg-[#D4A853]/12 text-[#D4A853]"
                        )}>
                          {idx + 1}
                        </div>
                        <div>
                          <span className="text-sm font-semibold text-white">
                            Traveler {idx + 1}
                          </span>
                          {m.fullName && (
                            <span className="ml-1.5 text-sm text-white/50">— {m.fullName}</span>
                          )}
                          {!m.fullName && (
                            <span className="ml-1.5 text-xs text-white/25">tap to fill details</span>
                          )}
                        </div>
                      </div>
                      <div className="flex items-center gap-2">
                        {isFilled && !m.expanded && (
                          <CheckCircle2 className="h-4 w-4 text-emerald-400" />
                        )}
                        <ChevronDown className={cn("h-4 w-4 text-white/30 transition-transform", m.expanded && "rotate-180")} />
                      </div>
                    </button>

                    {m.expanded && (
                      <div className="space-y-3 border-t border-white/8 p-4">
                        <Input
                          placeholder="Full name"
                          value={m.fullName}
                          onChange={(e) =>
                            setMembers((prev) =>
                              prev.map((x) =>
                                x.tempId === m.tempId ? { ...x, fullName: e.target.value } : x
                              )
                            )
                          }
                        />
                        <div className="grid grid-cols-3 gap-2">
                          <Input
                            type="number"
                            min={1}
                            max={99}
                            placeholder="Age"
                            value={m.age}
                            onChange={(e) =>
                              setMembers((prev) =>
                                prev.map((x) =>
                                  x.tempId === m.tempId ? { ...x, age: e.target.value } : x
                                )
                              )
                            }
                          />
                          <select
                            className="h-11 rounded-xl border border-white/10 bg-white/5 px-3 py-2 text-sm text-white"
                            value={m.idProofType}
                            onChange={(e) =>
                              setMembers((prev) =>
                                prev.map((x) =>
                                  x.tempId === m.tempId
                                    ? { ...x, idProofType: e.target.value as IdProofType }
                                    : x
                                )
                              )
                            }
                          >
                            <option value="AADHAAR">Aadhaar</option>
                            <option value="PASSPORT">Passport</option>
                          </select>
                          <Input
                            placeholder="ID number"
                            value={m.idNumber}
                            onChange={(e) =>
                              setMembers((prev) =>
                                prev.map((x) =>
                                  x.tempId === m.tempId ? { ...x, idNumber: e.target.value } : x
                                )
                              )
                            }
                          />
                        </div>
                        <p className="text-xs text-white/30">
                          Children 11 and under share a room with parents. Ages 12+ need their own bed
                          (triple rooms when needed).
                        </p>
                        <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-dashed border-white/12 p-3 text-sm text-white/45 transition hover:border-[#D4A853]/30 hover:text-white/60">
                          <Upload className="h-4 w-4 shrink-0" />
                          <span className="truncate">{m.file ? m.file.name : "Upload ID proof (optional)"}</span>
                          <input
                            type="file"
                            accept="image/*,.pdf"
                            className="hidden"
                            onChange={(e) => {
                              const f = e.target.files?.[0];
                              if (f)
                                setMembers((prev) =>
                                  prev.map((x) => (x.tempId === m.tempId ? { ...x, file: f } : x))
                                );
                            }}
                          />
                        </label>
                      </div>
                    )}
                  </div>
                );
              })}
              <FieldError message={errors.members} />
            </motion.div>
          )}

          {step === 3 && (
            <motion.div key="s3" {...slide} className="card-tactile space-y-6 p-6">

              {/* ── Budget entry ───────────────────────────────── */}
              <div className="space-y-3">
                {/* Mode toggle */}
                <div className="flex items-center justify-between">
                  <Label>Budget</Label>
                  <div className="flex items-center gap-1 rounded-xl border border-white/10 bg-white/5 p-1">
                    <button
                      type="button"
                      onClick={() => setBudgetMode("total")}
                      className={cn(
                        "flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all",
                        budgetMode === "total"
                          ? "bg-[#D4A853] text-[#0A0E1A] shadow"
                          : "text-white/50 hover:text-white/80"
                      )}
                    >
                      <Users2 className="h-3 w-3" />
                      Total
                    </button>
                    <button
                      type="button"
                      onClick={() => setBudgetMode("per-person")}
                      className={cn(
                        "flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-all",
                        budgetMode === "per-person"
                          ? "bg-[#D4A853] text-[#0A0E1A] shadow"
                          : "text-white/50 hover:text-white/80"
                      )}
                    >
                      <User className="h-3 w-3" />
                      Per person
                    </button>
                  </div>
                </div>

                {/* Input */}
                <Input
                  type="number"
                  className="text-2xl font-semibold"
                  value={budget}
                  onChange={(e) => setBudget(e.target.value)}
                  placeholder="Enter amount"
                />

                {/* Live summary */}
                <div className="overflow-hidden rounded-xl border border-white/8 bg-white/4">
                  {budgetMode === "per-person" ? (
                    <div className="flex items-center justify-between px-4 py-3">
                      <div className="space-y-0.5">
                        <p className="text-xs text-white/40">Per person</p>
                        <p className="font-mono-data font-semibold text-white">
                          {formatInr(parseFloat(budget) || 0)}
                        </p>
                      </div>
                      <div className="text-sm text-white/25">×{memberCount} members</div>
                      <div className="space-y-0.5 text-right">
                        <p className="text-xs text-white/40">Total budget</p>
                        <p className="font-mono-data font-semibold text-[#D4A853]">
                          {formatInr(totalBudget)}
                        </p>
                      </div>
                    </div>
                  ) : (
                    <div className="flex items-center justify-between px-4 py-3">
                      <div className="space-y-0.5">
                        <p className="text-xs text-white/40">Total for {memberCount} {memberCount === 1 ? "traveler" : "travelers"}</p>
                        <p className="font-mono-data font-semibold text-[#D4A853]">
                          {formatInr(totalBudget)}
                        </p>
                      </div>
                      {memberCount > 1 && (
                        <div className="space-y-0.5 text-right">
                          <p className="text-xs text-white/40">Per person</p>
                          <p className="font-mono-data text-sm text-white/60">
                            {formatInr(Math.round(totalBudget / memberCount))}
                          </p>
                        </div>
                      )}
                    </div>
                  )}
                </div>
                <FieldError message={errors.budget} />
              </div>

              <BudgetPiePreview totalBudget={totalBudget} />

              <div>
                <Label className="mb-2 block">Travel style</Label>
                <div className="grid gap-2 sm:grid-cols-3">
                  {BUDGET_STYLE_OPTIONS.map((b) => (
                    <button
                      key={b.value}
                      type="button"
                      onClick={() => setBudgetType(b.value)}
                      className={cn(
                        "rounded-[12px] border p-3 text-left",
                        budgetType === b.value
                          ? "border-accent bg-accent/10"
                          : "border-border"
                      )}
                    >
                      <p className="font-medium text-primary">{b.label}</p>
                      <p className="text-xs text-text-secondary">{b.desc}</p>
                    </button>
                  ))}
                </div>
              </div>

              {/* ── Interests (filtered by destination) ─────────── */}
              <div>
                <div className="mb-3 flex items-center justify-between">
                  <Label>Interests</Label>
                  {loadingCategories && (
                    <span className="flex items-center gap-1.5 text-xs text-white/30">
                      <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-[#D4A853]" />
                      Loading for {city}…
                    </span>
                  )}
                  {!loadingCategories && cityCategories?.data && cityCategories.data.length > 0 && (
                    <span className="rounded-full bg-[#D4A853]/12 px-2 py-0.5 text-[10px] font-semibold text-[#D4A853]">
                      Filtered for {city}
                    </span>
                  )}
                </div>

                {/* Skeleton while loading */}
                {loadingCategories && (
                  <div className="flex flex-wrap gap-2">
                    {[...Array(6)].map((_, i) => (
                      <div key={i} className="h-8 w-20 animate-pulse rounded-full bg-white/6" />
                    ))}
                  </div>
                )}

                {!loadingCategories && (
                  <>
                    {availablePrefs.length === 0 ? (
                      <p className="rounded-xl border border-white/8 px-4 py-3 text-sm text-white/35">
                        No activity categories found for {city}. Try selecting from the full list below.
                      </p>
                    ) : (
                      <div className="flex flex-wrap gap-2">
                        {availablePrefs.map((p) => (
                          <button
                            key={p.slug}
                            type="button"
                            onClick={() =>
                              setPrefs((prev) =>
                                prev.includes(p.slug)
                                  ? prev.filter((s) => s !== p.slug)
                                  : [...prev, p.slug]
                              )
                            }
                            className={cn(
                              "rounded-full border px-3 py-1.5 text-sm font-medium transition-all",
                              prefs.includes(p.slug)
                                ? "border-[#D4A853]/40 bg-[#D4A853]/15 text-[#D4A853]"
                                : "border-white/10 bg-white/5 text-white/60 hover:border-white/20 hover:text-white/80"
                            )}
                          >
                            {p.emoji} {p.label}
                          </button>
                        ))}
                      </div>
                    )}
                    {/* Show count hint if filtered */}
                    {cityCategories?.data && cityCategories.data.length > 0 &&
                      availablePrefs.length < PREFERENCE_OPTIONS.length && (
                      <p className="mt-2 text-xs text-white/25">
                        Showing {availablePrefs.length} of {PREFERENCE_OPTIONS.length} categories relevant to {city}.
                      </p>
                    )}
                  </>
                )}
              </div>
            </motion.div>
          )}

          {step === 4 && (
            <motion.div key="s4" {...slide} className="space-y-4">
              <p className="text-sm text-text-secondary">Select all modes you&apos;ll use (multi-select)</p>
              <TransportGrid selected={transports} onChange={setTransports} />
              <FieldError message={errors.transport} />
            </motion.div>
          )}

          {step === 5 && (
            <motion.div key="s5" {...slide} className="card-tactile space-y-4 p-6">
              <h2 className="font-display text-lg font-semibold text-primary">Review & generate</h2>
              <ul className="space-y-2 text-sm text-text-secondary">
                <li>
                  <strong className="text-primary">Destination:</strong> {city}, {state}
                </li>
                <li>
                  <strong className="text-primary">Dates:</strong> {startDate} → {endDate}
                </li>
                <li>
                  <strong className="text-primary">Travelers:</strong> {memberCount}
                </li>
                <li>
                  <strong className="text-primary">Budget:</strong>{" "}
                  {formatInr(totalBudget)} total
                  {budgetMode === "per-person" && ` (${formatInr(parseFloat(budget) || 0)}/person × ${memberCount})`}
                  {" "}· {budgetType}
                </li>
                <li>
                  <strong className="text-primary">Transport:</strong> {transports.join(", ")}
                </li>
                <li>
                  <strong className="text-primary">Selected sites:</strong>{" "}
                  {selectedPlaceIds.length > 0 ? `${selectedPlaceIds.length} places` : "AI will suggest"}
                </li>
              </ul>
              <Button
                size="lg"
                className="w-full animate-pulse gap-2"
                onClick={next}
                disabled={generating}
              >
                <Sparkles className="h-5 w-5" /> Generate My Trip ✦
              </Button>
              <FieldError message={errors.form} />
            </motion.div>
          )}
        </AnimatePresence>

        <div className="mt-8 flex justify-between pb-12">
          <Button variant="outline" disabled={step === 0 || generating} onClick={() => setStep((s) => s - 1)}>
            Back
          </Button>
          {step < 5 && (
            <Button onClick={next} disabled={generating}>
              Continue
            </Button>
          )}
        </div>

        {history?.data?.content && history.data.content.length > 0 && (
          <div className="mt-4 border-t border-border pt-8 pb-12">
            <h2 className="font-display text-lg font-semibold text-primary">Your trips</h2>
            <ul className="mt-4 space-y-2">
              {history.data.content.map((t) => (
                <li key={t.id}>
                  <Link
                    href={`/trips/${t.id}`}
                    className="card-tactile block p-4 hover:border-accent/40"
                  >
                    {t.destinationCity} · {t.startDate} — {t.status}
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        )}
      </div>
        </>
      )}

      <PremiumUpgradeModal
        open={upgradeOpen}
        onClose={() => setUpgradeOpen(false)}
        title="Unlock smart trip planner"
        description="Premium adds AI-assisted planning, day-by-day itineraries, budget breakdowns, inventory-ranked recommendations, and unlimited saved trips."
      />
    </div>
  );
}
