"use client";

interface PlaceMapEmbedProps {
  mapsLink?: string;
  lat?: number;
  lng?: number;
}

export function PlaceMapEmbed({ mapsLink, lat, lng }: PlaceMapEmbedProps) {
  let src: string | null = null;
  if (lat != null && lng != null) {
    src = `https://maps.google.com/maps?q=${lat},${lng}&z=14&output=embed`;
  } else if (mapsLink?.includes("embed")) {
    src = mapsLink;
  } else if (mapsLink) {
    src = mapsLink;
  }

  if (!src) return null;

  return (
    <div className="overflow-hidden rounded-[14px] border border-border">
      <iframe
        title="Map"
        src={src}
        className="h-64 w-full border-0"
        loading="lazy"
        referrerPolicy="no-referrer-when-downgrade"
      />
    </div>
  );
}
