"use client";

import type { RefObject } from "react";
import { ExternalLink, MapPin } from "lucide-react";
import {
  Map as SimmenMap,
  MapControls,
  MapMarker,
  MarkerContent,
  MarkerPopup,
  type MapRef,
} from "@/components/ui/map";
import type { ShowroomLocation } from "@/data/showrooms";
import { cn } from "@/lib/utils";

interface ShowroomMapPanelProps {
  mapInstanceRef: RefObject<MapRef | null>;
  mapTheme: "light" | "dark";
  activeShowroom: ShowroomLocation;
  filtered: ShowroomLocation[];
  zoom: number;
  onSelectShowroom: (loc: ShowroomLocation) => void;
}

export function ShowroomMapPanel({
  mapInstanceRef,
  mapTheme,
  activeShowroom,
  filtered,
  zoom,
  onSelectShowroom,
}: ShowroomMapPanelProps) {
  return (
    <div className="relative h-[420px] w-full sm:h-[540px]">
      <SimmenMap
        ref={mapInstanceRef}
        theme={mapTheme}
        center={[activeShowroom.longitude, activeShowroom.latitude]}
        zoom={zoom}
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
              onClick={() => onSelectShowroom(loc)}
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
                  <p className="text-xs text-[var(--sm-muted)]">{loc.address}</p>
                  <p className="text-[11px] text-[var(--sm-gold)]">{loc.hours}</p>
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
  );
}
