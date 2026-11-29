import { describe, expect, it } from 'vitest';
import { formatMs, formatNumber, formatPercent, statusTone } from './format';

describe('format utilities', () => {
  it('formats numbers', () => expect(formatNumber(1234567)).toBe('1,234,567'));
  it('formats percentages', () => expect(formatPercent(3.14159)).toBe('3.14%'));
  it('formats latency', () => {
    expect(formatMs(250)).toBe('250ms');
    expect(formatMs(1500)).toBe('1.50s');
  });
  it('maps status tones', () => {
    expect(statusTone('PUBLISHED')).toBe('good');
    expect(statusTone('PENDING')).toBe('warn');
    expect(statusTone('REJECTED')).toBe('bad');
  });
});
