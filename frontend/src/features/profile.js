"use client";

import { useEffect, useState } from "react";
import { ArrowUpRight, BriefcaseBusiness, Check, Code2, Globe2, Pencil, ShieldCheck, Sparkles } from "lucide-react";
import { Avatar, Button, Card, Notice, SectionHeading } from "@/components/ui";
import { api, errorMessage, initialsFor, toProfile } from "@/lib/api/devsphere-api";
import { useSession } from "@/lib/api/session";

const socialLinks = [
  { key: "github", label: "GitHub", icon: Code2 },
  { key: "linkedin", label: "LinkedIn", icon: BriefcaseBusiness },
  { key: "portfolio", label: "Portfolio", icon: Globe2 },
];

export default function ProfilePage() {
  const { user, refresh } = useSession();
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState(null);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!user) {
      setProfile(null);
      setForm(null);
      return;
    }
    let active = true;
    api.getProfile()
      .then((record) => {
        if (!active) return;
        const mapped = toProfile(record);
        setProfile(mapped);
        setForm({
          fullName: record.fullName,
          professionalHeadline: record.professionalHeadline || "",
          biography: record.biography || "",
          skills: record.skills || "",
          githubUrl: record.githubUrl || "",
          linkedinUrl: record.linkedinUrl || "",
          portfolioUrl: record.portfolioUrl || "",
          visibility: record.visibility,
        });
      })
      .catch((requestError) => {
        if (active) setError(errorMessage(requestError));
      });
    return () => {
      active = false;
    };
  }, [user]);

  async function saveProfile(event) {
    event.preventDefault();
    if (form.fullName.trim().length < 2) {
      setError("Your name must be at least 2 characters.");
      return;
    }
    if (form.professionalHeadline.trim().length < 2) {
      setError("Add a headline with at least 2 characters.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      const record = await api.updateProfile({
        ...form,
        fullName: form.fullName.trim(),
        professionalHeadline: form.professionalHeadline.trim(),
      });
      setProfile(toProfile(record));
      setNotice("Profile saved to the database.");
      await refresh();
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  if (!user) {
    return <Card><Notice>Sign in to view and edit your profile.</Notice><div className="p-5"><Button href="/login">Go to sign in</Button></div></Card>;
  }
  if (error && !profile) return <Card><Notice tone="error">{error}</Notice></Card>;
  if (!profile || !form) return <Card><p className="p-6 text-sm text-slate-500">Loading profile…</p></Card>;

  function update(field, value) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  return (
    <div className="space-y-6">
      <section className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
        <div><p className="text-sm text-slate-500">A little context goes a long way.</p><h2 className="mt-1 text-2xl font-semibold tracking-tight text-slate-950">Your profile</h2></div>
        <Button variant="secondary" onClick={() => document.getElementById("profile-form")?.scrollIntoView({ behavior: "smooth", block: "start" })}><Pencil size={15} /> Edit profile</Button>
      </section>
      {notice && <Notice tone="success">{notice}</Notice>}
      {error && <Notice tone="error">{error}</Notice>}
      <section className="grid items-start gap-5 xl:grid-cols-[minmax(0,1.35fr)_minmax(310px,0.8fr)]">
        <div className="space-y-5">
          <Card className="overflow-hidden">
            <div className="h-24 bg-gradient-to-r from-violet-100 via-indigo-50 to-sky-50 sm:h-32" />
            <div className="px-5 pb-5 sm:px-7">
              <div className="-mt-8 flex flex-wrap items-end justify-between gap-3 sm:-mt-10"><Avatar initials={initialsFor(profile.name)} size="lg" className="h-16 w-16 border-4 border-white text-lg sm:h-20 sm:w-20" /><span className={`mb-1 inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-[11px] font-medium ${profile.visibility === "PUBLIC" ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-600"}`}><ShieldCheck size={13} /> {profile.visibility === "PUBLIC" ? "Public profile" : "Private profile"}</span></div>
              <div className="mt-4"><h3 className="text-xl font-semibold tracking-tight text-slate-950">{profile.name}</h3><p className="mt-1 text-sm text-slate-600">{profile.title}</p><p className="mt-1 text-xs text-slate-400">@{profile.username}</p></div>
              <div className="mt-4 flex flex-wrap gap-x-4 gap-y-2 text-xs text-slate-500"><span>{profile.email}</span><span>{profile.completion}% complete</span></div>
              <p className="mt-5 max-w-2xl text-sm leading-6 text-slate-600">{profile.about}</p>
              <div className="mt-5 flex flex-wrap gap-2">{profile.skills.map((skill) => <span key={skill} className="rounded-full bg-slate-100 px-3 py-1.5 text-xs font-medium text-slate-600">{skill}</span>)}</div>
              <div className="mt-5 flex flex-wrap gap-2 border-t border-slate-100 pt-4">{socialLinks.filter(({ key }) => profile.socials[key]).map(({ key, label, icon: Icon }) => <a key={key} href={profile.socials[key]} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-600 transition hover:border-violet-200 hover:text-violet-700"><Icon size={14} />{label}<ArrowUpRight size={12} /></a>)}</div>
            </div>
          </Card>

          <Card className="p-5 sm:p-6">
            <SectionHeading title="Skills & strengths" description="A snapshot of what you enjoy working on." />
            {profile.skills.length ? <div className="flex flex-wrap gap-2">{profile.skills.map((skill) => <span key={skill} className="rounded-lg border border-slate-200 px-3 py-2 text-xs font-medium text-slate-600">{skill}</span>)}</div> : <p className="text-sm text-slate-500">No skills added yet. Add some below.</p>}
          </Card>
        </div>

        <aside className="space-y-5">
          <Card className="p-5">
            <div className="flex items-start justify-between"><div><h3 className="font-semibold text-slate-900">Profile completion</h3><p className="mt-1 text-xs text-slate-500">A few more details make it easier to collaborate.</p></div><span className="flex h-9 w-9 items-center justify-center rounded-xl bg-violet-50 text-violet-700"><Sparkles size={17} /></span></div>
            <div className="mt-5 flex items-center justify-between"><span className="text-3xl font-semibold tracking-tight text-slate-950">{profile.completion}%</span><span className="text-xs text-slate-500">{profile.missingFields.length} fields left</span></div>
            <div className="mt-2 h-2 rounded-full bg-slate-100"><div className="h-full rounded-full bg-violet-500" style={{ width: `${profile.completion}%` }} /></div>
            <div className="mt-5 space-y-3">
              {profile.completedFields.map((item) => <div key={item} className="flex items-center gap-2 text-xs"><span className="flex h-4 w-4 items-center justify-center rounded-full bg-emerald-100 text-emerald-700"><Check size={11} /></span><span className="text-slate-600">{item}</span></div>)}
              {profile.missingFields.map((item) => <div key={item} className="flex items-center gap-2 text-xs"><span className="flex h-4 w-4 items-center justify-center rounded-full bg-slate-100 text-slate-400"><Check size={11} /></span><span className="text-slate-500">{item}</span></div>)}
            </div>
            <Button className="mt-5 w-full" variant="secondary" onClick={() => document.getElementById("profile-form")?.scrollIntoView({ behavior: "smooth" })}>Update details</Button>
          </Card>
          <Card className="p-5">
            <div className="flex items-center justify-between"><h3 className="font-semibold text-slate-900">Public profile</h3><span className={`rounded-full px-2 py-1 text-[10px] font-medium ${profile.visibility === "PUBLIC" ? "bg-emerald-50 text-emerald-700" : "bg-slate-100 text-slate-600"}`}>{profile.visibility === "PUBLIC" ? "Visible" : "Private"}</span></div>
            <p className="mt-2 text-xs leading-5 text-slate-500">Visibility is enforced by the DevSphere API. Only public profiles appear on the shared leaderboard.</p>
          </Card>
        </aside>
      </section>

      <Card className="p-5 sm:p-6" id="profile-form">
        <SectionHeading title="Edit your details" description="Changes are saved to the DevSphere database." />
        <form className="grid gap-4 md:grid-cols-2" onSubmit={saveProfile}>
          <label className="block text-sm font-medium text-slate-700">Full name<input className="form-control mt-1.5" required minLength={2} maxLength={150} value={form.fullName} onChange={(event) => update("fullName", event.target.value)} /></label>
          <label className="block text-sm font-medium text-slate-700">Headline<input className="form-control mt-1.5" required minLength={2} maxLength={180} value={form.professionalHeadline} onChange={(event) => update("professionalHeadline", event.target.value)} /></label>
          <label className="block text-sm font-medium text-slate-700 md:col-span-2">About<textarea className="form-control mt-1.5 resize-y" rows={4} maxLength={10000} value={form.biography} onChange={(event) => update("biography", event.target.value)} /></label>
          <label className="block text-sm font-medium text-slate-700 md:col-span-2">Skills <span className="font-normal text-slate-400">(comma separated)</span><input className="form-control mt-1.5" value={form.skills} onChange={(event) => update("skills", event.target.value)} /></label>
          <label className="block text-sm font-medium text-slate-700">GitHub URL<input className="form-control mt-1.5" type="url" maxLength={500} value={form.githubUrl} onChange={(event) => update("githubUrl", event.target.value)} /></label>
          <label className="block text-sm font-medium text-slate-700">LinkedIn URL<input className="form-control mt-1.5" type="url" maxLength={500} value={form.linkedinUrl} onChange={(event) => update("linkedinUrl", event.target.value)} /></label>
          <label className="block text-sm font-medium text-slate-700">Portfolio URL<input className="form-control mt-1.5" type="url" maxLength={500} value={form.portfolioUrl} onChange={(event) => update("portfolioUrl", event.target.value)} /></label>
          <label className="block text-sm font-medium text-slate-700">Visibility<select className="select-control mt-1.5 w-full" value={form.visibility} onChange={(event) => update("visibility", event.target.value)}><option value="PUBLIC">Public</option><option value="PRIVATE">Private</option></select></label>
          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-4 md:col-span-2"><p className="text-xs text-slate-400">Your profile is stored in the DevSphere database.</p><Button type="submit" disabled={busy}>{busy ? "Saving…" : "Save profile"}</Button></div>
        </form>
      </Card>
    </div>
  );
}
