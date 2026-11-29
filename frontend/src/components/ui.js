"use client";

import Link from "next/link";
import { X } from "lucide-react";

const buttonStyles = {
  primary: "bg-slate-950 text-white hover:bg-slate-800 shadow-sm",
  secondary: "border border-slate-200 bg-white text-slate-700 hover:bg-slate-50",
  subtle: "text-slate-600 hover:bg-slate-100",
  danger: "bg-rose-600 text-white hover:bg-rose-700",
};

export function Button({
  children,
  variant = "primary",
  size = "default",
  className = "",
  href,
  type = "button",
  ...props
}) {
  const classes = `inline-flex min-h-10 items-center justify-center gap-2 rounded-lg px-4 text-sm font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-violet-500 focus-visible:ring-offset-2 disabled:pointer-events-none disabled:opacity-50 ${buttonStyles[variant]} ${size === "small" ? "min-h-8 px-3 text-xs" : ""} ${className}`;
  if (href) {
    return <Link href={href} className={classes} {...props}>{children}</Link>;
  }
  return <button type={type} className={classes} {...props}>{children}</button>;
}

const badgeStyles = {
  Active: "bg-emerald-50 text-emerald-700 ring-emerald-600/15",
  Planning: "bg-amber-50 text-amber-700 ring-amber-600/15",
  Completed: "bg-slate-100 text-slate-600 ring-slate-500/10",
  "In progress": "bg-blue-50 text-blue-700 ring-blue-600/15",
  Open: "bg-violet-50 text-violet-700 ring-violet-600/15",
  Resolved: "bg-emerald-50 text-emerald-700 ring-emerald-600/15",
  Closed: "bg-slate-100 text-slate-600 ring-slate-500/10",
  Bug: "bg-rose-50 text-rose-700 ring-rose-600/15",
  Feature: "bg-violet-50 text-violet-700 ring-violet-600/15",
  Task: "bg-sky-50 text-sky-700 ring-sky-600/15",
  Critical: "bg-rose-50 text-rose-700 ring-rose-600/15",
  High: "bg-orange-50 text-orange-700 ring-orange-600/15",
  Medium: "bg-amber-50 text-amber-700 ring-amber-600/15",
  Low: "bg-slate-100 text-slate-600 ring-slate-500/10",
  default: "bg-slate-100 text-slate-600 ring-slate-500/10",
};

export function Badge({ children, className = "" }) {
  const label = String(children);
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-medium ring-1 ring-inset ${badgeStyles[label] || badgeStyles.default} ${className}`}>
      {children}
    </span>
  );
}

export function Avatar({ initials = "DS", size = "md", className = "" }) {
  const sizes = { sm: "h-7 w-7 text-[10px]", md: "h-9 w-9 text-xs", lg: "h-14 w-14 text-base" };
  return (
    <span className={`inline-flex shrink-0 items-center justify-center rounded-full bg-violet-100 font-semibold text-violet-700 ring-2 ring-white ${sizes[size]} ${className}`} aria-label={`Avatar ${initials}`}>
      {initials}
    </span>
  );
}

export function Modal({ title, description, onClose, children, size = "max-w-lg" }) {
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-slate-950/35 p-0 backdrop-blur-[2px] sm:items-center sm:p-5" onMouseDown={(event) => {
      if (event.target === event.currentTarget) onClose();
    }}>
      <section role="dialog" aria-modal="true" aria-labelledby="modal-title" className={`w-full ${size} rounded-t-2xl bg-white p-5 shadow-2xl sm:rounded-2xl sm:p-6`}>
        <div className="mb-5 flex items-start justify-between gap-4">
          <div>
            <h2 id="modal-title" className="text-lg font-semibold tracking-tight text-slate-950">{title}</h2>
            {description && <p className="mt-1 text-sm leading-6 text-slate-500">{description}</p>}
          </div>
          <button type="button" onClick={onClose} aria-label="Close dialog" className="rounded-lg p-2 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700">
            <X size={18} />
          </button>
        </div>
        {children}
      </section>
    </div>
  );
}

export function Field({ label, id, error, className = "", ...props }) {
  return (
    <label htmlFor={id} className={`block text-sm font-medium text-slate-700 ${className}`}>
      {label}
      <input id={id} className="mt-1.5 block min-h-11 w-full rounded-lg border border-slate-200 bg-white px-3.5 text-sm font-normal text-slate-900 outline-none transition placeholder:text-slate-400 focus:border-violet-400 focus:ring-4 focus:ring-violet-100" aria-invalid={Boolean(error)} aria-describedby={error ? `${id}-error` : undefined} {...props} />
      {error && <span id={`${id}-error`} className="mt-1 block text-xs font-normal text-rose-600">{error}</span>}
    </label>
  );
}

export function Notice({ children, tone = "info", className = "" }) {
  const tones = {
    info: "border-violet-100 bg-violet-50 text-violet-800",
    success: "border-emerald-100 bg-emerald-50 text-emerald-800",
    warning: "border-amber-100 bg-amber-50 text-amber-800",
    error: "border-rose-100 bg-rose-50 text-rose-800",
  };
  return <div role="status" className={`rounded-lg border px-3.5 py-3 text-sm leading-5 ${tones[tone]} ${className}`}>{children}</div>;
}

export function SectionHeading({ title, description, action }) {
  return (
    <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
      <div>
        <h2 className="text-base font-semibold tracking-tight text-slate-950">{title}</h2>
        {description && <p className="mt-1 text-sm text-slate-500">{description}</p>}
      </div>
      {action}
    </div>
  );
}

export function Card({ children, className = "" }) {
  return <section className={`rounded-xl border border-slate-200/80 bg-white shadow-[0_1px_2px_rgba(15,23,42,0.03)] ${className}`}>{children}</section>;
}

export function EmptyState({ title, description, action }) {
  return (
    <div className="flex min-h-52 flex-col items-center justify-center px-6 py-10 text-center">
      <h3 className="text-sm font-semibold text-slate-900">{title}</h3>
      <p className="mt-1 max-w-sm text-sm text-slate-500">{description}</p>
      {action && <div className="mt-4">{action}</div>}
    </div>
  );
}
