import { ImageResponse } from "next/og";

export const dynamic = "force-static";
export const size = { width: 1200, height: 630 };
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
          justifyContent: "flex-end",
          background: "#F7F5EF",
          color: "#183D32",
          padding: "72px",
        }}
      >
        <div style={{ fontSize: 28, letterSpacing: 6 }}>MIYAV</div>
        <div
          style={{
            marginTop: 18,
            fontSize: 68,
            lineHeight: 1.05,
            maxWidth: 900,
          }}
        >
          A better world for your pet.
        </div>
        <div style={{ marginTop: 24, fontSize: 28, color: "#242923" }}>
          Walking, adoption and nearby care in Azerbaijan.
        </div>
      </div>
    ),
    { ...size },
  );
}
