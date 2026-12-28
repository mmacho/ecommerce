import { HttpErrorResponse } from '@angular/common/http';
import { describe, expect, it } from 'vitest';
import { problemMessage } from './problem';

describe('problemMessage', () => {
  it('returns detail from API problem payload', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: { detail: 'Bad thing' },
    });
    expect(problemMessage(error)).toBe('Bad thing');
  });

  it('returns field errors from API problem payload', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: { errors: [{ field: 'email', message: 'invalid' }] },
    });
    expect(problemMessage(error)).toContain('email: invalid');
  });

  it('falls back to status text', () => {
    const error = new HttpErrorResponse({ status: 500, statusText: 'Server Error' });
    expect(problemMessage(error)).toBe('Error HTTP 500');
  });

  it('returns generic message for unknown errors', () => {
    expect(problemMessage('x')).toBe('Ha ocurrido un error inesperado.');
  });
});
