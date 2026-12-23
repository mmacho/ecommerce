import { environment } from '../../../environments/environment';

/** Single place where the API origin is composed. */
export function apiUrl(path: string): string {
  return `${environment.apiBaseUrl}${path}`;
}
