import { describe, expect, it } from 'vitest';
import { dayRange, formatTime, toInstant } from './schedule';

const BUENOS_AIRES = 'America/Argentina/Buenos_Aires'; // UTC-3 all year
const MADRID = 'Europe/Madrid'; // UTC+1 in winter, UTC+2 in summer

describe('company time zone', () => {
  it('builds the day of a company as an exact range of instants', () => {
    expect(dayRange('2026-12-04', BUENOS_AIRES)).toEqual({ from: '2026-12-04T03:00:00.000Z', to: '2026-12-05T03:00:00.000Z' });
  });

  it('follows daylight saving: a day in Madrid is 23 hours long when the clocks go forward', () => {
    const spring = dayRange('2026-03-29', MADRID);
    expect(spring).toEqual({ from: '2026-03-28T23:00:00.000Z', to: '2026-03-29T22:00:00.000Z' });
    expect(dayRange('2026-10-25', MADRID)).toEqual({ from: '2026-10-24T22:00:00.000Z', to: '2026-10-25T23:00:00.000Z' });
  });

  it('turns a date and a wall-clock time of the company into an instant', () => {
    expect(toInstant('2026-12-04', '10:30', BUENOS_AIRES)).toBe('2026-12-04T13:30:00.000Z');
    expect(toInstant('2026-07-01', '10:30', MADRID)).toBe('2026-07-01T08:30:00.000Z');
    expect(toInstant('2026-01-15', '10:30', MADRID)).toBe('2026-01-15T09:30:00.000Z');
  });

  it('shows an instant as the wall-clock time of the company, whatever the browser zone is', () => {
    expect(formatTime('2026-12-04T13:30:00Z', BUENOS_AIRES)).toBe('10:30');
    expect(formatTime('2026-12-04T13:30:00Z', MADRID)).toBe('14:30');
    expect(formatTime('2026-12-04T02:59:00Z', BUENOS_AIRES)).toBe('23:59');
  });
});
