export const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL;

export class ApiError extends Error {
  constructor(message, status, details) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.details = details;
  }
}

export async function requestApi(path, options = {}) {
  if (!API_BASE_URL) {
    throw new Error("Set NEXT_PUBLIC_API_BASE_URL before making backend requests.");
  }
  if (!path.startsWith("/") || path.startsWith("//")) {
    throw new Error("API paths must be relative to the configured backend base URL.");
  }

  const headers = new Headers(options.headers);
  headers.set("Accept", "application/json");
  const method = (options.method || "GET").toUpperCase();
  if (!["GET", "HEAD", "OPTIONS", "TRACE"].includes(method)) {
    headers.set("X-XSRF-TOKEN", await getCsrfToken());
  }
  if (options.body && !(options.body instanceof FormData) && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  const response = await fetch(`${API_BASE_URL.replace(/\/$/, "")}${path}`, {
    ...options,
    method,
    headers,
    credentials: "include",
  });

  if (!response.ok) {
    const details = await response.text();
    throw new ApiError(`Backend request failed (${response.status}).`, response.status, details);
  }

  if (response.status === 204) return null;
  return response.json();
}

async function getCsrfToken() {
  const response = await fetch(`${API_BASE_URL.replace(/\/$/, "")}/api/auth/csrf`, {
    headers: new Headers({ Accept: "application/json" }),
    credentials: "include",
  });
  if (!response.ok) {
    const details = await response.text();
    throw new ApiError(`Could not initialize backend CSRF protection (${response.status}).`, response.status, details);
  }
  const payload = await response.json();
  if (typeof payload.csrfToken !== "string" || payload.csrfToken.length === 0) {
    throw new Error("Backend CSRF endpoint returned an invalid token.");
  }
  return payload.csrfToken;
}
