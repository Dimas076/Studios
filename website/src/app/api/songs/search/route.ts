import { NextRequest, NextResponse } from "next/server";

export async function GET(req: NextRequest) {
  const q = (req.nextUrl.searchParams.get("q") || "").trim();
  if (!q) {
    return NextResponse.json({ songs: [] });
  }
  try {
    const url = `https://itunes.apple.com/search?term=${encodeURIComponent(q)}&media=music&entity=song&limit=24`;
    const res = await fetch(url, { next: { revalidate: 300 } });
    if (!res.ok) return NextResponse.json({ songs: [] });
    const data = await res.json();
    const songs = (data.results || []).map((item: any) => ({
      id: `it-${item.trackId}`,
      title: item.trackName || "Untitled",
      artist: item.artistName || "Unknown Artist",
      coverUrl: item.artworkUrl100 ? String(item.artworkUrl100).replace("100x100bb", "600x600bb") : null,
      previewUrl: item.previewUrl || null,
        durationSec: item.trackTimeMillis ? Math.round(item.trackTimeMillis / 1000) : 200,
    }));
    return NextResponse.json({ songs });
  } catch {
    return NextResponse.json({ songs: [] });
  }
}
