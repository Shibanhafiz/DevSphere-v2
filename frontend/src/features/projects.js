"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { ArrowRight, ExternalLink, FolderKanban, Plus, Search, Users } from "lucide-react";
import { Avatar, Badge, Button, Card, EmptyState, Field, Modal, Notice, SectionHeading } from "@/components/ui";
import { api, errorMessage, initialsFor, label, toIssue, toProject } from "@/lib/api/devsphere-api";
import { useSession } from "@/lib/api/session";

const accents = {
  violet: "bg-violet-500",
  amber: "bg-amber-400",
  emerald: "bg-emerald-500",
  blue: "bg-sky-500",
};

function ProjectCard({ project }) {
  return (
    <Card className="group overflow-hidden transition hover:-translate-y-0.5 hover:border-slate-300 hover:shadow-md">
      <div className={`h-1 ${accents[project.accent] || accents.violet}`} />
      <div className="p-5">
        <div className="flex items-start justify-between gap-3">
          <div className="flex min-w-0 items-center gap-3">
            <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-white ${accents[project.accent] || accents.violet}`}><FolderKanban size={18} /></span>
            <div className="min-w-0"><Link href={`/projects/${project.id}`} className="truncate font-semibold text-slate-900 hover:text-violet-700">{project.name}</Link><p className="mt-0.5 text-xs text-slate-500">{project.category}</p></div>
          </div>
          <Badge>{project.status}</Badge>
        </div>
        <p className="mt-4 min-h-10 text-sm leading-5 text-slate-500">{project.description}</p>
        <div className="mt-4 flex flex-wrap gap-1.5">
          {project.technologies.map((technology) => <span key={technology} className="rounded-md bg-slate-100 px-2 py-1 text-[11px] font-medium text-slate-600">{technology}</span>)}
        </div>
        <div className="mt-5">
          <div className="mb-1.5 flex justify-between text-[11px] text-slate-500"><span>Progress</span><span>{project.progress}%</span></div>
          <div className="h-1.5 rounded-full bg-slate-100"><div className={`h-full rounded-full ${accents[project.accent] || accents.violet}`} style={{ width: `${project.progress}%` }} /></div>
        </div>
        <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
          <div className="flex items-center gap-2 text-xs text-slate-500"><Users size={14} /><span>{project.memberCount} members</span><span className="text-slate-300">·</span><span>{project.issueCount} open issues</span></div>
          <Link href={`/projects/${project.id}`} aria-label={`Open ${project.name}`} className="rounded-lg p-2 text-slate-400 transition hover:bg-slate-100 hover:text-violet-700"><ArrowRight size={16} /></Link>
        </div>
        <p className="mt-2 text-[11px] text-slate-400">Updated {project.updated}</p>
      </div>
    </Card>
  );
}

function useWorkspace() {
  const { user } = useSession();
  const [state, setState] = useState({ projects: [], issues: [], loading: Boolean(user), error: "" });

  const reload = useCallback(() => {
    if (!user) {
      setState({ projects: [], issues: [], loading: false, error: "" });
      return;
    }
    setState((current) => ({ ...current, loading: true, error: "" }));
    Promise.all([api.listProjects(), api.listIssues()])
      .then(([projectPage, issuePage]) => {
        setState({
          projects: projectPage.content,
          issues: issuePage.content.map(toIssue),
          loading: false,
          error: "",
        });
      })
      .catch((requestError) => setState({ projects: [], issues: [], loading: false, error: errorMessage(requestError) }));
  }, [user]);

  useEffect(() => {
    Promise.resolve().then(reload);
  }, [reload]);

  return { ...state, reload };
}

export default function ProjectsPage() {
  const { user } = useSession();
  const { projects, issues, loading, error, reload } = useWorkspace();
  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("All");
  const [showCreate, setShowCreate] = useState(false);
  const [notice, setNotice] = useState("");
  const [formError, setFormError] = useState("");
  const [busy, setBusy] = useState(false);

  const issueStats = useMemo(() => {
    const stats = {};
    issues.forEach((issue) => {
      const entry = (stats[issue.projectId] ||= { total: 0, open: 0, done: 0 });
      entry.total += 1;
      if (["Resolved", "Closed"].includes(issue.status)) entry.done += 1;
      else entry.open += 1;
    });
    return stats;
  }, [issues]);

  const allProjects = projects.map((project) => toProject(project, issueStats));
  const visibleProjects = allProjects.filter((project) => {
    const text = `${project.name} ${project.description} ${project.category} ${project.technologies.join(" ")}`.toLowerCase();
    return text.includes(search.trim().toLowerCase()) && (status === "All" || project.status === status);
  });

  async function createProject(event) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    const name = values.get("name").trim();
    if (name.length < 2) {
      setFormError("Project name must be at least 2 characters.");
      return;
    }
    setBusy(true);
    setFormError("");
    try {
      await api.createProject({
        name,
        description: values.get("description").trim(),
        category: values.get("category") || "General",
        technologies: values.get("technologies").trim(),
        githubUrl: "",
        status: "PLANNING",
      });
      setShowCreate(false);
      setNotice(`“${name}” was created in the database.`);
      reload();
    } catch (requestError) {
      setFormError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  if (!user) return <Card><Notice>Sign in to manage projects.</Notice><div className="p-5"><Button href="/login">Go to sign in</Button></div></Card>;

  return (
    <div className="space-y-6">
      <section className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div><p className="text-sm text-slate-500">A home for the work you&apos;re building together.</p><h2 className="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Projects <span className="text-slate-400">({allProjects.length})</span></h2></div>
        <Button onClick={() => setShowCreate(true)}><Plus size={16} /> Create project</Button>
      </section>
      {notice && <Notice tone="success">{notice}</Notice>}
      {error && <Notice tone="error">{error}</Notice>}
      {loading && <Card><p className="p-6 text-sm text-slate-500">Loading projects…</p></Card>}

      <Card className="p-3 sm:p-4">
        <div className="flex flex-col gap-3 sm:flex-row">
          <label className="relative min-w-0 flex-1">
            <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
            <input aria-label="Search projects" className="form-control pl-9" placeholder="Search projects, technologies..." value={search} onChange={(event) => setSearch(event.target.value)} />
          </label>
          <label className="flex items-center gap-2 text-xs text-slate-500">Status
            <select className="select-control" value={status} onChange={(event) => setStatus(event.target.value)} aria-label="Filter projects by status">
              {["All", "Active", "Planning", "Completed", "On hold"].map((item) => <option key={item}>{item}</option>)}
            </select>
          </label>
        </div>
      </Card>

      <SectionHeading title="All projects" description={`${visibleProjects.length} project${visibleProjects.length === 1 ? "" : "s"} match your filters.`} action={<span className="hidden items-center gap-1 text-xs text-slate-400 sm:inline-flex"><ExternalLink size={13} /> Stored in DevSphere</span>} />
      {visibleProjects.length ? <div className="grid gap-4 md:grid-cols-2 2xl:grid-cols-3">{visibleProjects.map((project) => <ProjectCard key={project.id} project={project} />)}</div> : !loading && <Card><EmptyState title="No projects found" description="Create a project or try a different search." action={<Button variant="secondary" onClick={() => { setSearch(""); setStatus("All"); }}>Clear filters</Button>} /></Card>}

      {showCreate && (
        <Modal title="Create a project" description="Set up a space for your team's next piece of work." onClose={() => setShowCreate(false)}>
          <form onSubmit={createProject} className="space-y-4">
            <Field label="Project name" id="project-name" name="name" placeholder="e.g. Atlas design system" required maxLength={150} />
            <label className="block text-sm font-medium text-slate-700">Description<textarea name="description" rows={3} maxLength={5000} className="form-control mt-1.5 resize-y" placeholder="What are you building?" /></label>
            <div className="grid gap-4 sm:grid-cols-2">
              <label className="block text-sm font-medium text-slate-700">Category<select name="category" className="select-control mt-1.5 w-full"><option>Developer tools</option><option>Productivity</option><option>Open source</option><option>Documentation</option><option>General</option></select></label>
              <Field label="Technologies" id="project-tech" name="technologies" placeholder="Java, React" maxLength={500} />
            </div>
            {formError && <p role="alert" className="text-sm text-rose-600">{formError}</p>}
            <div className="flex justify-end gap-2 border-t border-slate-100 pt-4"><Button variant="secondary" onClick={() => setShowCreate(false)}>Cancel</Button><Button type="submit" disabled={busy}>{busy ? "Creating…" : "Create project"}</Button></div>
          </form>
        </Modal>
      )}
    </div>
  );
}

export function ProjectDetailsPage({ projectId }) {
  const { user } = useSession();
  const [raw, setRaw] = useState(null);
  const [members, setMembers] = useState([]);
  const [issueStats, setIssueStats] = useState({ total: 0, open: 0, done: 0 });
  const [fileCount, setFileCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showEdit, setShowEdit] = useState(false);
  const [showInvite, setShowInvite] = useState(false);
  const [notice, setNotice] = useState("");
  const [formError, setFormError] = useState("");

  const load = useCallback(() => {
    if (!user) return;
    setLoading(true);
    Promise.all([
      api.getProject(projectId),
      api.listMembers(projectId),
      api.listIssues(),
      api.listProjectFiles(projectId),
    ])
      .then(([project, projectMembers, issues, files]) => {
        const stats = { total: 0, open: 0, done: 0 };
        issues.content.filter((issue) => String(issue.projectId) === projectId).forEach((issue) => {
          stats.total += 1;
          if (["RESOLVED", "CLOSED"].includes(issue.status)) stats.done += 1;
          else stats.open += 1;
        });
        setRaw(project);
        setMembers(projectMembers);
        setIssueStats(stats);
        setFileCount(files.content.length);
        setError("");
        setLoading(false);
      })
      .catch((requestError) => {
        setError(errorMessage(requestError));
        setLoading(false);
      });
  }, [projectId, user]);

  useEffect(() => {
    Promise.resolve().then(load);
  }, [load]);

  const project = raw ? toProject(raw, { [raw.id]: issueStats }) : null;

  async function saveProject(event) {
    event.preventDefault();
    const values = new FormData(event.currentTarget);
    const name = values.get("name").trim();
    if (name.length < 2) return;
    try {
      const updated = await api.updateProject(projectId, {
        name,
        description: values.get("description").trim(),
        category: raw.category || "General",
        technologies: raw.technologies || "",
        githubUrl: raw.githubUrl || "",
        status: values.get("status").toUpperCase().replace(" ", "_"),
      });
      setRaw(updated);
      setShowEdit(false);
      setNotice("Project details saved to the database.");
    } catch (requestError) {
      setFormError(errorMessage(requestError));
    }
  }

  async function inviteMember(event) {
    event.preventDefault();
    const identity = new FormData(event.currentTarget).get("identity").trim();
    setFormError("");
    try {
      await api.addMember(projectId, identity);
      setMembers(await api.listMembers(projectId));
      setShowInvite(false);
      setNotice(`${identity} was added to this project.`);
    } catch (requestError) {
      setFormError(errorMessage(requestError));
    }
  }

  if (!user) return <Card><Notice>Sign in to view project details.</Notice><div className="p-5"><Button href="/login">Go to sign in</Button></div></Card>;
  if (loading) return <Card><p className="p-6 text-sm text-slate-500">Loading project…</p></Card>;
  if (error || !project) return <Card><Notice tone="error">{error || "Project was not found."}</Notice><div className="p-5"><Button href="/projects">Back to projects</Button></div></Card>;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-2 text-xs text-slate-400"><Link href="/projects" className="hover:text-slate-700">Projects</Link><span>/</span><span className="text-slate-600">{project.name}</span></div>
      {notice && <Notice tone="success">{notice}</Notice>}
      <Card className="overflow-hidden">
        <div className={`h-1.5 ${accents[project.accent]}`} />
        <div className="p-5 sm:p-7">
          <div className="flex flex-col justify-between gap-5 sm:flex-row">
            <div className="flex items-start gap-4">
              <span className={`flex h-12 w-12 shrink-0 items-center justify-center rounded-xl text-white ${accents[project.accent]}`}><FolderKanban size={21} /></span>
              <div><div className="flex flex-wrap items-center gap-2"><h2 className="text-2xl font-semibold tracking-tight text-slate-950">{project.name}</h2><Badge>{project.status}</Badge></div><p className="mt-1.5 text-sm text-slate-500">{project.description}</p><p className="mt-2 text-xs text-slate-400">{project.category} · Updated {project.updated}</p></div>
            </div>
            <Button variant="secondary" onClick={() => { setFormError(""); setShowEdit(true); }}>Edit project</Button>
          </div>
          <div className="mt-6 flex flex-wrap gap-2">{project.technologies.map((technology) => <span key={technology} className="rounded-md bg-slate-100 px-2.5 py-1.5 text-xs font-medium text-slate-600">{technology}</span>)}</div>
          <div className="mt-6 grid gap-4 border-t border-slate-100 pt-5 sm:grid-cols-3">
            <div><p className="text-xs text-slate-500">Issue progress</p><p className="mt-1 text-lg font-semibold text-slate-900">{project.progress}%</p><div className="mt-2 h-1.5 rounded-full bg-slate-100"><div className={`h-full rounded-full ${accents[project.accent]}`} style={{ width: `${project.progress}%` }} /></div></div>
            <div><p className="text-xs text-slate-500">Open issues</p><p className="mt-1 text-lg font-semibold text-slate-900">{issueStats.open}</p><Link className="mt-1 inline-flex text-xs font-medium text-violet-700 hover:text-violet-900" href="/issues">Review issue tracker <ArrowRight size={13} className="ml-1" /></Link></div>
            <div><p className="text-xs text-slate-500">Project files</p><p className="mt-1 text-lg font-semibold text-slate-900">{fileCount}</p><Link className="mt-1 inline-flex text-xs font-medium text-violet-700 hover:text-violet-900" href={`/projects/${project.id}/files`}>Browse files <ArrowRight size={13} className="ml-1" /></Link></div>
          </div>
        </div>
      </Card>

      <section className="grid gap-5 lg:grid-cols-[minmax(0,1.35fr)_minmax(280px,0.8fr)]">
        <Card className="p-5">
          <SectionHeading title="Project workspace" description="Jump into the work your team is doing." />
          <div className="grid gap-3 sm:grid-cols-2">
            <Link href={`/projects/${project.id}/files`} className="rounded-xl border border-slate-200 p-4 transition hover:border-violet-200 hover:bg-violet-50/40"><span className="text-sm font-semibold text-slate-800">Files & resources</span><p className="mt-1 text-xs text-slate-500">Browse shared project files and notes.</p><span className="mt-3 inline-flex text-xs font-medium text-violet-700">Open files <ArrowRight size={13} className="ml-1" /></span></Link>
            <Link href="/issues" className="rounded-xl border border-slate-200 p-4 transition hover:border-violet-200 hover:bg-violet-50/40"><span className="text-sm font-semibold text-slate-800">Issues</span><p className="mt-1 text-xs text-slate-500">Review bugs, tasks and feature requests.</p><span className="mt-3 inline-flex text-xs font-medium text-violet-700">Open issues <ArrowRight size={13} className="ml-1" /></span></Link>
          </div>
        </Card>
        <Card className="p-5">
          <SectionHeading title="Members" description={`${members.length} collaborators`} action={<Button size="small" variant="subtle" onClick={() => { setFormError(""); setShowInvite(true); }}>Invite</Button>} />
          <div className="space-y-3">{members.map((member) => <div key={member.id} className="flex items-center gap-3"><Avatar initials={initialsFor(member.fullName)} size="sm" /><span className="min-w-0 flex-1"><span className="block text-sm font-medium text-slate-800">{member.fullName}</span><span className="block text-xs text-slate-500">@{member.username}</span></span><span className="text-xs text-slate-500">{label(member.role)}</span></div>)}</div>
          {!members.length && <p className="text-xs text-slate-500">No members have been added.</p>}
        </Card>
      </section>

      {showEdit && <Modal title="Edit project" description="Changes are saved to the DevSphere database." onClose={() => setShowEdit(false)}>
        <form className="space-y-4" onSubmit={saveProject}>
          <Field label="Project name" id="edit-project-name" name="name" defaultValue={project.name} maxLength={150} required />
          <label className="block text-sm font-medium text-slate-700">Description<textarea className="form-control mt-1.5 resize-y" name="description" rows={3} defaultValue={project.description} maxLength={5000} /></label>
          <label className="block text-sm font-medium text-slate-700">Status<select className="select-control mt-1.5 w-full" name="status" defaultValue={raw.status}><option value="PLANNING">Planning</option><option value="ACTIVE">Active</option><option value="COMPLETED">Completed</option><option value="ON_HOLD">On hold</option></select></label>
          {formError && <p role="alert" className="text-sm text-rose-600">{formError}</p>}
          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4"><Button variant="secondary" onClick={() => setShowEdit(false)}>Cancel</Button><Button type="submit">Save changes</Button></div>
        </form>
      </Modal>}

      {showInvite && <Modal title="Add a member" description="Enter an existing DevSphere username or email address." onClose={() => setShowInvite(false)}>
        <form className="space-y-4" onSubmit={inviteMember}>
          <Field label="Username or email" id="invite-member" name="identity" required maxLength={254} placeholder="jamielee" />
          {formError && <p role="alert" className="text-sm text-rose-600">{formError}</p>}
          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4"><Button variant="secondary" onClick={() => setShowInvite(false)}>Cancel</Button><Button type="submit">Add member</Button></div>
        </form>
      </Modal>}
    </div>
  );
}
