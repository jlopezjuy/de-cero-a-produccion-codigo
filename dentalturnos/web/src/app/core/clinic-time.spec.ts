import { describe, expect, it } from 'vitest';
import { clinicDate, clinicMinutes, dayBounds, shiftDay } from './clinic-time';

// The clinic is in Buenos Aires (UTC-3, no daylight saving). The server stores UTC instants.
describe('clinic time', () => {
  it('a day runs from 03:00Z to 03:00Z the next day', () => {
    expect(dayBounds('2027-04-05')).toEqual({ from: '2027-04-05T03:00:00.000Z', to: '2027-04-06T03:00:00.000Z' });
  });

  it('an evening appointment belongs to the clinic day, not to the UTC day', () => {
    // 23:30 in the clinic on 5 April is already 6 April in UTC.
    expect(clinicDate('2027-04-06T02:30:00Z')).toBe('2027-04-05');
    expect(clinicMinutes('2027-04-06T02:30:00Z')).toBe(23 * 60 + 30);
  });

  it('a morning appointment keeps its clinic hour', () => {
    expect(clinicDate('2027-04-05T11:00:00Z')).toBe('2027-04-05');
    expect(clinicMinutes('2027-04-05T11:00:00Z')).toBe(8 * 60);
  });

  it('the first instant of the day is inside it and the last instant of the previous day is not', () => {
    const { from, to } = dayBounds('2027-04-05');
    expect(clinicDate(from)).toBe('2027-04-05');
    expect(clinicDate(new Date(Date.parse(to) - 1).toISOString())).toBe('2027-04-05');
    expect(clinicDate(to)).toBe('2027-04-06');
  });

  it('shifts days across month and year ends', () => {
    expect(shiftDay('2027-04-30', 1)).toBe('2027-05-01');
    expect(shiftDay('2027-01-01', -1)).toBe('2026-12-31');
    expect(shiftDay('2028-02-28', 1)).toBe('2028-02-29');
  });
});
