"use client";

import type * as MapLibreGL from "maplibre-gl";
import type { MarkerOptions, PopupOptions } from "maplibre-gl";
import "maplibre-gl/dist/maplibre-gl.css";
import {
  createContext,
  forwardRef,
  useCallback,
  useContext,
  useEffect,
  useImperativeHandle,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { createPortal } from "react-dom";
import { Loader2, Locate, Maximize, Minus, Plus, X } from "lucide-react";
import { cn } from "@/lib/utils";

type MapLibreModule = typeof MapLibreGL;
type Theme = "light" | "dark";
export type MapRef = MapLibreGL.Map;

export type MapViewport = {
  center: [number, number];
  zoom: number;
  bearing: number;
  pitch: number;
};

export type MapStyleOption = string | MapLibreGL.StyleSpecification;

const defaultStyles = {
  dark: "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json",
  light: "https://basemaps.cartocdn.com/gl/positron-gl-style/style.json",
};

let maplibrePromise: Promise<MapLibreModule> | null = null;

function loadMapLibre() {
  maplibrePromise ??= import("maplibre-gl")
    .then((lib) => {
      if (!lib.getWorkerUrl()) {
        lib.setWorkerUrl(
          `https://unpkg.com/maplibre-gl@${lib.getVersion()}/dist/maplibre-gl-worker.mjs`
        );
      }
      return lib;
    })
    .catch((error) => {
      maplibrePromise = null;
      throw error;
    });
  return maplibrePromise;
}

if (typeof window !== "undefined") {
  loadMapLibre().catch(() => {});
}

function useStableValue<T>(value: T): T {
  const key = useMemo(() => JSON.stringify(value) ?? "", [value]);
  // eslint-disable-next-line react-hooks/exhaustive-deps
  return useMemo(() => value, [key]);
}

function getDocumentTheme(): Theme | null {
  if (typeof document === "undefined") return null;
  const root = document.documentElement;
  if (root.classList.contains("dark")) return "dark";
  if (root.classList.contains("light")) return "light";
  const dataTheme = root.dataset.theme;
  if (dataTheme === "dark" || dataTheme === "light") return dataTheme;
  return null;
}

function getSystemTheme(): Theme {
  if (typeof window === "undefined") return "light";
  return window.matchMedia("(prefers-color-scheme: dark)").matches
    ? "dark"
    : "light";
}

function useResolvedTheme(themeProp?: Theme): Theme {
  const [detectedTheme, setDetectedTheme] = useState<Theme>(
    () => getDocumentTheme() ?? getSystemTheme()
  );

  useEffect(() => {
    if (themeProp) return;
    const observer = new MutationObserver(() => {
      const docTheme = getDocumentTheme();
      if (docTheme) {
        setDetectedTheme(docTheme);
      }
    });
    observer.observe(document.documentElement, {
      attributes: true,
      attributeFilter: ["class", "data-theme"],
    });

    const mediaQuery = window.matchMedia("(prefers-color-scheme: dark)");
    const handleSystemChange = (e: MediaQueryListEvent) => {
      if (!getDocumentTheme()) {
        setDetectedTheme(e.matches ? "dark" : "light");
      }
    };
    mediaQuery.addEventListener("change", handleSystemChange);
    return () => {
      observer.disconnect();
      mediaQuery.removeEventListener("change", handleSystemChange);
    };
  }, [themeProp]);

  return themeProp ?? detectedTheme;
}

type MapContextValue = {
  map: MapLibreGL.Map | null;
  mapLib: MapLibreModule | null;
  isLoaded: boolean;
  resolvedTheme: Theme;
};

const MapContext = createContext<MapContextValue | null>(null);

export function useMap() {
  const ctx = useContext(MapContext);
  if (!ctx) {
    throw new Error("useMap must be used within a Map component");
  }
  return ctx;
}

function useMapLib() {
  const { mapLib } = useMap();
  if (!mapLib) {
    throw new Error("useMapLib must be used within a Map component");
  }
  return mapLib;
}

export type MapProps = {
  children?: ReactNode;
  className?: string;
  theme?: Theme;
  styles?: {
    light?: MapStyleOption;
    dark?: MapStyleOption;
  };
  viewport?: Partial<MapViewport>;
  onViewportChange?: (viewport: MapViewport) => void;
  loading?: boolean;
} & Omit<MapLibreGL.MapOptions, "container" | "style">;

function DefaultLoader() {
  return (
    <div className="bg-background/50 absolute inset-0 z-10 flex items-center justify-center">
      <div className="flex gap-1">
        <span className="bg-muted-foreground/60 size-1.5 animate-pulse rounded-full" />
        <span className="bg-muted-foreground/60 size-1.5 animate-pulse rounded-full [animation-delay:150ms]" />
        <span className="bg-muted-foreground/60 size-1.5 animate-pulse rounded-full [animation-delay:300ms]" />
      </div>
    </div>
  );
}

function getViewport(map: MapLibreGL.Map): MapViewport {
  const center = map.getCenter();
  return {
    center: [center.lng, center.lat],
    zoom: map.getZoom(),
    bearing: map.getBearing(),
    pitch: map.getPitch(),
  };
}

export const Map = forwardRef<MapRef, MapProps>(function Map(
  {
    children,
    className,
    theme: themeProp,
    styles,
    viewport,
    onViewportChange,
    loading = false,
    ...props
  },
  ref
) {
  const containerRef = useRef<HTMLDivElement>(null);
  const [mapLib, setMapLib] = useState<MapLibreModule | null>(null);
  const [mapInstance, setMapInstance] = useState<MapLibreGL.Map | null>(null);
  const [isLoaded, setIsLoaded] = useState(false);
  const [isStyleLoaded, setIsStyleLoaded] = useState(false);
  const [initError, setInitError] = useState(false);

  const resolvedTheme = useResolvedTheme(themeProp);
  const stableStyles = useStableValue(styles);
  const mapStyles = useMemo(() => {
    if (stableStyles) {
      return {
        dark: stableStyles.dark ?? defaultStyles.dark,
        light: stableStyles.light ?? defaultStyles.light,
      };
    }
    return defaultStyles;
  }, [stableStyles]);

  const currentStyleRef = useRef<MapStyleOption | null>(null);
  const internalUpdateRef = useRef(false);
  const onViewportChangeRef = useRef(onViewportChange);
  const initOptionsRef = useRef({ props, viewport, resolvedTheme, mapStyles });

  useEffect(() => {
    onViewportChangeRef.current = onViewportChange;
  }, [onViewportChange]);

  useEffect(() => {
    initOptionsRef.current = { props, viewport, resolvedTheme, mapStyles };
  }, [props, viewport, resolvedTheme, mapStyles]);

  useImperativeHandle(ref, () => mapInstance as MapLibreGL.Map, [mapInstance]);

  useEffect(() => {
    let cancelled = false;
    let map: MapLibreGL.Map | undefined;

    loadMapLibre()
      .then((lib) => {
        if (cancelled || !containerRef.current) return;
        const {
          props: latestProps,
          viewport: latestViewport,
          resolvedTheme: initialTheme,
          mapStyles: latestStyles,
        } = initOptionsRef.current;

        const initialStyle =
          initialTheme === "dark" ? latestStyles.dark : latestStyles.light;
        currentStyleRef.current = initialStyle;

        const instance = new lib.Map({
          container: containerRef.current,
          style: initialStyle,
          renderWorldCopies: false,
          attributionControl: { compact: true },
          ...latestProps,
          ...latestViewport,
        });
        if (!instance.painter) {
          instance.remove();
          setInitError(true);
          return;
        }
        map = instance;

        instance.on("load", () => setIsLoaded(true));
        instance.on("style.load", () => setIsStyleLoaded(true));
        instance.on("move", () => {
          if (internalUpdateRef.current) return;
          onViewportChangeRef.current?.(getViewport(instance));
        });

        setMapLib(lib);
        setMapInstance(instance);
      })
      .catch(() => {
        if (!cancelled) {
          setInitError(true);
        }
      });

    return () => {
      cancelled = true;
      if (map) {
        map.remove();
      }
      setIsLoaded(false);
      setIsStyleLoaded(false);
      setMapInstance(null);
    };
  }, []);

  const isControlled = viewport !== undefined && onViewportChange !== undefined;

  useEffect(() => {
    if (!mapInstance || !isControlled || !viewport || mapInstance.isMoving()) {
      return;
    }
    const current = getViewport(mapInstance);
    const next = {
      center: viewport.center ?? current.center,
      zoom: viewport.zoom ?? current.zoom,
      bearing: viewport.bearing ?? current.bearing,
      pitch: viewport.pitch ?? current.pitch,
    };
    if (
      next.center[0] === current.center[0] &&
      next.center[1] === current.center[1] &&
      next.zoom === current.zoom &&
      next.bearing === current.bearing &&
      next.pitch === current.pitch
    ) {
      return;
    }
    internalUpdateRef.current = true;
    mapInstance.jumpTo(next);
    internalUpdateRef.current = false;
  }, [mapInstance, isControlled, viewport]);

  useEffect(() => {
    if (!mapInstance || !resolvedTheme) return;
    const nextStyle =
      resolvedTheme === "dark" ? mapStyles.dark : mapStyles.light;
    if (currentStyleRef.current === nextStyle) return;
    currentStyleRef.current = nextStyle;
    mapInstance.setStyle(nextStyle, { diff: false });
  }, [mapInstance, resolvedTheme, mapStyles]);

  const contextValue = useMemo(
    () => ({
      map: mapInstance,
      mapLib,
      isLoaded: isLoaded && isStyleLoaded,
      resolvedTheme,
    }),
    [mapInstance, mapLib, isLoaded, isStyleLoaded, resolvedTheme]
  );

  return (
    <MapContext.Provider value={contextValue}>
      <div
        ref={containerRef}
        className={cn("relative h-full w-full", className)}
      >
        {initError ? (
          <div className="flex h-full w-full items-center justify-center p-6 text-center text-xs text-muted-foreground">
            Bản đồ tương tác tạm không khả dụng trên trình duyệt này. Vui lòng
            dùng nút Chỉ đường Google Maps bên dưới.
          </div>
        ) : (!isLoaded || loading) ? (
          <DefaultLoader />
        ) : null}
        {mapInstance && children}
      </div>
    </MapContext.Provider>
  );
});

type MarkerContextValue = {
  marker: MapLibreGL.Marker;
  map: MapLibreGL.Map | null;
};

const MarkerContext = createContext<MarkerContextValue | null>(null);

function useMarkerContext() {
  const ctx = useContext(MarkerContext);
  if (!ctx) {
    throw new Error("Marker components must be used within MapMarker");
  }
  return ctx;
}

export type MapMarkerProps = {
  longitude: number;
  latitude: number;
  children: ReactNode;
  onClick?: (e: MouseEvent) => void;
  onMouseEnter?: (e: MouseEvent) => void;
  onMouseLeave?: (e: MouseEvent) => void;
  draggable?: boolean;
} & Omit<MarkerOptions, "element">;

export function MapMarker({
  longitude,
  latitude,
  children,
  onClick,
  onMouseEnter,
  onMouseLeave,
  draggable = false,
  ...markerOptions
}: MapMarkerProps) {
  const { map } = useMap();
  const { Marker } = useMapLib();
  const callbacksRef = useRef({ onClick, onMouseEnter, onMouseLeave });

  useEffect(() => {
    callbacksRef.current = { onClick, onMouseEnter, onMouseLeave };
  }, [onClick, onMouseEnter, onMouseLeave]);

  const marker = useMemo(() => {
    return new Marker({
      ...markerOptions,
      element: document.createElement("div"),
      draggable,
    }).setLngLat([longitude, latitude]);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!map) return;
    const el = marker.getElement();
    const handleClick = (e: MouseEvent) => callbacksRef.current.onClick?.(e);
    const handleEnter = (e: MouseEvent) =>
      callbacksRef.current.onMouseEnter?.(e);
    const handleLeave = (e: MouseEvent) =>
      callbacksRef.current.onMouseLeave?.(e);

    el?.addEventListener("click", handleClick);
    el?.addEventListener("mouseenter", handleEnter);
    el?.addEventListener("mouseleave", handleLeave);
    marker.addTo(map);
    return () => {
      el?.removeEventListener("click", handleClick);
      el?.removeEventListener("mouseenter", handleEnter);
      el?.removeEventListener("mouseleave", handleLeave);
      marker.remove();
    };
  }, [map, marker]);

  useEffect(() => {
    const current = marker.getLngLat();
    if (current.lng !== longitude || current.lat !== latitude) {
      marker.setLngLat([longitude, latitude]);
    }
    if (marker.isDraggable() !== draggable) {
      marker.setDraggable(draggable);
    }
  }, [marker, longitude, latitude, draggable]);

  const value = useMemo(() => ({ marker, map }), [marker, map]);

  return (
    <MarkerContext.Provider value={value}>{children}</MarkerContext.Provider>
  );
}

