"use client";

import Link from "next/link";
import { useCallback, useEffect, useMemo, useState } from "react";
import { ArrowRight, Bug, CircleDot, Plus, Search, Sparkles } from "lucide-react";
import { Avatar, Badge, Button, Card, EmptyState, Field, Modal, Notice, SectionHeading } from "@/components/ui";
import {
  api,
  errorMessage,
  initialsFor,
  label,
  relativeTime,
  toComment,
  toIssue,
  toProject,
} from "@/lib/api/devsphere-api";
import { useSession } from "@/lib/api/session";

const typeIcon = { Bug, Task: CircleDot, Feature: Sparkles };
const issueStatuses = ["Open", "In progress", "Resolved", "Closed"];
const statusEnums = {
  Open: "OPEN",
  "In progress": "IN_PROGRESS",
  Resolved: "RESOLVED",
  Closed: "CLOSED",
};
const transitions = {
  OPEN: ["OPEN", "IN_PROGRESS"],
  IN_PROGRESS: ["OPEN", "IN_PROGRESS", "RESOLVED"],
  RESOLVED: ["OPEN", "RESOLVED", "CLOSED"],
  CLOSED: ["OPEN", "CLOSED"],
};

function IssueRow({ issue, onStatusChange }) {
  const Icon = typeIcon[issue.type] || CircleDot;
  const options = transitions[issue.statusEnum] || ["OPEN"];
  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-2 px-4 py-4 transition hover:bg-slate-50/70 sm:px-5">
      <span className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${issue.type === "Bug" ? "bg-rose-50 text-rose-600" : issue.type === "Feature" ? "bg-violet-50 text-violet-600" : "bg-sky-50 text-sky-600"}`}><Icon size={16} /></span>
      <div className="min-w-[180px] flex-1">
        <Link href={`/issues/${issue.id}`} className="block truncate text-sm font-medium text-slate-800 hover:text-violet-700">{issue.title}</Link>
        <p className="mt-1 flex items-center gap-2 text-[11px] text-slate-400"><span className="font-mono">{issue.ref}</span><span>·</span><span>{issue.updated}</span></p>
      </div>
      <Badge>{issue.type}</Badge>
      <Badge>{issue.priority}</Badge>
      <label className="sr-only" htmlFor={`status-${issue.id}`}>Change status for {issue.title}</label>
      <select id={`status-${issue.id}`} className="select-control h-9 min-h-9 w-[118px] text-xs" value={issue.status} onChange={(event) => onStatusChange(issue, event.target.value)}>
        {options.map((value) => {
          const display = issueStatuses.find((name) => statusEnums[name] === value);
          return <option key={value} value={display}>{display}</option>;
        })}
      </select>
      <Avatar initials={issue.initials} size="sm" />
    </div>
  );
}

export default function IssuesPage() {
  const { user } = useSession();
  const [issues, setIssues] = useState([]);
  const [projects, setProjects] = useState([]);
  const [membersByProject, setMembersByProject] = useState({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [type, setType] = useState("All types");
  const [status, setStatus] = useState("All statuses");
  const [showCreate, setShowCreate] = useState(false);
  const [selectedProjectId, setSelectedProjectId] = useState("");
  const [notice, setNotice] = useState("");
  const [formError, setFormError] = useState("");

  const load = useCallback(() => {
    if (!user) return;
    setLoading(true);
    Promise.all([api.listIssues(), api.listProjects()])
      .then(async ([issuePage, projectPage]) => {
        setIssues(issuePage.content.map(toIssue));
        setProjects(projectPage.content.map(toProject));
        const memberEntries = await Promise.all(
          projectPage.content.map(async (project) => [project.id, await api.listMembers(project.id)]),
        );
        setMembersByProject(Object.fromEntries(memberEntries));
        setError("");
        setLoading(false);
      })
      .catch((requestError) => {
        setError(errorMessage(requestError));
        setLoading(false);
      });
  }, [user]);

  useEffect(() => {
    Promise.resolve().then(load);
  }, [load]);

  const visible = useMemo(() => issues.filter((issue) => {
    const text = `${issue.ref} ${issue.title} ${issue.description}`.toLowerCase();
    return text.includes(search.trim().toLowerCase())
      && (type === "All types" || issue.type === type)
      && (status === "All statuses" || issue.status === status);
  }), [issues, search, type, status]);

  async function changeStatus(issue, displayStatus) {
    const nextStatus = statusEnums[displayStatus];
    setFormError("");
    try {
      const updated = await api.updateIssue(issue.id, { status: nextStatus });
      setIssues((current) => current.map((item) => (item.id === issue.id ? toIssue(updated) : item)));
      setNotice(`Issue ${updated.id} moved to ${label(updated.status)}.`);
    } catch (requestError) {
      setNotice(errorMessage(requestError));
    }
  }

  async function createIssue(event) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const title = data.get("title").trim();
    if (title.length < 4) {
      setFormError("Add a title with at least 4 characters.");
      return;
    }
    const projectId = data.get("projectId");
    setFormError("");
    try {
      const created = await api.createIssue(projectId, {
        title,
        description: data.get("description").trim(),
        issueType: data.get("type").toUpperCase(),
        priority: data.get("priority").toUpperCase(),
        status: "OPEN",
        assigneeId: data.get("assignee") ? Number(data.get("assignee")) : null,
        dueDate: null,
      });
      setIssues((current) => [toIssue(created), ...current]);
      setShowCreate(false);
      setNotice(`Issue DS-${created.id} was created in the database.`);
    } catch (requestError) {
      setFormError(errorMessage(requestError));
    }
  }

  if (!user) return <Card><Notice>Sign in to manage issues.</Notice><div className="p-5"><Button href="/login">Go to sign in</Button></div></Card>;

  const statusCounts = ["Open", "In progress", "Resolved"].map((value) => [value, issues.filter((issue) => issue.status === value).length]);

  return (
    <div className="space-y-6">
      <section className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div><p className="text-sm text-slate-500">A clear view of what needs fixing, building, and shipping.</p><h2 className="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Issue tracker</h2></div>
        <Button onClick={() => setShowCreate(true)}><Plus size={16} /> Create issue</Button>
      </section>
      {notice && <Notice tone="warning">{notice}</Notice>}
      {error && <Notice tone="error">{error}</Notice>}
      <section className="grid gap-3 sm:grid-cols-3">
        {statusCounts.map(([labelText, count]) => <Card key={labelText} className="flex items-center justify-between p-4"><span className="text-sm text-slate-500">{labelText}</span><span className="text-xl font-semibold text-slate-900">{count}</span></Card>)}
      </section>
      <Card className="overflow-hidden">
        <div className="border-b border-slate-100 p-4">
          <div className="flex flex-col gap-3 sm:flex-row">
            <label className="relative min-w-0 flex-1"><Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" /><input className="form-control pl-9" aria-label="Search issues" placeholder="Search issues..." value={search} onChange={(event) => setSearch(event.target.value)} /></label>
            <label className="flex items-center gap-2 text-xs text-slate-500">Type<select className="select-control" value={type} onChange={(event) => setType(event.target.value)} aria-label="Filter issues by type">{["All types", "Bug", "Task", "Feature"].map((item) => <option key={item}>{item}</option>)}</select></label>
            <label className="flex items-center gap-2 text-xs text-slate-500">Status<select className="select-control" value={status} onChange={(event) => setStatus(event.target.value)} aria-label="Filter issues by status">{["All statuses", ...issueStatuses].map((item) => <option key={item}>{item}</option>)}</select></label>
          </div>
        </div>
        <div className="divide-y divide-slate-100">
          {visible.map((issue) => <IssueRow key={issue.id} issue={issue} onStatusChange={changeStatus} />)}
          {!visible.length && !loading && <EmptyState title="No issues match" description="Create an issue or try different filters." action={<Button variant="secondary" onClick={() => { setSearch(""); setType("All types"); setStatus("All statuses"); }}>Clear filters</Button>} />}
          {loading && <p className="p-6 text-sm text-slate-500">Loading issues…</p>}
        </div>
        <p className="border-t border-slate-100 px-5 py-3 text-xs text-slate-400">Status changes and new issues are written to the DevSphere database.</p>
      </Card>

      {showCreate && <Modal title="Create an issue" description="Capture a bug, task, or feature for your team." onClose={() => setShowCreate(false)}>
        <form className="space-y-4" onSubmit={createIssue}>
          <Field label="Title" id="issue-title" name="title" placeholder="What needs attention?" maxLength={200} required />
          <label className="block text-sm font-medium text-slate-700">Description<textarea name="description" rows={3} maxLength={10000} className="form-control mt-1.5 resize-y" placeholder="Add helpful context..." /></label>
          <div className="grid gap-4 sm:grid-cols-2">
            <label className="block text-sm font-medium text-slate-700">Project<select name="projectId" className="select-control mt-1.5 w-full" required>{projects.map((project) => <option key={project.id} value={project.id}>{project.name}</option>)}</select></label>
            <label className="block text-sm font-medium text-slate-700">Type<select name="type" className="select-control mt-1.5 w-full"><option value="BUG">Bug</option><option value="TASK">Task</option><option value="FEATURE">Feature</option></select></label>
            <label className="block text-sm font-medium text-slate-700">Priority<select name="priority" className="select-control mt-1.5 w-full"><option value="MEDIUM">Medium</option><option value="LOW">Low</option><option value="HIGH">High</option><option value="CRITICAL">Critical</option></select></label>
            <label className="block text-sm font-medium text-slate-700">Assignee<select name="assignee" className="select-control mt-1.5 w-full" defaultValue=""><option value="">Unassigned</option>{(membersByProject[projects[0]?.id] || []).map((member) => <option key={member.id} value={member.id}>{member.fullName}</option>)}</select></label>
          </div>
          {formError && <p role="alert" className="text-sm text-rose-600">{formError}</p>}
          <div className="flex justify-end gap-2 border-t border-slate-100 pt-4"><Button variant="secondary" onClick={() => setShowCreate(false)}>Cancel</Button><Button type="submit"><Plus size={15} /> Create issue</Button></div>
        </form>
      </Modal>}
    </div>
  );
}

export function IssueDetailPage({ issueId }) {
  const { user } = useSession();
  const [issue, setIssue] = useState(null);
  const [comments, setComments] = useState([]);
  const [activities, setActivities] = useState([]);
  const [project, setProject] = useState(null);
  const [members, setMembers] = useState([]);
  const [comment, setComment] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(() => {
    if (!user) return;
    setBusy(true);
    Promise.all([
      api.getIssue(issueId),
      api.listComments(issueId),
      api.listActivities(issueId),
    ])
      .then(async ([issueRecord, commentRecords, activityRecords]) => {
        const mapped = toIssue(issueRecord);
        setIssue(mapped);
        setComments(commentRecords.map(toComment));
        setActivities(activityRecords);
        try {
          const projectRecord = await api.getProject(issueRecord.projectId);
          setProject(toProject(projectRecord));
          setMembers(await api.listMembers(issueRecord.projectId));
        } catch {
          setProject(null);
          setMembers([]);
        }
        setError("");
        setBusy(false);
      })
      .catch((requestError) => {
        setError(errorMessage(requestError));
        setBusy(false);
      });
  }, [issueId, user]);

  useEffect(() => {
    Promise.resolve().then(load);
  }, [load]);

  const assigneeName = members.find((member) => member.username === issue?.assigneeUsername)?.fullName || issue?.assignee;

  async function addComment(event) {
    event.preventDefault();
    const text = comment.trim();
    if (text.length < 2) {
      setError("A comment must contain at least 2 characters.");
      return;
    }
    try {
      const created = await api.addComment(issueId, text);
      setComments((current) => [...current, {
        ...toComment(created),
        author: members.find((member) => member.username === created.username)?.fullName || label(created.username),
      }]);
      setComment("");
      setError("");
      setNotice("Comment saved to the database.");
    } catch (requestError) {
      setError(errorMessage(requestError));
    }
  }

  async function updateStatus(displayStatus) {
    const nextStatus = statusEnums[displayStatus];
    try {
      const updated = await api.updateIssue(issueId, { status: nextStatus });
      setIssue(toIssue(updated));
      setNotice(`Status changed to ${label(updated.status)}.`);
    } catch (requestError) {
      setNotice(errorMessage(requestError));
    }
  }

  if (!user) return <Card><Notice>Sign in to view issue details.</Notice><div className="p-5"><Button href="/login">Go to sign in</Button></div></Card>;
  if (busy && !issue) return <Card><p className="p-6 text-sm text-slate-500">Loading issue…</p></Card>;
  if (!issue) return <Card><Notice tone="error">{error || "Issue was not found."}</Notice><div className="p-5"><Button href="/issues">Back to issues</Button></div></Card>;

  const options = transitions[issue.statusEnum] || ["OPEN"];

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-2 text-xs text-slate-400"><Link href="/issues" className="hover:text-slate-700">Issues</Link><span>/</span><span className="font-mono text-slate-600">{issue.ref}</span></div>
      {notice && <Notice tone="warning">{notice}</Notice>}
      <section className="grid gap-5 lg:grid-cols-[minmax(0,1fr)_300px]">
        <div className="space-y-5">
          <Card className="p-5 sm:p-7">
            <div className="flex flex-wrap items-center gap-2"><span className="font-mono text-xs text-slate-400">{issue.ref}</span><Badge>{issue.type}</Badge><Badge>{issue.priority}</Badge></div>
            <h2 className="mt-4 text-2xl font-semibold leading-tight tracking-tight text-slate-950">{issue.title}</h2>
            <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-slate-600">{issue.description}</p>
            <div className="mt-6 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-4 text-xs text-slate-500"><Avatar initials={initialsFor(assigneeName || issue.assignee)} size="sm" /><span>{assigneeName || issue.assignee}</span><span className="text-slate-300">·</span><span>Updated {issue.updated}</span><span className="text-slate-300">·</span><Link href={project ? `/projects/${project.id}` : "/projects"} className="text-violet-700 hover:text-violet-900">{project?.name || "Project"}</Link></div>
          </Card>
          <Card>
            <div className="border-b border-slate-100 px-5 py-4"><h3 className="font-semibold text-slate-900">Discussion <span className="ml-1 text-xs font-normal text-slate-400">{comments.length}</span></h3></div>
            <div className="space-y-5 p-5">
              {comments.map((item) => <div key={item.id} className="flex gap-3"><Avatar initials={item.initials} /><div className="min-w-0 flex-1"><div className="flex flex-wrap items-baseline gap-2"><span className="text-sm font-medium text-slate-800">{item.author}</span><span className="text-xs text-slate-400">{item.time}</span></div><p className="mt-1 text-sm leading-6 text-slate-600">{item.text}</p></div></div>)}
              {!comments.length && <p className="py-2 text-sm text-slate-500">No comments yet. Start the conversation.</p>}
              <form onSubmit={addComment} className="border-t border-slate-100 pt-5">
                <label htmlFor="issue-comment" className="mb-2 block text-sm font-medium text-slate-700">Add a comment</label>
                <textarea id="issue-comment" value={comment} onChange={(event) => setComment(event.target.value)} maxLength={4000} rows={3} className="form-control resize-y" placeholder="Share an update or ask a question..." />
                {error && <p role="alert" className="mt-1 text-xs text-rose-600">{error}</p>}
                <div className="mt-3 flex flex-wrap items-center justify-between gap-2"><span className="text-xs text-slate-400">Comments are visible to project members.</span><Button type="submit">Comment <ArrowRight size={14} /></Button></div>
              </form>
            </div>
          </Card>
        </div>
        <aside className="space-y-5">
          <Card className="p-5">
            <SectionHeading title="Details" />
            <label className="block text-xs font-medium text-slate-500">Status
              <select className="select-control mt-2 w-full" value={issue.status} onChange={(event) => updateStatus(event.target.value)}>
                {options.map((value) => {
                  const display = issueStatuses.find((name) => statusEnums[name] === value);
                  return <option key={value} value={display}>{display}</option>;
                })}
              </select>
            </label>
            <div className="mt-4"><p className="text-xs font-medium text-slate-500">Assignee</p><div className="mt-2 flex items-center gap-2"><Avatar initials={initialsFor(assigneeName || issue.assignee)} size="sm" /><span className="text-sm text-slate-700">{assigneeName || issue.assignee}</span></div></div>
            {issue.dueDate && <div className="mt-4"><p className="text-xs font-medium text-slate-500">Due date</p><p className="mt-2 text-sm text-slate-700">{issue.dueDate}</p></div>}
            <div className="mt-4"><p className="text-xs font-medium text-slate-500">Project</p><Link href={project ? `/projects/${project.id}` : "/projects"} className="mt-2 block text-sm font-medium text-violet-700 hover:text-violet-900">{project?.name || "View projects"} <ArrowRight size={13} className="inline" /></Link></div>
          </Card>
          <Card className="p-5">
            <h3 className="text-sm font-semibold text-slate-900">Activity</h3>
            <div className="mt-4 space-y-3">
              {activities.map((activity) => (
                <div key={activity.id} className="flex gap-3"><span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-violet-50 text-violet-700"><CircleDot size={15} /></span><p className="pt-1 text-xs leading-5 text-slate-600"><span className="font-medium">{activity.username}</span> {label(activity.actionType)} {activity.newValue ? <span className="text-slate-500">→ {activity.newValue}</span> : null}<span className="text-slate-400"> · {relativeTime(activity.createdAt)}</span></p></div>
              ))}
              {!activities.length && <p className="text-xs text-slate-500">No activity recorded for this issue.</p>}
            </div>
          </Card>
        </aside>
      </section>
    </div>
  );
}
