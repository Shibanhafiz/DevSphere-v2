import { API_BASE_URL, requestApi } from "./client";

const breakdownStyles = {
  ISSUE_RESOLVED: { label: "Issues resolved", color: "bg-violet-500" },
  ISSUE_CREATED: { label: "Issues created", color: "bg-sky-500" },
  COMMENT_ADDED: { label: "Comments & reviews", color: "bg-emerald-500" },
  ISSUE_STATUS_CHANGED: { label: "Issue updates", color: "bg-teal-500" },
  ISSUE_CLOSED: { label: "Issues closed", color: "bg-indigo-500" },
  PROJECT_CREATED: { label: "Projects created", color: "bg-amber-400" },
  PROJECT_COMPLETED: { label: "Project milestones", color: "bg-rose-500" },
};

const activityLabels = {
  PROJECT_CREATED: ["created a project", "New project"],
  PROJECT_COMPLETED: ["completed a project", "Milestone reached"],
  ISSUE_CREATED: ["opened an issue", "New issue"],
  ISSUE_STATUS_CHANGED: ["updated an issue", "Status change"],
  ISSUE_RESOLVED: ["resolved an issue", "Issue resolved"],
  ISSUE_CLOSED: ["closed an issue", "Issue closed"],
  COMMENT_ADDED: ["commented on an issue", "New comment"],
};

export function errorMessage(error) {
  if (!error) return "Something went wrong.";
  if (error.details) {
    try {
      const payload = JSON.parse(error.details);
      if (payload?.message) return payload.message;
      if (payload?.fieldErrors && Object.keys(payload.fieldErrors).length) {
        return Object.values(payload.fieldErrors)[0];
      }
    } catch {
      return error.details;
    }
  }
  return error.message || "Something went wrong.";
}

export function label(value) {
  if (!value) return "—";
  return String(value)
    .split("_")
    .map((word) => word.charAt(0) + word.slice(1).toLowerCase())
    .join(" ");
}

export function initialsFor(value) {
  const name = String(value || "").trim();
  if (!name) return "DS";
  const parts = name.replace(/[@.]/g, " ").split(/\s+/).filter(Boolean);
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export function relativeTime(value) {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "—";
  const minutes = Math.round((Date.now() - date.getTime()) / 60000);
  if (minutes < 1) return "Just now";
  if (minutes < 60) return `${minutes} min ago`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours} hour${hours === 1 ? "" : "s"} ago`;
  const days = Math.round(hours / 24);
  if (days === 1) return "Yesterday";
  if (days < 7) return `${days} days ago`;
  return date.toLocaleDateString(undefined, { month: "short", day: "numeric" });
}

function splitList(value) {
  return String(value || "")
    .split(",")
    .map((item) => item.trim())
    .filter(Boolean);
}

export function fileSizeLabel(bytes) {
  const size = Number(bytes || 0);
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(size < 10240 ? 1 : 0)} KB`;
  return `${(size / (1024 * 1024)).toFixed(1)} MB`;
}

function accentFor(id) {
  return ["violet", "amber", "emerald", "blue"][Number(id || 0) % 4];
}