export function MarkerContent({
  children,
  className,
}: {
  children?: ReactNode;
  className?: string;
}) {
  const { marker } = useMarkerContext();
  return createPortal(
    <div className={cn("relative cursor-pointer", className)}>
      {children || (
        <div className="relative h-4 w-4 rounded-full border-2 border-white bg-[var(--sm-gold)] shadow-lg" />
      )}
    </div>,
    marker.getElement()
  );
}

export type MarkerPopupProps = {
  children: ReactNode;
  className?: string;
  closeButton?: boolean;
} & Omit<PopupOptions, "className" | "closeButton">;

export function MarkerPopup({
  children,
  className,
  closeButton = false,
  ...popupOptions
}: MarkerPopupProps) {
  const { marker, map } = useMarkerContext();
  const { Popup } = useMapLib();
  const container = useMemo(() => document.createElement("div"), []);

  const popup = useMemo(() => {
    return new Popup({
      offset: 16,
      ...popupOptions,
      closeButton: false,
    })
      .setMaxWidth("none")
      .setDOMContent(container);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!map) return;
    popup.setDOMContent(container);
    marker.setPopup(popup);
    return () => {
      marker.setPopup(null);
    };
  }, [map, marker, popup, container]);

  return createPortal(
    <div
      className={cn(
        "bg-popover text-popover-foreground relative max-w-62 rounded-md border p-3 shadow-md",
        className
      )}
    >
      {closeButton ? (
        <button
          type="button"
          onClick={() => popup.remove()}
          aria-label="Đóng thông tin"
          className="hover:bg-muted text-foreground absolute top-1 right-1 z-10 inline-flex size-5 cursor-pointer items-center justify-center rounded-sm transition-colors"
        >
          <X className="size-3.5" />
        </button>
      ) : null}
      {children}
    </div>,
    container
  );
}

