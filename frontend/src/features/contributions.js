"use client";

import { useEffect, useMemo, useState } from "react";
import { Activity, ArrowDownRight, ArrowUpRight, Flame, GitCommitHorizontal, Sparkles, Trophy } from "lucide-react";
import Heatmap from "@/components/heatmap";
import { Avatar, Card, Notice, SectionHeading } from "@/components/ui";
import {
  api,
  errorMessage,
  toActivities,
  toAnalytics,
  toBreakdown,
  toHeatmapWeeks,
  toLeaderboard,
  toProject,
} from "@/lib/api/devsphere-api";
import { useSession } from "@/lib/api/session";

export default function ContributionsPage() {
  const { user } = useSession();
  const [data, setData] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user) {
      setData(null);
      return;
    }
    let active = true;
    Promise.all([
      api.contributionSummary(),
      api.contributionRecent(),
      api.contributionHeatmap(),
      api.leaderboard(),
      api.listProjects(),
    ])
      .then(async ([summary, recent, heatmap, leaderboard, projects]) => {
        const analytics = await Promise.all(
          projects.content.map((project) => api.analytics(project.id).catch(() => null)),
        );
        if (!active) return;
        setData({
          summary,
          recent,
          heatmap,
          leaderboard,
          projects: projects.content.map(toProject),
          analytics: analytics.filter(Boolean),
        });
      })
      .catch((requestError) => {
        if (active) setError(errorMessage(requestError));
      });
    return () => {
      active = false;
    };
  }, [user]);

  const view = useMemo(() => {
    if (!data) return null;
    const weeks = toHeatmapWeeks(data.heatmap);
    const breakdown = toBreakdown(data.summary.breakdown);
    return {
      weeks,
      breakdown,
      scoreTotal: data.summary.totalPoints,
      activities: toActivities(data.recent, data.projects),
      leaderboard: toLeaderboard(data.leaderboard, user?.username),
      analytics: toAnalytics(data.analytics),
      monthlyBars: weeks.slice(-12).map((week, index) => ({
        label: `W${index + 1}`,
        count: week.reduce((total, day) => total + day.count, 0),
      })),
    };
  }, [data, user]);

  if (!user) return <Card><Notice>Sign in to see your contribution intelligence.</Notice></Card>;
  if (error) return <Card><Notice tone="error">{error}</Notice></Card>;
  if (!view) return <Card><p className="p-6 text-sm text-slate-500">Loading contributions…</p></Card>;

  const maxBar = Math.max(...view.monthlyBars.map((week) => week.count), 1);
  const rank = view.leaderboard.find((person) => person.current)?.rank || "—";

  return (
    <div className="space-y-7">
      <section><p className="text-sm text-slate-500">A transparent look at the work moving your projects forward.</p><h2 className="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Contribution intelligence</h2></section>
      <section className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        {[
          ["Contribution score", view.scoreTotal.toLocaleString(), "Recorded points", Sparkles],
          ["Activities recorded", data.summary.activityCount.toLocaleString(), "Across your projects", Activity],
          ["Active days", data.heatmap.length, "Days with recorded work", Flame],
          ["Leaderboard rank", `#${rank}`, "In your workspace", Trophy],
        ].map(([labelText, value, note, Icon]) => (
          <Card key={labelText} className="p-4 sm:p-5">
            <div className="flex items-start justify-between"><span className="text-sm font-medium text-slate-500">{labelText}</span><span className="flex h-8 w-8 items-center justify-center rounded-lg bg-violet-50 text-violet-700"><Icon size={16} /></span></div>
            <p className="mt-3 text-2xl font-semibold tracking-tight text-slate-950">{value}</p>
            <p className="mt-1 text-xs text-slate-500">{note}</p>
          </Card>
        ))}
      </section>

      <Card className="overflow-hidden">
        <div className="flex flex-wrap items-end justify-between gap-3 border-b border-slate-100 px-5 py-4">
          <div><h3 className="font-semibold text-slate-900">Contribution activity</h3><p className="mt-1 text-xs text-slate-500">Your recorded activity over the past year</p></div>
          <span className="text-sm font-semibold text-slate-800">{view.scoreTotal.toLocaleString()} <span className="font-normal text-slate-500">points</span></span>
        </div>
        <div className="p-5"><Heatmap weeks={view.weeks} /><div className="mt-4 flex items-center justify-between text-[10px] text-slate-400"><span>Less</span><div className="flex gap-1">{["bg-slate-100", "bg-emerald-100", "bg-emerald-300", "bg-emerald-500", "bg-emerald-700"].map((color) => <span key={color} className={`h-3 w-3 rounded-[3px] ${color}`} />)}</div><span>More</span></div></div>
      </Card>

      <section className="grid gap-5 xl:grid-cols-[minmax(0,1.2fr)_minmax(320px,0.8fr)]">
        <Card className="p-5 sm:p-6">
          <SectionHeading title="Score breakdown" description="Points reflect recorded events, not verified productivity." />
          <div className="mt-5 flex flex-col gap-6 sm:flex-row sm:items-center">
            <div className="relative mx-auto flex h-40 w-40 shrink-0 items-center justify-center rounded-full" style={{ background: "conic-gradient(#8b5cf6 0 39%, #0ea5e9 39% 66%, #10b981 66% 86%, #fbbf24 86% 100%)" }}>
              <div className="flex h-[118px] w-[118px] flex-col items-center justify-center rounded-full bg-white"><span className="text-2xl font-semibold tracking-tight text-slate-950">{view.scoreTotal.toLocaleString()}</span><span className="text-[11px] text-slate-500">total points</span></div>
            </div>
            <div className="min-w-0 flex-1 space-y-4">{view.breakdown.map((item) => <div key={item.label}><div className="mb-1.5 flex justify-between gap-2 text-xs"><span className="flex items-center gap-2 text-slate-600"><span className={`h-2.5 w-2.5 rounded-sm ${item.color}`} />{item.label}</span><span className="font-medium text-slate-800">{item.points} pts</span></div><div className="h-1.5 rounded-full bg-slate-100"><div className={`h-full rounded-full ${item.color}`} style={{ width: `${view.scoreTotal ? (item.points / view.scoreTotal) * 100 : 0}%` }} /></div></div>)}</div>
            {!view.breakdown.length && <p className="text-sm text-slate-500">No points recorded yet.</p>}
          </div>
        </Card>

        <Card className="p-5 sm:p-6">
          <SectionHeading title="Activity rhythm" description="Weekly recorded activity, recent 12 weeks." />
          <div className="mt-4 flex h-40 items-end gap-2 border-b border-slate-100 pb-2" role="img" aria-label="Bar chart showing weekly activity over the last 12 weeks">
            {view.monthlyBars.map((bar) => <div key={bar.label} className="flex h-full flex-1 flex-col items-center justify-end gap-2"><span className="w-full rounded-t-md bg-violet-400 transition hover:bg-violet-600" style={{ height: `${Math.max(4, (bar.count / maxBar) * 100)}%` }} title={`${bar.count} contributions`} /><span className="text-[9px] text-slate-400">{bar.label}</span></div>)}
          </div>
          <div className="mt-4 flex items-center gap-1.5 text-xs text-emerald-700"><ArrowUpRight size={14} />Based on recorded contribution events</div>
        </Card>
      </section>

      <section className="grid gap-5 xl:grid-cols-[minmax(0,1.15fr)_minmax(320px,0.85fr)]">
        <Card className="p-5 sm:p-6">
          <SectionHeading title="Activity timeline" description="Recent recorded events across your workspace." />
          <div className="mt-5 space-y-0">
            {view.activities.slice(0, 12).map((item, index) => {
              const Icon = index % 2 === 0 ? GitCommitHorizontal : Sparkles;
              return <div key={item.id} className="relative flex gap-3 pb-5 last:pb-0"><span className="relative z-10 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-violet-50 text-violet-700"><Icon size={15} /></span>{index < Math.min(view.activities.length, 12) - 1 && <span className="absolute left-4 top-8 h-full w-px bg-slate-100" />}<div className="min-w-0 flex-1 pt-0.5"><p className="text-sm leading-5 text-slate-700"><span className="font-medium text-slate-900">{item.name}</span> {item.action} <span className="font-medium">{item.target}</span></p><p className="mt-0.5 text-xs text-slate-500">{item.detail}</p></div><span className="shrink-0 pt-1 text-[10px] text-slate-400">{item.time}</span></div>;
            })}
            {!view.activities.length && <p className="text-sm text-slate-500">No recorded activity yet.</p>}
          </div>
        </Card>
        <Card className="overflow-hidden">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4"><div><h3 className="font-semibold text-slate-900">Workspace leaderboard</h3><p className="mt-1 text-xs text-slate-500">Points from recorded contributions</p></div><Trophy size={17} className="text-amber-500" /></div>
          <div className="divide-y divide-slate-100">
            {view.leaderboard.map((person) => <div key={person.username} className={`flex items-center gap-3 px-5 py-3.5 ${person.current ? "bg-violet-50/50" : ""}`}><span className={`w-5 text-center text-xs font-semibold ${person.rank === 1 ? "text-amber-600" : "text-slate-400"}`}>{person.rank}</span><Avatar initials={person.initials} size="sm" /><span className="min-w-0 flex-1"><span className="block truncate text-sm font-medium text-slate-800">{person.name}{person.current && <span className="ml-1.5 text-[10px] font-normal text-violet-700">You</span>}</span><span className="block text-[10px] text-slate-400">@{person.username}</span></span><span className="text-right"><span className="block text-sm font-semibold text-slate-800">{person.points.toLocaleString()}</span><span className="inline-flex items-center gap-0.5 text-[10px] text-emerald-700"><ArrowDownRight size={11} className="rotate-180" />{person.change}</span></span></div>)}
          </div>
          <p className="border-t border-slate-100 px-5 py-3 text-[10px] leading-4 text-slate-400">Only public profiles are ranked by the API.</p>
        </Card>
      </section>

      <section>
        <SectionHeading title="Project analytics" description="Aggregated from your project contribution records." />
        <div className="grid gap-3 sm:grid-cols-3">{view.analytics.map((item) => <Card key={item.label} className="flex items-center justify-between p-4"><div><p className="text-xs text-slate-500">{item.label}</p><p className="mt-1 text-2xl font-semibold tracking-tight text-slate-900">{item.value}</p></div><span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 px-2 py-1 text-[10px] font-medium text-emerald-700"><ArrowUpRight size={12} />{item.change}</span></Card>)}</div>
        {!view.analytics.length && <p className="text-sm text-slate-500">No project analytics available yet.</p>}
      </section>
    </div>
  );
}
