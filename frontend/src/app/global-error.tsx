"use client";

import { useEffect } from "react";
import Link from "next/link";

export default function GlobalErrorPage({
  error,
  retry,
  reset,
}: {
  error: Error & { digest?: string };
  retry?: () => void;
  reset?: () => void;
}) {
  useEffect(() => {
    console.error("SIMMEN global error boundary:", error);
  }, [error]);

  const handleReload = () => {
    if (typeof retry === "function") {
      retry();
    } else if (typeof reset === "function") {
      reset();
    } else {
      window.location.reload();
    }
  };

  return (
    <html lang="vi">
      <head>
        <title>Sự cố hệ thống | SIMMEN Menswear</title>
      </head>
      <body
        style={{
          margin: 0,
          minHeight: "100vh",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          padding: "24px",
          backgroundColor: "#faf9f6",
          color: "#1c2029",
          fontFamily: "'Be Vietnam Pro', 'Segoe UI', sans-serif",
        }}
      >
        <div
          style={{
            maxWidth: "520px",
            width: "100%",
            borderRadius: "24px",
            border: "1px solid #e7e3da",
            backgroundColor: "#ffffff",
            padding: "40px 32px",
            textAlign: "center",
          }}
        >
          <p
            style={{
              margin: 0,
              fontSize: "11px",
              fontWeight: 700,
              letterSpacing: "0.24em",
              textTransform: "uppercase",
              color: "#b8924a",
            }}
          >
            SIMMEN MENSWEAR • 500
          </p>
          <h1
            style={{
              margin: "12px 0 8px",
              fontSize: "26px",
              fontFamily: "Georgia, serif",
              fontWeight: 600,
            }}
          >
            Hệ thống đang khởi động lại
          </h1>
          <p
            style={{
              margin: "0 0 24px",
              fontSize: "14px",
              lineHeight: 1.6,
              color: "#5b616b",
            }}
          >
            Trang hiện gặp sự cố ngoài dự kiến. Vui lòng thử tải lại hoặc quay
            về trang chủ.
          </p>
          <div
            style={{
              display: "flex",
              flexWrap: "wrap",
              justifyContent: "center",
              gap: "12px",
            }}
          >
            <button
              type="button"
              onClick={handleReload}
              style={{
                height: "40px",
                borderRadius: "9999px",
                border: "none",
                backgroundColor: "#0f1115",
                color: "#faf9f6",
                padding: "0 24px",
                fontSize: "14px",
                fontWeight: 500,
                cursor: "pointer",
              }}
            >
              Tải lại trang
            </button>
            <Link
              href="/"
              style={{
                display: "inline-flex",
                alignItems: "center",
                height: "40px",
                borderRadius: "9999px",
                border: "1px solid #e7e3da",
                color: "#1c2029",
                padding: "0 24px",
                fontSize: "14px",
                fontWeight: 500,
                textDecoration: "none",
              }}
            >
              Về trang chủ
            </Link>
          </div>
        </div>
      </body>
    </html>
  );
}