function isoDate(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

export function toProject(project, issueStats = {}) {
  const stats = issueStats[project.id] || { total: 0, open: 0, done: 0 };
  return {
    id: String(project.id),
    name: project.name,
    description: project.description || "No description yet.",
    category: project.category || "General",
    status: label(project.status),
    technologies: splitList(project.technologies),
    github: project.githubUrl,
    memberCount: project.memberCount,
    issueCount: stats.open,
    progress: stats.total ? Math.round((stats.done / stats.total) * 100) : 0,
    updated: relativeTime(project.updatedAt),
    accent: accentFor(project.id),
    ownerUsername: project.ownerUsername,
  };
}

export function toIssue(issue, nameById = {}) {
  const assignee = issue.assigneeUsername
    ? nameById[issue.assigneeUsername] || label(issue.assigneeUsername)
    : "Unassigned";
  return {
    id: String(issue.id),
    ref: `DS-${issue.id}`,
    projectId: String(issue.projectId),
    projectName: issue.projectName,
    title: issue.title,
    description: issue.description || "No description provided.",
    type: label(issue.issueType),
    priority: label(issue.priority),
    status: label(issue.status),
    statusEnum: issue.status,
    assigneeId: issue.assigneeId,
    assignee,
    assigneeUsername: issue.assigneeUsername,
    initials: initialsFor(assignee),
    updated: relativeTime(issue.updatedAt),
    dueDate: issue.dueDate,
    comments: [],
  };
}

export function toComment(comment) {
  return {
    id: String(comment.id),
    author: nameOrUsername(comment),
    initials: initialsFor(comment.username),
    text: comment.comment,
    time: relativeTime(comment.createdAt),
  };
}

function nameOrUsername(comment) {
  return comment.fullName || label(comment.username);
}

export function toProfile(profile) {
  return {
    id: profile.id,
    name: profile.fullName,
    username: profile.username,
    email: profile.email,
    title: profile.professionalHeadline || "Developer",
    about: profile.biography || "Add a short biography so teammates know what you work on.",
    skills: splitList(profile.skills),
    socials: {
      github: profile.githubUrl || "",
      linkedin: profile.linkedinUrl || "",
      portfolio: profile.portfolioUrl || "",
    },
    completion: profile.completionPercentage,
    completedFields: profile.completedFields || [],
    missingFields: profile.missingFields || [],
    visibility: profile.visibility,
  };
}

export function toHeatmapWeeks(days) {
  const records = new Map(days.map((day) => [day.date, day]));
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const start = new Date(today);
  start.setDate(start.getDate() - 364);
  const gridStart = new Date(start);
  gridStart.setDate(gridStart.getDate() - gridStart.getDay());

  const weeks = [];
  for (let week = 0; week < 53; week += 1) {
    const cells = [];
    for (let day = 0; day < 7; day += 1) {
      const current = new Date(gridStart);
      current.setDate(gridStart.getDate() + week * 7 + day);
      const date = isoDate(current);
      const record = records.get(date);
      const count = record?.activityCount || 0;
      cells.push({
        date,
        count,
        level: count === 0 ? 0 : count < 3 ? 1 : count < 6 ? 2 : count < 10 ? 3 : 4,
      });
    }
    weeks.push(cells);
  }
  return weeks;
}

export function toBreakdown(breakdown = {}) {
  return Object.entries(breakdown)
    .map(([type, points]) => ({
      label: breakdownStyles[type]?.label || label(type),
      color: breakdownStyles[type]?.color || "bg-slate-400",
      points,
    }))
    .sort((a, b) => b.points - a.points);
}

export function toActivities(recent, projects = []) {
  const projectNames = new Map(projects.map((project) => [String(project.id), project.name]));
  return recent.map((activity) => {
    const [action, detail] = activityLabels[activity.activityType] || ["recorded an activity", label(activity.activityType)];
    const target = activity.projectId ? projectNames.get(String(activity.projectId)) || "a project" : "the workspace";
    return {
      id: String(activity.id),
      name: "You",
      initials: "ME",
      action,
      target,
      detail: `${detail} · +${activity.points} pts`,
      time: relativeTime(activity.createdAt),
    };
  });
}

export function toLeaderboard(page, currentUsername) {
  return (page.content || []).map((row) => ({
    rank: row.rank,
    name: row.fullName,
    username: row.username,
    initials: initialsFor(row.fullName),
    points: row.score,
    change: `${row.activityCount} activities`,
    current: row.username === currentUsername,
  }));
}

export function toAnalytics(analyticsList) {
  const sum = (key) => analyticsList.reduce((total, item) => total + (item[key] || 0), 0);
  return [
    { label: "Recorded activity", value: sum("activityCount").toLocaleString(), change: "Live" },
    { label: "Issues resolved", value: sum("issuesResolved").toLocaleString(), change: "Live" },
    { label: "Active contributors", value: sum("contributorCount").toLocaleString(), change: "Live" },
  ];
}

export const api = {
  currentUser: () => requestApi("/api/auth/me"),
  login: (usernameOrEmail, password) =>
    requestApi("/api/auth/login", { method: "POST", body: JSON.stringify({ usernameOrEmail, password }) }),
  register: (payload) =>
    requestApi("/api/auth/register", { method: "POST", body: JSON.stringify(payload) }),
  logout: () => requestApi("/api/auth/logout", { method: "POST" }),

  getProfile: () => requestApi("/api/profiles/me"),
  updateProfile: (payload) =>
    requestApi("/api/profiles/me", { method: "PUT", body: JSON.stringify(payload) }),

  listProjects: () => requestApi("/api/projects?size=100"),
  getProject: (id) => requestApi(`/api/projects/${id}`),
  createProject: (payload) =>
    requestApi("/api/projects", { method: "POST", body: JSON.stringify(payload) }),
  updateProject: (id, payload) =>
    requestApi(`/api/projects/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
  listMembers: (id) => requestApi(`/api/projects/${id}/members`),
  addMember: (id, usernameOrEmail) =>
    requestApi(`/api/projects/${id}/members`, { method: "POST", body: JSON.stringify({ usernameOrEmail }) }),

  listIssues: (filters = {}) => {
    const params = new URLSearchParams({ size: "100" });
    if (filters.search) params.set("search", filters.search);
    if (filters.status && filters.status !== "All statuses") params.set("status", filters.status);
    if (filters.type && filters.type !== "All types") params.set("type", filters.type);
    return requestApi(`/api/issues?${params}`);
  },
  getIssue: (id) => requestApi(`/api/issues/${id}`),
  createIssue: (projectId, payload) =>
    requestApi(`/api/projects/${projectId}/issues`, { method: "POST", body: JSON.stringify(payload) }),
  updateIssue: (id, payload) =>
    requestApi(`/api/issues/${id}`, { method: "PATCH", body: JSON.stringify(payload) }),
  listComments: (id) => requestApi(`/api/issues/${id}/comments`),
  addComment: (id, comment) =>
    requestApi(`/api/issues/${id}/comments`, { method: "POST", body: JSON.stringify({ comment }) }),
  listActivities: (id) => requestApi(`/api/issues/${id}/activity`),

  listProjectFiles: (projectId) => requestApi(`/api/projects/${projectId}/files?size=100`),
  uploadFile: (projectId, file, description) => {
    const body = new FormData();
    body.append("file", file);
    if (description) body.append("description", description);
    return requestApi(`/api/projects/${projectId}/files`, { method: "POST", body });
  },
  updateFile: (projectId, fileId, originalName, description) =>
    requestApi(`/api/projects/${projectId}/files/${fileId}`, {
      method: "PUT",
      body: JSON.stringify({ originalName, description }),
    }),
  deleteFile: (projectId, fileId) =>
    requestApi(`/api/projects/${projectId}/files/${fileId}`, { method: "DELETE" }),
  fileDownloadUrl: (projectId, fileId) =>
    `${API_BASE_URL.replace(/\/$/, "")}/api/projects/${projectId}/files/${fileId}/content`,

  contributionSummary: () => requestApi("/api/contributions/me"),
  contributionRecent: () => requestApi("/api/contributions/me/recent"),
  contributionHeatmap: () => requestApi("/api/contributions/me/heatmap"),
  leaderboard: () => requestApi("/api/leaderboard?size=100"),
  analytics: (projectId) => requestApi(`/api/analytics/projects/${projectId}`),
};
