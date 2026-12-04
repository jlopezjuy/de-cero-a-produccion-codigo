import { describe, expect, it } from 'vitest';
import { STATUS_LABEL, nextStatuses } from './booking-status';

describe('booking status', () => {
  it('a pending booking can be confirmed or cancelled', () => {
    expect(nextStatuses('PENDING')).toEqual(['CONFIRMED', 'CANCELLED']);
  });

  it('a confirmed booking can be completed, marked as no-show or cancelled', () => {
    expect(nextStatuses('CONFIRMED')).toEqual(['COMPLETED', 'NO_SHOW', 'CANCELLED']);
  });

  it('a finished booking cannot change any more', () => {
    for (const done of ['CANCELLED', 'COMPLETED', 'NO_SHOW'] as const) expect(nextStatuses(done)).toEqual([]);
  });

  it('every status has a word, never only a colour', () => {
    expect(Object.values(STATUS_LABEL).every(label => label.length > 3)).toBe(true);
    expect(Object.keys(STATUS_LABEL)).toHaveLength(5);
  });
});
