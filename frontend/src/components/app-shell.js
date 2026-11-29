"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import {
  Activity,
  Bell,
  ChevronDown,
  CircleHelp,
  Command,
  FolderKanban,
  LayoutDashboard,
  LogOut,
  Menu,
  Plus,
  Settings2,
  UserRound,
  X,
} from "lucide-react";
import { Avatar, Notice } from "./ui";
import { useSession } from "@/lib/api/session";
import { api, initialsFor, toProject } from "@/lib/api/devsphere-api";

const navigation = [
  { label: "Overview", href: "/", icon: LayoutDashboard },
  { label: "Projects", href: "/projects", icon: FolderKanban },
  { label: "Issues", href: "/issues", icon: CircleHelp },
  { label: "Contributions", href: "/contributions", icon: Activity },
];

const utilityNavigation = [
  { label: "My profile", href: "/profile", icon: UserRound },
  { label: "Settings", href: "/profile", icon: Settings2 },
];

const pageNames = {
  "/": "Overview",
  "/projects": "Projects",
  "/issues": "Issues",
  "/contributions": "Contributions",
  "/profile": "My profile",
  "/login": "Welcome back",
  "/register": "Create your account",
};

function isActive(pathname, href) {
  return href === "/" ? pathname === "/" : pathname === href || pathname.startsWith(`${href}/`);
}

