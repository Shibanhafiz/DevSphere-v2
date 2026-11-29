import { Suspense } from "react";
import { IssueDetailPage } from "@/features/issues";

async function ResolvedIssueDetails({ params }) {
  const { issueId } = await params;
  return <IssueDetailPage issueId={issueId} />;
}

export default function IssueDetails({ params }) {
  return <Suspense fallback={<p className="p-6 text-sm text-slate-500">Loading issue…</p>}><ResolvedIssueDetails params={params} /></Suspense>;
}
