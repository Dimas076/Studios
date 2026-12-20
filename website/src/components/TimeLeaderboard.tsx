"use client";

import React, { useEffect, useState } from "react";

interface LeaderboardEntry {
  accountId: string;
  name: string;
  avatarUrl: string;
  totalSeconds: number;
  updatedAt: number;
}

interface LeaderboardResponse {
  monthKey: string;
  sessionLabel: string;
  rangeLabel: string;
  resetDateLabel: string;
  daysLeft: number;
  totalParticipants: number;
  entries: LeaderboardEntry[];
}

function formatDuration(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const hours = Math.floor(safe / 3600);
  const minutes = Math.floor((safe % 3600) / 60);
  if (hours > 0) return `${hours}h ${minutes}m`;
  if (minutes > 0) return `${minutes}m`;
  return `${safe}s`;
}

function AvatarCircle({
  name,
  avatarUrl,
  size,
  rank,
}: {
  name: string;
  avatarUrl: string;
  size: number;
  rank: number;
}) {
  const [imgError, setImgError] = useState(false);
  const initial = (name || "S").trim().charAt(0).toUpperCase();

  return (
    <div
      className={`lb-avatar ${rank === 1 ? "is-first" : rank === 2 ? "is-second" : rank === 3 ? "is-third" : ""}`}
      style={{ width: size, height: size }}
    >
      {avatarUrl && !imgError ? (
        <img
          src={avatarUrl}
          alt={name}
          onError={() => setImgError(true)}
          style={{ width: "100%", height: "100%", objectFit: "cover", borderRadius: "50%" }}
        />
      ) : (
        <span className="lb-avatar-initial" style={{ fontSize: Math.round(size * 0.38) }}>
          {initial}
        </span>
      )}
      {rank <= 3 && <span className="lb-rank-pill">#{rank}</span>}
    </div>
  );
}

export default function TimeLeaderboard() {
  const [data, setData] = useState<LeaderboardResponse | null>(null);
  const [loading, setLoading] = useState(true);
  const [expanded, setExpanded] = useState(false);

  useEffect(() => {
    let active = true;
    const load = async () => {
      try {
        const res = await fetch("/api/leaderboard", { cache: "no-store" });
        if (!res.ok) return;
        const json = (await res.json()) as LeaderboardResponse;
        if (active) setData(json);
      } catch {
        // Keep current state on transient network error
      } finally {
        if (active) setLoading(false);
      }
    };
    load();
    const timer = setInterval(load, 45_000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, []);

  const entries = data?.entries ?? [];
  const top1 = entries[0] ?? null;
  const top2 = entries[1] ?? null;
  const top3 = entries[2] ?? null;
  const restAll = entries.slice(3, 20);
  const visibleRest = expanded ? restAll : restAll.slice(0, 5);
  const hasMore = restAll.length > 5;

  // Order for 3-column horizontal podium: #2 Left, #1 Center, #3 Right
  const podiumSlots: Array<{ rank: 1 | 2 | 3; entry: LeaderboardEntry | null }> = [
    { rank: 2, entry: top2 },
    { rank: 1, entry: top1 },
    { rank: 3, entry: top3 },
  ];

  return (
    <section className="leaderboard-section" id="leaderboard">
      <div className="leaderboard-shell">
        <div className="leaderboard-header reveal-blur">
          <div className="leaderboard-head-left">
            <span className="eyebrow">
              <span className="eyebrow-dot" />
              {data ? `Monthly Session · ${data.sessionLabel}` : "Monthly Session · Live"}
            </span>
            <h2 className="leaderboard-heading">
              Time <span className="serif-accent">Leaderboard</span>
            </h2>
            <p className="leaderboard-sub">
              Top listeners who spend the most time inside STUDIOS each month. Sign in with YouTube Music in the app to sync automatically.
            </p>
          </div>
          <div className="leaderboard-session-meta">
            <span className="lb-meta-chip">{data?.rangeLabel ?? "Day 1 – End of Month"}</span>
            <span className="lb-meta-chip is-muted">
              {data ? `${data.resetDateLabel} · ${data.daysLeft}d left` : "Auto-resets every 1st"}
            </span>
          </div>
        </div>

        {/* Top 3 Horizontal Podium: #2 Left · #1 Center · #3 Right */}
        <div className="lb-podium-grid">
          {podiumSlots.map(({ rank, entry }) => (
            <div
              key={rank}
              className={`lb-podium-card ${rank === 1 ? "is-center-first" : rank === 2 ? "is-left-second" : "is-right-third"}`}
            >
              {rank === 1 && (
                <div className="lb-crown-badge" aria-label="Rank 1">
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                    <path d="M5 16L3 6l5.5 4L12 4l3.5 6L21 6l-2 10H5zm14 3c0 .6-.4 1-1 1H6c-.6 0-1-.4-1-1v-1h14v1z" />
                  </svg>
                  <span>TOP 1</span>
                </div>
              )}
              {rank !== 1 && <span className="lb-slot-label">RANK #{rank}</span>}

              {loading ? (
                <div className="lb-skeleton-podium">
                  <div className="lb-skel-circle" />
                  <div className="lb-skel-line" />
                  <div className="lb-skel-line is-short" />
                </div>
              ) : entry ? (
                <>
                  <AvatarCircle
                    name={entry.name}
                    avatarUrl={entry.avatarUrl}
                    size={rank === 1 ? 82 : 66}
                    rank={rank}
                  />
                  <h3 className="lb-podium-name" title={entry.name}>
                    {entry.name}
                  </h3>
                  <div className="lb-podium-time">{formatDuration(entry.totalSeconds)}</div>
                </>
              ) : (
                <>
                  <div
                    className="lb-avatar is-empty"
                    style={{ width: rank === 1 ? 82 : 66, height: rank === 1 ? 82 : 66 }}
                  >
                    <span className="lb-avatar-initial">—</span>
                  </div>
                  <h3 className="lb-podium-name is-empty">Open Slot</h3>
                  <div className="lb-podium-time is-empty">0h 0m</div>
                </>
              )}
            </div>
          ))}
        </div>

        {/* Ranked List Below (#4 to #20, preview 5 by default + Show button) */}
        <div className="lb-list-card">
          <div className="lb-list-head">
            <span className="lb-list-title">Leaderboard Standings</span>
            <span className="lb-list-count">
              {entries.length > 0 ? `Top ${Math.min(entries.length, 20)} Active Listeners` : "Waiting for this month's first sync"}
            </span>
          </div>

          {!loading && visibleRest.length === 0 ? (
            <div className="lb-empty-list">
              Open STUDIOS while signed in to YouTube Music — your monthly listening time syncs here automatically and resets on the 1st of every month.
            </div>
          ) : (
            <div className="lb-rows">
              {visibleRest.map((entry, idx) => {
                const rank = idx + 4;
                return (
                  <div key={entry.accountId} className="lb-row">
                    <span className="lb-row-rank">#{String(rank).padStart(2, "0")}</span>
                    <AvatarCircle name={entry.name} avatarUrl={entry.avatarUrl} size={38} rank={rank} />
                    <div className="lb-row-info">
                      <span className="lb-row-name">{entry.name}</span>
                      <span className="lb-row-meta">Monthly Session · {data?.monthKey}</span>
                    </div>
                    <span className="lb-row-time">{formatDuration(entry.totalSeconds)}</span>
                  </div>
                );
              })}
            </div>
          )}

          {hasMore && (
            <div className="lb-show-more-wrap">
              <button
                type="button"
                className="btn-secondary lb-show-btn"
                onClick={() => setExpanded((prev) => !prev)}
              >
                {expanded ? "Show Less" : `Show Top ${Math.min(entries.length, 20)}`}
              </button>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