export default function AppShell({ children }) {
  const pathname = usePathname();
  const router = useRouter();
  const { user, loading, logout } = useSession();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [projects, setProjects] = useState([]);
  const [issueCount, setIssueCount] = useState(0);
  const [notice, setNotice] = useState("");

  useEffect(() => {
    if (!user) {
      setProjects([]);
      setIssueCount(0);
      return;
    }
    let active = true;
    Promise.all([api.listProjects(), api.listIssues()])
      .then(([projectPage, issuePage]) => {
        if (!active) return;
        setProjects(projectPage.content.map((project) => toProject(project)));
        setIssueCount(issuePage.content.filter((issue) => ["OPEN", "IN_PROGRESS"].includes(issue.status)).length);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [user]);

  if (pathname === "/login" || pathname === "/register") return children;

  const title =
    pageNames[pathname] ||
    (pathname.startsWith("/projects/") ? "Project workspace" : pathname.startsWith("/issues/") ? "Issue details" : "DevSphere");
  const initials = user ? initialsFor(user.fullName) : "DS";

  async function signOut() {
    await logout();
    setNotice("You have been signed out.");
    router.push("/login");
  }

  return (
    <div className="min-h-screen bg-[#f7f8fa] text-slate-900">
      {sidebarOpen && <button aria-label="Close navigation" className="fixed inset-0 z-30 bg-slate-950/30 md:hidden" onClick={() => setSidebarOpen(false)} />}
      <aside className={`fixed inset-y-0 left-0 z-40 flex w-[260px] flex-col border-r border-slate-200/80 bg-white transition-transform duration-200 md:translate-x-0 ${sidebarOpen ? "translate-x-0" : "-translate-x-full"}`}>
        <div className="flex h-[68px] items-center justify-between border-b border-slate-100 px-5">
          <Link href="/" className="flex items-center gap-2.5" onClick={() => setSidebarOpen(false)}>
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-950 text-white"><Command size={17} strokeWidth={2.2} /></span>
            <span className="text-[15px] font-semibold tracking-tight text-slate-950">dev<span className="text-violet-600">sphere</span></span>
          </Link>
          <button className="rounded-lg p-2 text-slate-400 hover:bg-slate-100 md:hidden" onClick={() => setSidebarOpen(false)} aria-label="Close navigation"><X size={18} /></button>
        </div>

        <div className="px-3 pt-5">
          {user ? (
            <div className="flex w-full items-center gap-3 rounded-xl border border-slate-200/80 p-2.5">
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-violet-50 text-sm font-semibold text-violet-700">{initials}</span>
              <span className="min-w-0 flex-1"><span className="block truncate text-sm font-medium text-slate-800">{user.fullName}&apos;s workspace</span><span className="block text-xs text-slate-500">Personal workspace</span></span>
              <ChevronDown size={15} className="text-slate-400" />
            </div>
          ) : (
            <Link href="/login" className="flex w-full items-center justify-center rounded-xl bg-slate-950 px-3 py-2.5 text-sm font-medium text-white hover:bg-slate-800">Sign in to continue</Link>
          )}
        </div>

        <nav className="flex-1 px-3 pt-6" aria-label="Main navigation">
          <p className="px-3 pb-2 text-[10px] font-semibold uppercase tracking-[0.12em] text-slate-400">Workspace</p>
          <div className="space-y-1">
            {navigation.map(({ label: itemLabel, href, icon: Icon }) => (
              <Link key={href} href={href} onClick={() => setSidebarOpen(false)} className={`flex h-10 items-center gap-3 rounded-lg px-3 text-sm transition ${isActive(pathname, href) ? "bg-violet-50 font-medium text-violet-700" : "text-slate-600 hover:bg-slate-50 hover:text-slate-900"}`}>
                <Icon size={17} strokeWidth={1.8} /><span className="flex-1">{itemLabel}</span>
                {itemLabel === "Issues" && issueCount > 0 && <span className="rounded-md bg-white px-1.5 py-0.5 text-[10px] text-slate-500 ring-1 ring-slate-200">{issueCount}</span>}
              </Link>
            ))}
          </div>

          <div className="mb-2 mt-8 flex items-center justify-between px-3">
            <p className="text-[10px] font-semibold uppercase tracking-[0.12em] text-slate-400">Your projects</p>
            <Link href="/projects" aria-label="Create or view projects" className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"><Plus size={15} /></Link>
          </div>
          <div className="space-y-1">
            {projects.slice(0, 5).map((project) => (
              <Link key={project.id} href={`/projects/${project.id}`} onClick={() => setSidebarOpen(false)} className="flex h-9 items-center gap-3 rounded-lg px-3 text-sm text-slate-600 hover:bg-slate-50 hover:text-slate-900">
                <span className="h-2 w-2 rounded-full bg-violet-500" /><span className="truncate">{project.name}</span>
              </Link>
            ))}
            {user && !projects.length && <p className="px-3 text-xs text-slate-400">No projects yet</p>}
          </div>

          <p className="mb-2 mt-8 px-3 text-[10px] font-semibold uppercase tracking-[0.12em] text-slate-400">Personal</p>
          <div className="space-y-1">
            {utilityNavigation.map(({ label: itemLabel, href, icon: Icon }) => (
              <Link key={itemLabel} href={href} onClick={() => setSidebarOpen(false)} className={`flex h-10 items-center gap-3 rounded-lg px-3 text-sm transition ${isActive(pathname, href) ? "bg-violet-50 font-medium text-violet-700" : "text-slate-600 hover:bg-slate-50 hover:text-slate-900"}`}>
                <Icon size={17} strokeWidth={1.8} />{itemLabel}
              </Link>
            ))}
          </div>
        </nav>

        <div className="p-3">
          {user ? (
            <button type="button" onClick={signOut} className="flex w-full items-center gap-3 rounded-lg p-2 text-left hover:bg-slate-50">
              <Avatar initials={initials} />
              <span className="min-w-0 flex-1"><span className="block truncate text-sm font-medium text-slate-800">{user.fullName}</span><span className="block truncate text-xs text-slate-500">@{user.username}</span></span>
              <LogOut size={15} className="text-slate-400" />
            </button>
          ) : (
            <Link href="/login" className="flex items-center gap-3 rounded-lg p-2 hover:bg-slate-50"><Avatar initials="DS" /><span className="text-sm text-slate-600">Sign in</span></Link>
          )}
        </div>
      </aside>

      <div className="min-h-screen md:pl-[260px]">
        <header className="sticky top-0 z-20 flex h-[68px] items-center justify-between border-b border-slate-200/80 bg-white/90 px-4 backdrop-blur-md sm:px-7">
          <div className="flex items-center gap-3">
            <button type="button" onClick={() => setSidebarOpen(true)} aria-label="Open navigation" className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 md:hidden"><Menu size={19} /></button>
            <h1 className="text-sm font-semibold text-slate-800">{title}</h1>
            <span className="hidden text-slate-300 sm:inline">/</span>
            <span className="hidden text-xs text-slate-500 sm:inline">{user ? "Personal workspace" : "Sign in required"}</span>
          </div>
          <div className="flex items-center gap-2">
            <span className="hidden rounded-full border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-[11px] font-medium text-emerald-800 sm:inline-flex">Live data</span>
            <button type="button" onClick={() => setNotice(user ? "You are all caught up." : "Sign in to see your notifications.")} aria-label="Notifications" className="relative rounded-lg p-2 text-slate-500 transition hover:bg-slate-100">
              <Bell size={18} strokeWidth={1.8} /><span className="absolute right-2 top-2 h-1.5 w-1.5 rounded-full bg-violet-500 ring-2 ring-white" />
            </button>
            {user ? <Link href="/profile" className="ml-1 rounded-full focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-violet-500"><Avatar initials={initials} size="sm" /></Link> : <Link href="/login" className="ml-1 text-xs font-medium text-violet-700 hover:text-violet-900">Sign in</Link>}
          </div>
        </header>
        <main className="mx-auto max-w-[1440px] px-4 pb-12 pt-5 sm:px-7 sm:pt-7 lg:px-9">
          {!loading && !user && pathname !== "/login" && pathname !== "/register" && (
            <Notice tone="warning" className="mb-6">Sign in with a DevSphere account to load live projects, issues, and contributions from the database.</Notice>
          )}
          {notice && <div className="mb-5"><Notice>{notice}</Notice><button className="mt-1 text-xs text-slate-500 underline" onClick={() => setNotice("")}>Dismiss</button></div>}
          {children}
        </main>
      </div>
    </div>
  );
}
