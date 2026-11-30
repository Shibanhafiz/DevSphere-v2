"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { Download, FilePlus2, FileText, Pencil, Trash2, Upload } from "lucide-react";
import { Avatar, Button, Card, EmptyState, Field, Modal, Notice, SectionHeading } from "@/components/ui";
import { api, errorMessage, fileSizeLabel, initialsFor, relativeTime, toProject } from "@/lib/api/devsphere-api";
import { useSession } from "@/lib/api/session";

function FileIcon({ type }) {
  const color = type === "PDF" ? "bg-rose-50 text-rose-600" : type === "FIG" ? "bg-violet-50 text-violet-600" : type === "JSON" ? "bg-amber-50 text-amber-700" : "bg-sky-50 text-sky-700";
  return <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg ${color}`}><FileText size={18} /></span>;
}

export default function ProjectFilesPage({ projectId }) {
  const { user } = useSession();
  const [project, setProject] = useState(null);
  const [files, setFiles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [editing, setEditing] = useState(null);
  const [deleting, setDeleting] = useState(null);

  const load = useCallback(() => {
    if (!user) return;
    setLoading(true);
    Promise.all([api.getProject(projectId), api.listProjectFiles(projectId)])
      .then(([projectRecord, filePage]) => {
        setProject(toProject(projectRecord));
        setFiles(filePage.content);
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

  async function addFile(event) {
    const selected = event.target.files?.[0];
    if (!selected) return;
    try {
      await api.uploadFile(projectId, selected, "");
      setNotice(`${selected.name} was uploaded to the database.`);
      load();
    } catch (requestError) {
      setNotice(errorMessage(requestError));
    }
    event.target.value = "";
  }

  async function renameFile(event) {
    event.preventDefault();
    const name = new FormData(event.currentTarget).get("name").trim();
    if (!name || !editing) return;
    try {
      await api.updateFile(projectId, editing.id, name, editing.description || "");
      setEditing(null);
      setNotice("File name saved.");
      load();
    } catch (requestError) {
      setNotice(errorMessage(requestError));
    }
  }

  async function deleteFile() {
    if (!deleting) return;
    try {
      await api.deleteFile(projectId, deleting.id);
      setNotice(`${deleting.originalName} was deleted.`);
      setDeleting(null);
      load();
    } catch (requestError) {
      setNotice(errorMessage(requestError));
    }
  }

  if (!user) return <Card><Notice>Sign in to manage project files.</Notice><div className="p-5"><Button href="/login">Go to sign in</Button></div></Card>;
  if (loading) return <Card><p className="p-6 text-sm text-slate-500">Loading project files…</p></Card>;
  if (error || !project) return <Card><Notice tone="error">{error || "Project was not found."}</Notice><div className="p-5"><Button href="/projects">Back to projects</Button></div></Card>;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center gap-2 text-xs text-slate-400"><Link href="/projects" className="hover:text-slate-700">Projects</Link><span>/</span><Link href={`/projects/${project.id}`} className="hover:text-slate-700">{project.name}</Link><span>/</span><span className="text-slate-600">Files</span></div>
      <section className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div><p className="text-sm text-slate-500">{project.name}</p><h2 className="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Files & resources</h2><p className="mt-1 text-sm text-slate-500">Shared materials for the project team.</p></div>
        <label className="inline-flex min-h-10 cursor-pointer items-center justify-center gap-2 rounded-lg bg-slate-950 px-4 text-sm font-medium text-white shadow-sm transition hover:bg-slate-800"><Upload size={15} /> Upload file<input className="sr-only" type="file" onChange={addFile} /></label>
      </section>
      {notice && <Notice tone="warning">{notice}</Notice>}
      <Card className="overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-100 px-4 py-4 sm:px-5">
          <SectionHeading title="Project files" description={`${files.length} files`} />
          <label className="inline-flex cursor-pointer items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-600 hover:bg-slate-50"><FilePlus2 size={14} /> Add file<input className="sr-only" type="file" onChange={addFile} /></label>
        </div>
        {files.length ? (
          <div className="divide-y divide-slate-100">
            {files.map((file) => (
              <div key={file.id} className="flex flex-wrap items-center gap-3 px-4 py-4 transition hover:bg-slate-50/70 sm:px-5">
                <FileIcon type={(file.fileExtension || "FILE").toUpperCase()} />
                <div className="min-w-[140px] flex-1"><p className="truncate text-sm font-medium text-slate-800">{file.originalName}</p><p className="mt-1 truncate text-xs text-slate-500">{file.description || "No description"}</p></div>
                <div className="hidden min-w-28 items-center gap-2 md:flex"><Avatar initials={initialsFor(file.uploaderUsername)} size="sm" /><span className="truncate text-xs text-slate-500">{file.uploaderUsername}</span></div>
                <div className="min-w-20 text-right text-xs text-slate-500"><span>{fileSizeLabel(file.fileSize)}</span><span className="mt-1 block text-[10px] text-slate-400">{relativeTime(file.uploadedAt)}</span></div>
                <div className="flex items-center gap-1">
                  <a href={api.fileDownloadUrl(projectId, file.id)} download={file.originalName} className="rounded-lg p-2 text-slate-500 hover:bg-white hover:text-violet-700" aria-label={`Download ${file.originalName}`} title="Download"><Download size={16} /></a>
                  <button type="button" onClick={() => setEditing(file)} className="rounded-lg p-2 text-slate-500 hover:bg-white hover:text-violet-700" aria-label={`Rename ${file.originalName}`} title="Rename"><Pencil size={15} /></button>
                  <button type="button" onClick={() => setDeleting(file)} className="rounded-lg p-2 text-slate-500 hover:bg-rose-50 hover:text-rose-700" aria-label={`Delete ${file.originalName}`} title="Delete"><Trash2 size={15} /></button>
                </div>
              </div>
            ))}
          </div>
        ) : <EmptyState title="No files yet" description="Upload a file to share it with this project." />}
        <div className="border-t border-slate-100 px-4 py-3 text-xs text-slate-400 sm:px-5">Files are stored by the DevSphere backend and downloaded from the database record.</div>
      </Card>

      {editing && <Modal title="Rename file" description="The file name and description are saved to the database." onClose={() => setEditing(null)}>
        <form className="space-y-4" onSubmit={renameFile}><Field label="File name" id="rename-file" name="name" defaultValue={editing.originalName} required maxLength={255} /><div className="flex justify-end gap-2 border-t border-slate-100 pt-4"><Button variant="secondary" onClick={() => setEditing(null)}>Cancel</Button><Button type="submit">Save name</Button></div></form>
      </Modal>}
      {deleting && <Modal title="Remove this file?" description={`“${deleting.originalName}” will be deleted from the project.`} onClose={() => setDeleting(null)}>
        <div className="flex justify-end gap-2"><Button variant="secondary" onClick={() => setDeleting(null)}>Cancel</Button><Button variant="danger" onClick={deleteFile}><Trash2 size={15} /> Remove file</Button></div>
      </Modal>}
    </div>
  );
}
