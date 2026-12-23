import { HttpErrorResponse } from '@angular/common/http';
import type { ProblemDetail } from './models';

/** Turns any HTTP failure into a message safe to show to the user. */
export function problemMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const problem = error.error as ProblemDetail | null;
    if (problem?.errors?.length) {
      return problem.errors.map((issue) => `${issue.field}: ${issue.message}`).join(', ');
    }
    return problem?.detail ?? problem?.title ?? `Error HTTP ${error.status}`;
  }
  return 'Ha ocurrido un error inesperado.';
}
