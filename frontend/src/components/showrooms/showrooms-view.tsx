"use client";

import { useRef, useState } from "react";
import { useTheme } from "next-themes";
import { Clock, ExternalLink, MapPin, Navigation, Phone, Sparkles } from "lucide-react";
import {
  Map as SimmenMap,
  MapControls,
  MapMarker,
  MarkerContent,
  MarkerPopup,
  type MapRef,
} from "@/components/ui/map";
import { SIMMEN_SHOWROOMS, type ShowroomLocation } from "@/data/showrooms";
import { useMounted } from "@/lib/use-mounted";
import { cn } from "@/lib/utils";

const CITIES: Array<"Tất cả" | ShowroomLocation["city"]> = [
  "Tất cả",
  "Huế",
  "Hà Nội",
  "TP.HCM",
  "Đà Nẵng",
];

function supportsWebGL(): boolean {
  if (typeof window === "undefined") return false;
  try {
    const canvas = document.createElement("canvas");
    return Boolean(
      window.WebGLRenderingContext &&
        (canvas.getContext("webgl") || canvas.getContext("experimental-webgl"))
    );
  } catch {
    return false;
  }
}

export function ShowroomsView() {
  const mounted = useMounted();
  const { resolvedTheme } = useTheme();
  const mapRef = useRef<MapRef | null>(null);
  const [cityFilter, setCityFilter] =
    useState<(typeof CITIES)[number]>("Tất cả");
  const [selectedId, setSelectedId] = useState<string>(SIMMEN_SHOWROOMS[0].id);
  const webglSupported = mounted ? supportsWebGL() : false;

  const filtered =
    cityFilter === "Tất cả"
      ? SIMMEN_SHOWROOMS
      : SIMMEN_SHOWROOMS.filter((s) => s.city === cityFilter);

  const activeShowroom =
    filtered.find((s) => s.id === selectedId) ||
    filtered[0] ||
    SIMMEN_SHOWROOMS[0];

  const handleSelectShowroom = (loc: ShowroomLocation) => {
    setSelectedId(loc.id);
    if (mapRef.current) {
      mapRef.current.flyTo({
        center: [loc.longitude, loc.latitude],
        zoom: 14,
        duration: 850,
      });
    }
  };

  const handleCitySelect = (city: (typeof CITIES)[number]) => {
    setCityFilter(city);
    const list =
      city === "Tất cả"
        ? SIMMEN_SHOWROOMS
        : SIMMEN_SHOWROOMS.filter((s) => s.city === city);
    if (list[0]) {
      setSelectedId(list[0].id);
      if (mapRef.current) {
        if (city === "Tất cả") {
          mapRef.current.flyTo({
            center: [106.8, 16.0],
            zoom: 5.1,
            duration: 900,
          });
        } else {
          mapRef.current.flyTo({
            center: [list[0].longitude, list[0].latitude],
            zoom: 13.5,
            duration: 850,
          });
        }
      }
    }
  };

  const mapTheme = mounted && resolvedTheme === "dark" ? "dark" : "light";

  return (
    <div className="space-y-8">
      {/* City filter tabs */}
      <div className="flex flex-wrap items-center gap-2">
        {CITIES.map((city) => {
          const active = cityFilter === city;
          return (
            <button
              key={city}
              type="button"
              onClick={() => handleCitySelect(city)}
              data-testid={`showroom-city-${city}`}
              className={cn(
                "rounded-full border px-4 py-1.5 text-xs font-medium transition-colors",
                active
                  ? "border-[var(--sm-gold)] bg-[var(--sm-obsidian)] text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                  : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground hover:border-[var(--sm-gold)]"
              )}
            >
              {city}
            </button>
          );
        })}
      </div>

      <div className="grid gap-6 lg:grid-cols-12">
        {/* Left store list */}
        <div className="space-y-3.5 lg:col-span-5">
          {filtered.map((loc) => {
            const active = activeShowroom.id === loc.id;
            return (
              <article
                key={loc.id}
                data-testid={`showroom-card-${loc.id}`}
                onClick={() => handleSelectShowroom(loc)}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => {
                  if (e.key === "Enter" || e.key === " ") {
                    e.preventDefault();
                    handleSelectShowroom(loc);
                  }
                }}
                className={cn(
                  "cursor-pointer rounded-2xl border p-5 transition-all",
                  active
                    ? "border-[var(--sm-gold)] bg-[var(--sm-gold-soft)]/55 shadow-sm"
                    : "border-[var(--sm-border)] bg-[var(--sm-surface)] hover:border-[var(--sm-gold)]/55"
                )}
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <span className="inline-flex items-center gap-1 rounded-full border border-[var(--sm-gold)]/40 bg-[var(--sm-surface)] px-2.5 py-0.5 text-[10px] font-semibold tracking-wider text-[var(--sm-gold)] uppercase">
                      {loc.badge}
                    </span>
                    <h2 className="font-heading mt-2 text-lg font-semibold text-foreground">
                      {loc.name}
                    </h2>
                  </div>
                  <span className="text-xs font-medium text-[var(--sm-muted)]">
                    {loc.city}
                  </span>
                </div>

                <div className="mt-3 space-y-1.5 text-xs text-[var(--sm-muted)]">
                  <p className="flex items-start gap-2 text-foreground">
                    <MapPin className="mt-0.5 size-3.5 shrink-0 text-[var(--sm-gold)]" />
                    <span>{loc.address}</span>
                  </p>
                  <p className="flex items-center gap-2">
                    <Clock className="size-3.5 shrink-0 text-[var(--sm-gold)]" />
                    <span>{loc.hours}</span>
                  </p>
                  <p className="flex items-center gap-2">
                    <Phone className="size-3.5 shrink-0 text-[var(--sm-gold)]" />
                    <span>{loc.phone}</span>
                  </p>
                </div>

                <div className="mt-3 flex flex-wrap gap-1.5">
                  {loc.services.map((srv) => (
                    <span
                      key={srv}
                      className="rounded-full border border-[var(--sm-border)] bg-background/70 px-2.5 py-0.5 text-[10px] text-[var(--sm-muted)]"
                    >
                      {srv}
                    </span>
                  ))}
                </div>

                <div className="mt-4 flex items-center justify-between border-t border-[var(--sm-border)] pt-3">
                  <span className="inline-flex items-center gap-1 text-[11px] font-medium text-[var(--sm-gold)]">
                    <Navigation className="size-3" />
                    <span>Xem vị trí trên bản đồ</span>
                  </span>
                  <a
                    href={loc.directionsUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    onClick={(e) => e.stopPropagation()}
                    className="inline-flex items-center gap-1 text-xs font-semibold text-foreground hover:text-[var(--sm-gold)]"
                  >
                    <span>Chỉ đường</span>
                    <ExternalLink className="size-3" />
                  </a>
                </div>
              </article>
            );
          })}
        </div>

        {/* Right Interactive mapcn */}
        <div className="lg:col-span-7">
          <div className="sticky top-24 overflow-hidden rounded-2xl border border-[var(--sm-border)] bg-[var(--sm-surface)]">
            {mounted && webglSupported ? (
              <div className="relative h-[420px] w-full sm:h-[540px]">
                <SimmenMap
                  ref={mapRef}
                  theme={mapTheme}
                  center={[activeShowroom.longitude, activeShowroom.latitude]}
                  zoom={cityFilter === "Tất cả" ? 5.2 : 13.5}
                  className="h-full w-full"
                >
                  <MapControls position="top-right" showZoom showCompass />

                  {filtered.map((loc) => {
                    const isSelected = loc.id === activeShowroom.id;
                    return (
                      <MapMarker
                        key={loc.id}
                        longitude={loc.longitude}
                        latitude={loc.latitude}
                        onClick={() => handleSelectShowroom(loc)}
                      >
                        <MarkerContent>
                          <div
                            className={cn(
                              "flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[11px] font-semibold shadow-md transition-transform",
                              isSelected
                                ? "scale-110 border-[var(--sm-gold)] bg-[var(--sm-obsidian)] text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                                : "border-[var(--sm-border)] bg-[var(--sm-surface)] text-foreground"
                            )}
                          >
                            <MapPin className="size-3" />
                            <span>{loc.city}</span>
                          </div>
                        </MarkerContent>

                        <MarkerPopup closeButton>
                          <div className="min-w-56 space-y-2 rounded-xl border border-[var(--sm-border)] bg-[var(--sm-surface)] p-3.5 text-foreground shadow-lg">
                            <p className="font-heading text-sm font-semibold">
                              {loc.name}
                            </p>
                            <p className="text-xs text-[var(--sm-muted)]">
                              {loc.address}
                            </p>
                            <p className="text-[11px] text-[var(--sm-gold)]">
                              {loc.hours}
                            </p>
                            <a
                              href={loc.directionsUrl}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="inline-flex items-center gap-1 text-xs font-semibold text-foreground underline underline-offset-4 hover:text-[var(--sm-gold)]"
                            >
                              <span>Mở Google Maps</span>
                              <ExternalLink className="size-3" />
                            </a>
                          </div>
                        </MarkerPopup>
                      </MapMarker>
                    );
                  })}
                </SimmenMap>
              </div>
            ) : (
              <div className="flex h-[360px] flex-col items-center justify-center p-8 text-center">
                <div className="mb-4 flex size-14 items-center justify-center rounded-full bg-[var(--sm-gold-soft)] text-[var(--sm-gold)]">
                  <Sparkles className="size-6" />
                </div>
                <h3 className="font-heading text-xl font-semibold text-foreground">
                  {activeShowroom.name}
                </h3>
                <p className="mt-2 max-w-md text-sm text-[var(--sm-muted)]">
                  {activeShowroom.address} — {activeShowroom.hours}
                </p>
                <a
                  href={activeShowroom.directionsUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="mt-5 inline-flex items-center gap-2 rounded-full bg-[var(--sm-obsidian)] px-5 py-2.5 text-xs font-medium text-[#faf9f6] dark:bg-[var(--sm-gold)] dark:text-[#0b0d11]"
                >
                  <span>Mở chỉ đường Google Maps</span>
                  <ExternalLink className="size-3.5" />
                </a>
              </div>
            )}

            {/* Active showroom footer bar */}
            <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[var(--sm-border)] bg-[var(--sm-surface)] px-5 py-3.5 text-xs">
              <div>
                <p className="font-semibold text-foreground">
                  Đang xem: {activeShowroom.name}
                </p>
                <p className="text-[var(--sm-muted)]">
                  {activeShowroom.address}
                </p>
              </div>
              <a
                href={activeShowroom.directionsUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-full border border-[var(--sm-gold)] px-3.5 py-1.5 font-medium text-foreground transition-colors hover:bg-[var(--sm-gold-soft)]"
              >
                <Navigation className="size-3.5 text-[var(--sm-gold)]" />
                <span>Chỉ đường ngay</span>
              </a>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
