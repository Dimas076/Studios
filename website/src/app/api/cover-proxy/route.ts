import { NextRequest, NextResponse } from "next/server";

export async function GET(req: NextRequest) {
  const target = req.nextUrl.searchParams.get("url") || "";
  if (!target.startsWith("https://")) {
    return new NextResponse("Invalid URL", { status: 400 });
  }
  try {
    const res = await fetch(target);
    if (!res.ok) return new NextResponse("Upstream error", { status: 502 });
    const buf = await res.arrayBuffer();
    const contentType = res.headers.get("content-type") || "image/jpeg";
    return new NextResponse(buf, {
      status: 200,
      headers: {
        "Content-Type": contentType,
        "Cache-Control": "public, max-age=86400",
        "Access-Control-Allow-Origin": "*",
      },
    });
  } catch {
    return new NextResponse("Proxy failed", { status: 502 });
  }
}
