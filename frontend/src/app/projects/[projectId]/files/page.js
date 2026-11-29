import { Suspense } from "react";
import ProjectFilesPage from "@/features/project-files";

async function ResolvedProjectFiles({ params }) {
  const { projectId } = await params;
  return <ProjectFilesPage projectId={projectId} />;
}

export default function ProjectFiles({ params }) {
  return <Suspense fallback={<p className="p-6 text-sm text-slate-500">Loading project files…</p>}><ResolvedProjectFiles params={params} /></Suspense>;
}
