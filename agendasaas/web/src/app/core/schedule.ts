/**
 * Dates and times of a company, which live in the company's time zone, not in the browser's.
 * A booking is stored as an instant; "the 4th at 10:30" only means something with a zone.
 */

/** Offset in ms of the zone at an instant (positive east of UTC). */
function offsetAt(instant: number, timeZone: string): number {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    hourCycle: 'h23',
    year: 'numeric',
    month: 'numeric',
    day: 'numeric',
    hour: 'numeric',
    minute: 'numeric',
    second: 'numeric',
  }).formatToParts(new Date(instant));
  const get = (type: string) => Number(parts.find(p => p.type === type)!.value);
  const asUtc = Date.UTC(get('year'), get('month') - 1, get('day'), get('hour'), get('minute'), get('second'));
  return asUtc - Math.floor(instant / 1000) * 1000;
}

/** The instant at which the wall clock of the zone shows this date and time (HH:MM). */
export function toInstant(date: string, time: string, timeZone: string): string {
  const [y, m, d] = date.split('-').map(Number);
  const [h, min] = time.split(':').map(Number);
  const wall = Date.UTC(y, m - 1, d, h, min);
  let instant = wall - offsetAt(wall, timeZone);
  instant = wall - offsetAt(instant, timeZone); // the offset may differ at the corrected instant (daylight saving)
  return new Date(instant).toISOString();
}

/** The whole day of the company as [from, to): usable as startAt.greaterThanOrEqual / startAt.lessThan. */
export function dayRange(date: string, timeZone: string): { from: string; to: string } {
  const next = new Date(Date.parse(date + 'T00:00:00Z') + 86_400_000).toISOString().slice(0, 10);
  return { from: toInstant(date, '00:00', timeZone), to: toInstant(next, '00:00', timeZone) };
}

/** HH:MM on the wall clock of the company. */
export function formatTime(instant: string, timeZone: string): string {
  return new Intl.DateTimeFormat('es-AR', { timeZone, hourCycle: 'h23', hour: '2-digit', minute: '2-digit' }).format(new Date(instant));
}

/** Today's date (YYYY-MM-DD) in the zone of the company. */
export function todayIn(timeZone: string, now: Date = new Date()): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(now);
}

/** Moves a YYYY-MM-DD date by whole days. */
export function addDays(date: string, days: number): string {
  return new Date(Date.parse(date + 'T00:00:00Z') + days * 86_400_000).toISOString().slice(0, 10);
}
