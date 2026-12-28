import { describe, expect, it } from 'vitest';
import { money, shortDate } from './format';

describe('format utils', () => {
  it('formats money in EUR', () => {
    expect(money(12.5)).toContain('12');
    expect(money(undefined)).toContain('0');
  });

  it('formats short date and handles missing value', () => {
    expect(shortDate('2026-01-02T10:00:00Z')).toContain('2026');
    expect(shortDate(undefined)).toBe('');
  });
});
