import { ImageResponse } from "next/og";

export const alt = "SIMMEN — Quiet Luxury Menswear Việt";
export const size = {
  width: 1200,
  height: 630,
};
export const contentType = "image/png";

export default function OpenGraphImage() {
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
          color: "#f3f1ec",
          padding: 48,
          position: "relative",
        }}
      >
        <div
          style={{
            width: "100%",
            height: "100%",
            border: "1px solid rgba(184, 146, 74, 0.45)",
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            justifyContent: "center",
            padding: "48px 72px",
          }}
        >
          <div
            style={{
              display: "flex",
              alignItems: "center",
              gap: 16,
              fontSize: 16,
              letterSpacing: "0.35em",
              color: "#b8924a",
              textTransform: "uppercase",
              marginBottom: 28,
            }}
          >
            <span>QUIET LUXURY MENSWEAR</span>
          </div>

          <div
            style={{
              fontSize: 108,
              fontWeight: 700,
              letterSpacing: "0.18em",
              color: "#f3f1ec",
              lineHeight: 1,
            }}
          >
            SIMMEN
          </div>

          <div
            style={{
              width: 120,
              height: 2,
              backgroundColor: "#b8924a",
              marginTop: 28,
              marginBottom: 28,
            }}
          />

          <div
            style={{
              fontSize: 24,
              color: "#d4b475",
              textAlign: "center",
              maxWidth: 780,
              lineHeight: 1.45,
            }}
          >
            May đo tinh chuẩn — Chất liệu chọn lọc — Chuẩn phom nam giới Việt
          </div>

          <div
            style={{
              marginTop: 32,
              fontSize: 16,
              color: "#9ca3af",
              letterSpacing: "0.12em",
            }}
          >
            POLO PIQUE • SƠ MI OXFORD • QUẦN TÂY SIDETAB • BLAZER
          </div>
        </div>
      </div>
    ),
    {
      ...size,
    }
  );
}
