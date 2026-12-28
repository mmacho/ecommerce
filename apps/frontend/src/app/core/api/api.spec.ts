import { describe, expect, it } from 'vitest';
import { apiUrl } from './api';

describe('apiUrl', () => {
  it('builds an URL from the configured API base', () => {
    expect(apiUrl('/api/products')).toBe('http://localhost:8080/api/products');
  });
});
