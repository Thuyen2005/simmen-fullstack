import { ImageResponse } from "next/og";

export const size = {
  width: 180,
  height: 180,
};
export const contentType = "image/png";

export default function AppleIcon() {
  return new ImageResponse(
    (
      <div
        style={{
          width: "100%",
          height: "100%",
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          justifyContent: "center",
          backgroundColor: "#0b0d11",
          padding: 14,
        }}
      >
        <div
          style={{
            width: "100%",
            height: "100%",
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            border: "2px solid rgba(184, 146, 74, 0.7)",
            borderRadius: 28,
          }}
        >
          <span
            style={{
              fontSize: 82,
              fontWeight: 700,
              color: "#f3f1ec",
              lineHeight: 1,
            }}
          >
            S
          </span>
          <span
            style={{
              marginTop: 8,
              fontSize: 14,
              letterSpacing: "0.28em",
              color: "#b8924a",
              fontWeight: 600,
            }}
          >
            SIMMEN
          </span>
        </div>
      </div>
    ),
    {
      ...size,
    }
  );
}
