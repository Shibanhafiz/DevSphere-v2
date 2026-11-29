"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { ArrowLeft, ArrowRight, Check, Code2, Command, Eye, EyeOff, LockKeyhole } from "lucide-react";
import { Button, Notice } from "@/components/ui";
import { api, errorMessage } from "@/lib/api/devsphere-api";
import { useSession } from "@/lib/api/session";

function PasswordInput({ id, label, value, onChange, autoComplete }) {
  const [visible, setVisible] = useState(false);
  return (
    <label htmlFor={id} className="block text-sm font-medium text-slate-700">
      {label}
      <span className="relative mt-1.5 block">
        <LockKeyhole size={15} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
        <input id={id} type={visible ? "text" : "password"} autoComplete={autoComplete} required minLength={8} maxLength={128} value={value} onChange={onChange} className="form-control pr-11 pl-9" placeholder="At least 8 characters" />
        <button type="button" onClick={() => setVisible((current) => !current)} className="absolute right-2 top-1/2 -translate-y-1/2 rounded-md p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700" aria-label={visible ? "Hide password" : "Show password"}>{visible ? <EyeOff size={16} /> : <Eye size={16} />}</button>
      </span>
    </label>
  );
}

function AuthFrame({ children, footer }) {
  return (
    <main className="relative flex min-h-screen items-center justify-center overflow-hidden bg-[#fafbfc] px-4 py-10 sm:px-6">
      <div className="auth-grid pointer-events-none absolute inset-x-0 top-0 h-[380px]" />
      <div className="auth-orb pointer-events-none absolute -top-20 left-1/2 h-[440px] w-[640px] -translate-x-1/2" />
      <div className="relative z-10 w-full max-w-[440px]">
        <Link href="/" className="mx-auto mb-8 flex w-fit items-center gap-2.5">
          <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-slate-950 text-white shadow-sm"><Command size={18} /></span>
          <span className="text-base font-semibold tracking-tight text-slate-950">dev<span className="text-violet-600">sphere</span></span>
        </Link>
        <section className="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-[0_12px_40px_rgba(15,23,42,0.07)] sm:p-8">{children}</section>
        <p className="mt-6 text-center text-xs text-slate-400">{footer}</p>
      </div>
    </main>
  );
}

export function LoginPage() {
  const [identity, setIdentity] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const { login } = useSession();
  const router = useRouter();

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await login(identity.trim(), password);
      router.push("/");
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthFrame footer={<>New to DevSphere? <Link href="/register" className="font-medium text-violet-700 hover:text-violet-900">Create an account</Link></>}>
      <div className="mb-6"><h1 className="text-2xl font-semibold tracking-tight text-slate-950">Welcome back</h1><p className="mt-1.5 text-sm text-slate-500">Sign in to pick up where your team left off.</p></div>
      {error && <Notice tone="error" className="mb-5">{error}</Notice>}
      <form className="space-y-4" onSubmit={submit}>
        <label htmlFor="login-identity" className="block text-sm font-medium text-slate-700">Username or email<input id="login-identity" name="identity" autoComplete="username" required maxLength={254} value={identity} onChange={(event) => setIdentity(event.target.value)} className="form-control mt-1.5" placeholder="you@example.com" /></label>
        <PasswordInput id="login-password" label="Password" value={password} onChange={(event) => setPassword(event.target.value)} autoComplete="current-password" />
        <Button type="submit" className="w-full" disabled={busy}>{busy ? "Signing in…" : "Sign in"} <ArrowRight size={15} /></Button>
      </form>
      <p className="mt-5 text-center text-[11px] leading-5 text-slate-400">Accounts and sessions are stored in the DevSphere database.</p>
    </AuthFrame>
  );
}

export function RegisterPage() {
  const [name, setName] = useState("");
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);
  const router = useRouter();

  async function submit(event) {
    event.preventDefault();
    if (password !== confirmation) {
      setError("Passwords do not match.");
      return;
    }
    if (!/^[a-zA-Z0-9_]{3,30}$/.test(username)) {
      setError("Use 3–30 letters, numbers, or underscores for your username.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      await api.register({
        fullName: name.trim(),
        username: username.trim(),
        email: email.trim(),
        password,
        confirmPassword: confirmation,
        skills: "",
      });
      setNotice("Account created. Sign in with your new credentials.");
      router.push("/login");
    } catch (requestError) {
      setError(errorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthFrame footer={<>Already have an account? <Link href="/login" className="font-medium text-violet-700 hover:text-violet-900">Sign in</Link></>}>
      <div className="mb-6"><h1 className="text-2xl font-semibold tracking-tight text-slate-950">Create your account</h1><p className="mt-1.5 text-sm text-slate-500">A better home for the work you&apos;re building.</p></div>
      {notice && <Notice tone="success" className="mb-5">{notice}</Notice>}
      <form className="space-y-4" onSubmit={submit}>
        <label htmlFor="register-name" className="block text-sm font-medium text-slate-700">Full name<input id="register-name" required minLength={2} maxLength={150} autoComplete="name" value={name} onChange={(event) => setName(event.target.value)} className="form-control mt-1.5" placeholder="Alex Morgan" /></label>
        <label htmlFor="register-username" className="block text-sm font-medium text-slate-700">Username<input id="register-username" required minLength={3} maxLength={30} autoComplete="username" value={username} onChange={(event) => setUsername(event.target.value)} className="form-control mt-1.5" placeholder="alexmorgan" /><span className="mt-1 block text-[11px] font-normal text-slate-400">Letters, numbers, and underscores.</span></label>
        <label htmlFor="register-email" className="block text-sm font-medium text-slate-700">Email<input id="register-email" type="email" required maxLength={254} autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} className="form-control mt-1.5" placeholder="you@example.com" /></label>
        <PasswordInput id="register-password" label="Password" value={password} onChange={(event) => setPassword(event.target.value)} autoComplete="new-password" />
        <PasswordInput id="register-confirm" label="Confirm password" value={confirmation} onChange={(event) => setConfirmation(event.target.value)} autoComplete="new-password" />
        {error && <p role="alert" className="text-sm text-rose-600">{error}</p>}
        <p className="flex items-start gap-2 text-[11px] leading-5 text-slate-500"><Check size={14} className="mt-0.5 shrink-0 text-emerald-600" />Passwords are hashed with BCrypt before they reach the database.</p>
        <Button type="submit" className="w-full" disabled={busy}>{busy ? "Creating account…" : "Create account"} <ArrowRight size={15} /></Button>
      </form>
    </AuthFrame>
  );
}
