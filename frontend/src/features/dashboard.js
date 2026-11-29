"use client";

import Link from "next/link";
import { useEffect, useMemo, useState } from "react";
import {
  ArrowDownRight,
  ArrowRight,
  ArrowUpRight,
  CircleCheck,
  CirclePlus,
  Code2,
  FileText,
  Layers3,
  MessageSquareText,
  Plus,
  Sparkles,
} from "lucide-react";
import Heatmap from "@/components/heatmap";
import { Avatar, Badge, Button, Card, Notice, SectionHeading } from "@/components/ui";
import {
  api,
  errorMessage,
  toActivities,
  toBreakdown,
  toHeatmapWeeks,
  toIssue,
  toProfile,
  toProject,
} from "@/lib/api/devsphere-api";
import { useSession } from "@/lib/api/session";

const iconMap = {
  "created a project": CirclePlus,
  "resolved an issue": CircleCheck,
  "commented on an issue": FileText,
  "opened an issue": Layers3,
};

export default function DashboardPage() {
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
      api.getProfile(),
      api.listProjects(),
      api.listIssues(),
      api.contributionSummary(),
      api.contributionRecent(),
      api.contributionHeatmap(),
      api.leaderboard(),
    ])
      .then(([profile, projects, issues, summary, recent, heatmap, leaderboard]) => {
        if (!active) return;
        setData({ profile, projects, issues, summary, recent, heatmap, leaderboard });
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
    const projects = data.projects.content.map((project) => toProject(project));
    const issues = data.issues.content.map((issue) => toIssue(issue));
    const issueStats = {};
    issues.forEach((issue) => {
      const stats = (issueStats[issue.projectId] ||= { total: 0, open: 0, done: 0 });
      stats.total += 1;
      if (["Resolved", "Closed"].includes(issue.status)) stats.done += 1;
      else stats.open += 1;
    });
    const withStats = projects.map((project) => toProject(data.projects.content.find((item) => String(item.id) === project.id), issueStats));
    return {
      profile: toProfile(data.profile),
      projects: withStats,
      issues,
      issueStats,
      activities: toActivities(data.recent, withStats),
      heatmap: toHeatmapWeeks(data.heatmap),
      breakdown: toBreakdown(data.summary.breakdown).slice(0, 3),
      totalPoints: data.summary.totalPoints,
      activeProjects: withStats.filter((project) => project.status === "Active").length,
      resolvedIssues: issues.filter((issue) => ["Resolved", "Closed"].includes(issue.status)).length,
      members: data.leaderboard.totalElements,
    };
  }, [data]);

  if (!user) {
    return <Card><Notice>Sign in to see your workspace overview backed by live data.</Notice><div className="p-5"><Button href="/login">Go to sign in</Button></div></Card>;
  }
  if (error) return <Card><Notice tone="error">{error}</Notice></Card>;
  if (!view) return <Card><p className="p-6 text-sm text-slate-500">Loading your workspace…</p></Card>;

  const statCards = [
    { label: "Active projects", value: view.activeProjects, change: `${view.projects.length} total`, icon: Layers3, tone: "violet" },
    { label: "Issues resolved", value: view.resolvedIssues, change: `${view.issues.length} tracked`, icon: CircleCheck, tone: "emerald" },
    { label: "Contribution score", value: view.totalPoints.toLocaleString(), change: "Recorded points", icon: Sparkles, tone: "amber" },
    { label: "Team members", value: view.members, change: "Public collaborators", icon: Code2, tone: "blue" },
  ];

  const today = new Date().toLocaleDateString(undefined, { weekday: "long", month: "long", day: "numeric", year: "numeric" });

  return (
    <div className="space-y-7">
      <section className="flex flex-col justify-between gap-5 sm:flex-row sm:items-end">
        <div>
          <p className="mb-2 flex items-center gap-1.5 text-sm font-medium text-violet-700"><Sparkles size={15} /> {today}</p>
          <h2 className="text-[26px] font-semibold tracking-[-0.04em] text-slate-950 sm:text-3xl">Good to see you, {view.profile.name.split(" ")[0]} <span aria-hidden="true">✦</span></h2>
          <p className="mt-2 text-sm text-slate-500">Here&apos;s what&apos;s happening across your workspace.</p>
        </div>
        <div className="flex gap-2">
          <Button variant="secondary" href="/issues"><Plus size={16} /> New issue</Button>
          <Button href="/projects"><CirclePlus size={16} /> New project</Button>
        </div>
      </section>

      <section className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4" aria-label="Developer statistics">
        {statCards.map(({ label, value, change, icon: Icon, tone }) => (
          <Card key={label} className="p-4 sm:p-5">
            <div className="flex items-start justify-between">
              <span className="text-sm font-medium text-slate-500">{label}</span>
              <span className={`flex h-8 w-8 items-center justify-center rounded-lg ${tone === "violet" ? "bg-violet-50 text-violet-700" : tone === "emerald" ? "bg-emerald-50 text-emerald-700" : tone === "amber" ? "bg-amber-50 text-amber-700" : "bg-sky-50 text-sky-700"}`}><Icon size={16} /></span>
            </div>
            <p className="mt-3 text-[26px] font-semibold tracking-[-0.04em] text-slate-950">{value}</p>
            <p className="mt-1 flex items-center gap-1 text-xs text-slate-500"><ArrowUpRight size={13} className="text-emerald-600" />{change}</p>
          </Card>
        ))}
      </section>

      <section className="grid gap-5 xl:grid-cols-[minmax(0,1.6fr)_minmax(300px,0.9fr)]">
        <Card className="overflow-hidden">
          <div className="flex flex-wrap items-start justify-between gap-3 border-b border-slate-100 px-5 py-4">
            <div>
              <h2 className="font-semibold tracking-tight text-slate-900">Your contributions</h2>
              <p className="mt-1 text-xs text-slate-500">A year of recorded work, one day at a time.</p>
            </div>
            <Link href="/contributions" className="inline-flex items-center gap-1 text-xs font-medium text-violet-700 hover:text-violet-900">View insights <ArrowRight size={14} /></Link>
          </div>
          <div className="p-5">
            <div className="mb-4 flex items-end justify-between">
              <div><p className="text-2xl font-semibold tracking-tight text-slate-950">{view.totalPoints.toLocaleString()}</p><p className="text-xs text-slate-500">points recorded</p></div>
              <div className="text-right"><p className="text-sm font-semibold text-slate-800">{view.activities.length} recent events</p><p className="text-xs text-slate-500">From your activity log</p></div>
            </div>
            <Heatmap weeks={view.heatmap} compact />
            <div className="mt-4 flex items-center justify-between text-[10px] text-slate-400"><span>Less</span><div className="flex gap-1">{["bg-slate-100", "bg-emerald-100", "bg-emerald-300", "bg-emerald-500", "bg-emerald-700"].map((item) => <span key={item} className={`h-2.5 w-2.5 rounded-[2px] ${item}`} />)}</div><span>More</span></div>
          </div>
        </Card>

        <Card className="p-5">
          <div className="flex items-start justify-between">
            <div><p className="text-sm font-medium text-slate-500">Contribution score</p><p className="mt-2 text-3xl font-semibold tracking-[-0.04em] text-slate-950">{view.totalPoints.toLocaleString()}</p><p className="mt-1 text-xs text-slate-500">Recorded points</p></div>
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-50 text-amber-600"><Sparkles size={18} /></div>
          </div>
          <div className="mt-6 space-y-4">
            {view.breakdown.map((item) => (
              <div key={item.label}>
                <div className="mb-1.5 flex justify-between text-xs"><span className="text-slate-600">{item.label}</span><span className="font-medium text-slate-700">{item.points} pts</span></div>
                <div className="h-1.5 overflow-hidden rounded-full bg-slate-100"><div className={`h-full rounded-full ${item.color}`} style={{ width: `${view.totalPoints ? (item.points / view.totalPoints) * 100 : 0}%` }} /></div>
              </div>
            ))}
            {!view.breakdown.length && <p className="text-xs text-slate-500">No contribution events recorded yet.</p>}
          </div>
          <Link href="/contributions" className="mt-6 flex items-center justify-center gap-1 border-t border-slate-100 pt-4 text-xs font-medium text-slate-600 hover:text-violet-700">See score breakdown <ArrowRight size={14} /></Link>
        </Card>
      </section>

      <section className="grid gap-5 xl:grid-cols-[minmax(0,1.5fr)_minmax(300px,0.9fr)]">
        <div>
          <SectionHeading title="Recent projects" description="A quick look at the work in motion." action={<Button variant="subtle" size="small" href="/projects">All projects <ArrowRight size={14} /></Button>} />
          <div className="grid gap-3 md:grid-cols-2">
            {view.projects.slice(0, 3).map((project) => (
              <Link key={project.id} href={`/projects/${project.id}`} className="group rounded-xl border border-slate-200/80 bg-white p-4 shadow-[0_1px_2px_rgba(15,23,42,0.03)] transition hover:-translate-y-0.5 hover:border-slate-300 hover:shadow-md">
                <div className="flex items-start justify-between"><span className="h-3 w-3 rounded-full bg-violet-500" /><Badge>{project.status}</Badge></div>
                <h3 className="mt-4 font-semibold text-slate-900 group-hover:text-violet-700">{project.name}</h3>
                <p className="mt-1 min-h-10 text-xs leading-5 text-slate-500">{project.description}</p>
                <div className="mt-4 flex items-center justify-between">
                  <span className="text-[11px] text-slate-500">{project.memberCount} members · {project.issueCount} open issues</span>
                  <span className="text-[11px] text-slate-400">{project.updated}</span>
                </div>
              </Link>
            ))}
            {!view.projects.length && <p className="text-sm text-slate-500">No projects yet. Create one to get started.</p>}
          </div>
        </div>

        <Card className="p-5">
          <SectionHeading title="Recent activity" description="Small wins across your team." action={<ArrowDownRight size={15} className="text-slate-400" />} />
          <div className="space-y-5">
            {view.activities.slice(0, 4).map((item) => {
              const Icon = iconMap[item.action] || Sparkles;
              return (
                <div className="flex gap-3" key={item.id}>
                  <div className="relative"><Avatar initials={item.initials} size="sm" /><span className="absolute -bottom-1 -right-1 flex h-4 w-4 items-center justify-center rounded-full bg-white text-violet-600 ring-1 ring-white"><Icon size={11} /></span></div>
                  <div className="min-w-0 flex-1">
                    <p className="text-xs leading-5 text-slate-600"><span className="font-medium text-slate-800">{item.name}</span> {item.action} <span className="font-medium">{item.target}</span></p>
                    <p className="truncate text-xs text-slate-500">{item.detail}</p>
                    <p className="mt-1 text-[10px] text-slate-400">{item.time}</p>
                  </div>
                </div>
              );
            })}
            {!view.activities.length && <p className="text-sm text-slate-500">No activity recorded yet.</p>}
          </div>
          <Link href="/contributions" className="mt-5 flex items-center justify-center gap-1 border-t border-slate-100 pt-4 text-xs font-medium text-slate-600 hover:text-violet-700">View activity timeline <ArrowRight size={14} /></Link>
        </Card>
      </section>

      <section>
        <SectionHeading title="Needs your attention" description="Open threads to keep the team moving." action={<Button variant="secondary" size="small" href="/issues">Open issue tracker <ArrowRight size={14} /></Button>} />
        <Card className="divide-y divide-slate-100">
          {view.issues.filter((issue) => ["Open", "In progress"].includes(issue.status)).slice(0, 3).map((issue) => (
            <Link key={issue.id} href={`/issues/${issue.id}`} className="flex flex-wrap items-center gap-x-3 gap-y-2 px-4 py-3.5 transition hover:bg-slate-50 sm:px-5">
              <span className="font-mono text-xs text-slate-400">{issue.ref}</span><span className="min-w-0 flex-1 truncate text-sm font-medium text-slate-800">{issue.title}</span><Badge>{issue.priority}</Badge><Badge>{issue.status}</Badge><Avatar initials={issue.initials} size="sm" />
            </Link>
          ))}
          {!view.issues.some((issue) => ["Open", "In progress"].includes(issue.status)) && <p className="p-5 text-sm text-slate-500">No open issues. Nice work.</p>}
        </Card>
      </section>

      <Card className="flex flex-col items-start justify-between gap-4 overflow-hidden bg-gradient-to-r from-[#f3efff] via-white to-white p-5 sm:flex-row sm:items-center sm:px-7">
        <div className="flex items-start gap-3"><span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-white text-violet-700 shadow-sm"><MessageSquareText size={18} /></span><div><h2 className="font-semibold text-slate-900">A profile that tells your story</h2><p className="mt-1 text-sm text-slate-500">Add a few details so collaborators know what you&apos;re great at.</p></div></div>
        <Button variant="secondary" href="/profile">Complete profile <ArrowRight size={15} /></Button>
      </Card>
    </div>
  );
}
