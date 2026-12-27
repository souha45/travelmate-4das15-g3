import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { tap } from 'rxjs';
import { AuthService } from './auth.service';
import { ApiLogService } from './api-log.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const log = inject(ApiLogService);
  const started = performance.now();

  const isKeycloak = req.url.includes('/realms/') || req.url.includes('/keycloak/');
  const isNotification = req.url.includes('/notifications');

  let authReq = req;
  if (!isKeycloak && !req.headers.has('Authorization')) {
    const token = isNotification && auth.notificationToken()
      ? auth.notificationToken()
      : auth.token();
    if (token) {
      authReq = req.clone({
        setHeaders: { Authorization: `Bearer ${token}` },
      });
    }
  }

  return next(authReq).pipe(
    tap({
      next: (event) => {
        if (event instanceof HttpResponse) {
          log.add({
            method: req.method,
            url: req.urlWithParams,
            status: event.status,
            ok: true,
            durationMs: Math.round(performance.now() - started),
            requestBody: isKeycloak ? '[form-urlencoded credentials]' : req.body,
            responseBody: isKeycloak ? { token: '[JWT reçu]' } : event.body,
          });
        }
      },
      error: (err: unknown) => {
        const httpErr = err instanceof HttpErrorResponse ? err : null;
        log.add({
          method: req.method,
          url: req.urlWithParams,
          status: httpErr?.status ?? 0,
          ok: false,
          durationMs: Math.round(performance.now() - started),
          requestBody: isKeycloak ? '[form-urlencoded credentials]' : req.body,
          responseBody: httpErr?.error ?? httpErr?.message ?? String(err),
        });
      },
    })
  );
};
