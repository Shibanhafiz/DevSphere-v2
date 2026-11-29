import { Suspense } from "react";
import { ProjectDetailsPage } from "@/features/projects";

async function ResolvedProjectDetails({ params }) {
  const { projectId } = await params;
  return <ProjectDetailsPage projectId={projectId} />;
}

export default function ProjectDetails({ params }) {
  return <Suspense fallback={<p className="p-6 text-sm text-slate-500">Loading project…</p>}><ResolvedProjectDetails params={params} /></Suspense>;
}
