import { NextRequest, NextResponse } from "next/server";
import fs from "fs";
import path from "path";

export interface LeaderboardEntry {
  accountId: string;
  name: string;
  avatarUrl: string;
  totalSeconds: number;
  updatedAt: number;
}

const MAX_ENTRIES = 20;

function getSessionInfo(now = new Date()) {
  // Anchor monthly session to Asia/Jakarta (WIB, UTC+7) so resets happen cleanly on the 1st at 00:00 WIB
  const wibMs = now.getTime() + 7 * 60 * 60 * 1000;
  const wib = new Date(wibMs);
  const year = wib.getUTCFullYear();
  const month = wib.getUTCMonth(); // 0-indexed
  const monthKey = `${year}-${String(month + 1).padStart(2, "0")}`;

  const monthNames = [
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
  ];
  const shortMonths = [
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
  ];

  const lastDay = new Date(Date.UTC(year, month + 1, 0)).getUTCDate();
  const currentDay = wib.getUTCDate();
  const daysLeft = Math.max(0, lastDay - currentDay + 1);
  const nextMonthIndex = (month + 1) % 12;
  const nextYear = month === 11 ? year + 1 : year;

  return {
    monthKey,
    sessionLabel: `${monthNames[month]} ${year}`,
    rangeLabel: `${shortMonths[month]} 1 – ${shortMonths[month]} ${lastDay}, ${year}`,
    resetDateLabel: `Resets ${shortMonths[nextMonthIndex]} 1, ${nextYear}`,
    daysLeft,
  };
}

// In-memory store keyed by monthKey (auto-resets when monthKey rolls over on Day 1)
const memoryStore = new Map<string, Map<string, LeaderboardEntry>>();

function getStorePath(monthKey: string) {
  return path.join("/tmp", `studios_leaderboard_${monthKey}.json`);
}

function loadLocalMap(monthKey: string): Map<string, LeaderboardEntry> {
  const existing = memoryStore.get(monthKey);
  if (existing) return existing;

  const map = new Map<string, LeaderboardEntry>();
  try {
    const file = getStorePath(monthKey);
    if (fs.existsSync(file)) {
      const parsed = JSON.parse(fs.readFileSync(file, "utf-8")) as LeaderboardEntry[];
      if (Array.isArray(parsed)) {
        for (const item of parsed) {
          if (item && item.accountId) map.set(item.accountId, item);
        }
      }
    }
  } catch {
    // Ignore ephemeral filesystem read errors
  }
  memoryStore.set(monthKey, map);
  return map;
}

function persistLocalMap(monthKey: string, map: Map<string, LeaderboardEntry>) {
  try {
    const arr = Array.from(map.values())
      .sort((a, b) => b.totalSeconds - a.totalSeconds)
      .slice(0, 100);
    fs.writeFileSync(getStorePath(monthKey), JSON.stringify(arr), "utf-8");
  } catch {
    // Ignore ephemeral filesystem write errors
  }
}

async function kvGetEntries(monthKey: string): Promise<LeaderboardEntry[] | null> {
  const url = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL;
  const token = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN;
  if (!url || !token) return null;
  try {
    const res = await fetch(`${url}/get/studios:lb:${monthKey}`, {
      headers: { Authorization: `Bearer ${token}` },
      cache: "no-store",
    });
    if (!res.ok) return null;
    const data = (await res.json()) as { result?: string | null };
    if (!data.result) return [];
    const parsed = JSON.parse(data.result);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return null;
  }
}

async function kvSaveEntries(monthKey: string, entries: LeaderboardEntry[]): Promise<boolean> {
  const url = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL;
  const token = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN;
  if (!url || !token) return false;
  try {
    // TTL = 40 days so old monthly sessions expire cleanly after month rollover
    const res = await fetch(`${url}/set/studios:lb:${monthKey}?EX=3456000`, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(JSON.stringify(entries)),
    });
    return res.ok;
  } catch {
    return false;
  }
}

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
    "Cache-Control": "no-store, max-age=0",
  };
}

export async function OPTIONS() {
  return new NextResponse(null, { status: 204, headers: corsHeaders() });
}

export async function GET() {
  const session = getSessionInfo();
  const kvEntries = await kvGetEntries(session.monthKey);
  let entries: LeaderboardEntry[];

  if (kvEntries !== null) {
    entries = kvEntries;
  } else {
    entries = Array.from(loadLocalMap(session.monthKey).values());
  }

  const sorted = entries
    .filter((e) => e && e.totalSeconds > 0 && e.name)
    .sort((a, b) => b.totalSeconds - a.totalSeconds)
    .slice(0, MAX_ENTRIES);

  return NextResponse.json(
    {
      ...session,
      totalParticipants: entries.length,
      entries: sorted,
    },
    { headers: corsHeaders() },
  );
}

export async function POST(req: NextRequest) {
  try {
    const body = (await req.json()) as Partial<LeaderboardEntry> & { monthKey?: string };
    const session = getSessionInfo();

    const accountId = String(body.accountId ?? "").trim().slice(0, 128);
    const name = String(body.name ?? "").trim().slice(0, 60);
    const avatarUrl = String(body.avatarUrl ?? "").trim().slice(0, 512);
    const totalSeconds = Math.max(0, Math.min(2_678_400, Math.floor(Number(body.totalSeconds ?? 0))));

    if (!accountId || !name || totalSeconds <= 0) {
      return NextResponse.json(
        { ok: false, error: "Invalid leaderboard payload" },
        { status: 400, headers: corsHeaders() },
      );
    }

    // Ignore stale client packets from a previous month after the 1st-of-month reset
    if (body.monthKey && body.monthKey !== session.monthKey) {
      return NextResponse.json(
        { ok: true, resetRequired: true, monthKey: session.monthKey },
        { headers: corsHeaders() },
      );
    }

    const kvEntries = await kvGetEntries(session.monthKey);
    const map = new Map<string, LeaderboardEntry>();
    if (kvEntries !== null) {
      for (const item of kvEntries) {
        if (item && item.accountId) map.set(item.accountId, item);
      }
    } else {
      for (const [k, v] of loadLocalMap(session.monthKey).entries()) {
        map.set(k, v);
      }
    }

    const prev = map.get(accountId);
    const mergedSeconds = prev ? Math.max(prev.totalSeconds, totalSeconds) : totalSeconds;
    map.set(accountId, {
      accountId,
      name,
      avatarUrl: avatarUrl || prev?.avatarUrl || "",
      totalSeconds: mergedSeconds,
      updatedAt: Date.now(),
    });

    const sortedAll = Array.from(map.values())
      .sort((a, b) => b.totalSeconds - a.totalSeconds)
      .slice(0, 100);

    if (kvEntries !== null) {
      await kvSaveEntries(session.monthKey, sortedAll);
    }
    memoryStore.set(session.monthKey, map);
    persistLocalMap(session.monthKey, map);

    const rank = sortedAll.findIndex((e) => e.accountId === accountId) + 1;
    return NextResponse.json(
      {
        ok: true,
        monthKey: session.monthKey,
        rank,
        totalSeconds: mergedSeconds,
      },
      { headers: corsHeaders() },
    );
  } catch {
    return NextResponse.json(
      { ok: false, error: "Malformed JSON" },
      { status: 400, headers: corsHeaders() },
    );
  }
}
