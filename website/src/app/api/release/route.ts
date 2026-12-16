import { NextResponse } from "next/server";
import { FALLBACK_RELEASES, type ReleaseInfo } from "@/data/studios";

export const revalidate = 300;

interface GitHubAsset {
  name: string;
  size: number;
  browser_download_url: string;
}

interface GitHubRelease {
  tag_name: string;
  name?: string;
  draft: boolean;
  prerelease: boolean;
  published_at: string;
  html_url: string;
  body?: string;
  assets?: GitHubAsset[];
}

export async function GET() {
  try {
    const res = await fetch("https://api.github.com/repos/Fadiba21/Studios/releases?per_page=10", {
      headers: {
        Accept: "application/vnd.github+json",
        "User-Agent": "STUDIOS-Official-Web",
      },
      next: { revalidate: 300 },
    });

    if (!res.ok) {
      return NextResponse.json({ latest: FALLBACK_RELEASES[0], releases: FALLBACK_RELEASES, live: false });
    }

    const raw = (await res.json()) as GitHubRelease[];
    const stable = raw
      .filter((r) => !r.draft && !r.prerelease)
      .sort((a, b) => new Date(b.published_at).getTime() - new Date(a.published_at).getTime());

    const mapped: ReleaseInfo[] = stable.map((r) => {
      const apk =
        r.assets?.find((a) => a.name.endsWith(".apk") && a.name.includes("arm64")) ||
        r.assets?.find((a) => a.name.endsWith(".apk"));
      const notes = (r.body || "")
        .split(/\r?\n/)
        .map((line) => line.replace(/^[-*#\s]+/, "").trim())
        .filter((line) => line.length > 6)
        .slice(0, 6);

      return {
        tag: r.tag_name,
        name: r.name || `Studios ${r.tag_name}`,
        publishedAt: r.published_at,
        apkName: apk?.name || `Studios-${r.tag_name}.apk`,
        apkSizeMB: apk ? `${(apk.size / (1024 * 1024)).toFixed(2)} MB` : "APK",
        downloadUrl: apk?.browser_download_url || r.html_url,
        htmlUrl: r.html_url,
        notes: notes.length ? notes : FALLBACK_RELEASES[0].notes,
      };
    });

    const releases = mapped.length ? mapped : FALLBACK_RELEASES;
    return NextResponse.json({ latest: releases[0], releases, live: true });
  } catch {
    return NextResponse.json({ latest: FALLBACK_RELEASES[0], releases: FALLBACK_RELEASES, live: false });
  }
}