export type MapControlsProps = {
  position?: "top-left" | "top-right" | "bottom-left" | "bottom-right";
  showZoom?: boolean;
  showCompass?: boolean;
  showLocate?: boolean;
  showFullscreen?: boolean;
  className?: string;
};

const positionClasses = {
  "top-left": "top-2 left-2",
  "top-right": "top-2 right-2",
  "bottom-left": "bottom-2 left-2",
  "bottom-right": "bottom-10 right-2",
};

export function MapControls({
  position = "bottom-right",
  showZoom = true,
  showCompass = false,
  showLocate = false,
  showFullscreen = false,
  className,
}: MapControlsProps) {
  const { map } = useMap();
  const [waitingForLocation, setWaitingForLocation] = useState(false);

  const handleZoomIn = useCallback(() => {
    map?.zoomTo(map.getZoom() + 1, { duration: 300 });
  }, [map]);

  const handleZoomOut = useCallback(() => {
    map?.zoomTo(map.getZoom() - 1, { duration: 300 });
  }, [map]);

  const handleResetBearing = useCallback(() => {
    map?.resetNorthPitch({ duration: 300 });
  }, [map]);

  const handleLocate = useCallback(() => {
    if (!("geolocation" in navigator)) return;
    setWaitingForLocation(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        map?.flyTo({
          center: [pos.coords.longitude, pos.coords.latitude],
          zoom: 14,
          duration: 1200,
        });
        setWaitingForLocation(false);
      },
      () => setWaitingForLocation(false),
      { timeout: 10000 }
    );
  }, [map]);

  const handleFullscreen = useCallback(() => {
    const el = map?.getContainer();
    if (!el) return;
    if (document.fullscreenElement) {
      void document.exitFullscreen();
    } else {
      void el.requestFullscreen();
    }
  }, [map]);

  return (
    <div
      className={cn(
        "absolute z-10 flex flex-col gap-1.5",
        positionClasses[position],
        className
      )}
    >
      {showZoom ? (
        <div className="border-border bg-background flex flex-col overflow-hidden rounded-md border shadow-sm">
          <button
            type="button"
            onClick={handleZoomIn}
            aria-label="Phóng to bản đồ"
            className="hover:bg-accent flex size-8 items-center justify-center border-b border-border"
          >
            <Plus className="size-4" />
          </button>
          <button
            type="button"
            onClick={handleZoomOut}
            aria-label="Thu nhỏ bản đồ"
            className="hover:bg-accent flex size-8 items-center justify-center"
          >
            <Minus className="size-4" />
          </button>
        </div>
      ) : null}
      {showCompass ? (
        <button
          type="button"
          onClick={handleResetBearing}
          aria-label="Đưa bản đồ về hướng Bắc"
          className="border-border bg-background hover:bg-accent flex size-8 items-center justify-center rounded-md border text-[11px] font-bold shadow-sm"
        >
          N
        </button>
      ) : null}
      {showLocate ? (
        <button
          type="button"
          onClick={handleLocate}
          disabled={waitingForLocation}
          aria-label="Vị trí của tôi"
          className="border-border bg-background hover:bg-accent flex size-8 items-center justify-center rounded-md border shadow-sm"
        >
          {waitingForLocation ? (
            <Loader2 className="size-4 animate-spin" />
          ) : (
            <Locate className="size-4" />
          )}
        </button>
      ) : null}
      {showFullscreen ? (
        <button
          type="button"
          onClick={handleFullscreen}
          aria-label="Toàn màn hình"
          className="border-border bg-background hover:bg-accent flex size-8 items-center justify-center rounded-md border shadow-sm"
        >
          <Maximize className="size-4" />
        </button>
      ) : null}
    </div>
  );
}
