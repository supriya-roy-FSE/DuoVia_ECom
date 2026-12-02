import { HttpInterceptorFn } from '@angular/common/http';

const USER_SESSION_KEY = 'duovia_logged_in_user';
const ADMIN_SESSION_KEY = 'duovia_admin_session';

function getUserToken(): string | null {
  if (typeof localStorage === 'undefined') {
    return null;
  }

  const raw = localStorage.getItem(USER_SESSION_KEY);
  if (!raw) {
    return null;
  }

  try {
    const parsed = JSON.parse(raw) as { authToken?: string | null };
    return parsed.authToken?.trim() ? parsed.authToken : null;
  } catch {
    return null;
  }
}

function getAdminToken(): string | null {
  if (typeof sessionStorage === 'undefined') {
    return null;
  }

  const token = sessionStorage.getItem(ADMIN_SESSION_KEY);
  return token && token.trim() ? token : null;
}

export const authTokenInterceptor: HttpInterceptorFn = (req, next) => {
  const hasBearer = req.headers.has('Authorization');
  if (hasBearer) {
    return next(req);
  }

  const token = req.url.includes('/api/admin/')
    ? (getAdminToken() ?? getUserToken())
    : (getUserToken() ?? getAdminToken());

  if (!token) {
    return next(req);
  }

  return next(req.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`
    }
  }));
};
