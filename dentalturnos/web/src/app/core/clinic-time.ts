/** The clinic's time zone. Appointments are stored as UTC instants; the agenda is read in this zone. */
export const CLINIC_ZONE = 'America/Argentina/Buenos_Aires';

const partsFormat = new Intl.DateTimeFormat('en-CA', {
  timeZone: CLINIC_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
});

function parts(instant: string | Date): Record<string, string> {
  const date = typeof instant === 'string' ? new Date(instant) : instant;
  return Object.fromEntries(partsFormat.formatToParts(date).map(p => [p.type, p.value]));
}

/** The clinic's calendar day (yyyy-mm-dd) of an instant. */
export function clinicDate(instant: string | Date): string {
  const p = parts(instant);
  return `${p['year']}-${p['month']}-${p['day']}`;
}

/** Minutes since midnight, in clinic time. */
export function clinicMinutes(instant: string | Date): number {
  const p = parts(instant);
  return Number(p['hour']) * 60 + Number(p['minute']);
}

/** First instant of the clinic day and first instant of the next one, as UTC ISO strings. */
export function dayBounds(date: string): { from: string; to: string } {
  return { from: startOfClinicDay(date), to: startOfClinicDay(shiftDay(date, 1)) };
}

export function shiftDay(date: string, days: number): string {
  const d = new Date(`${date}T00:00:00Z`);
  d.setUTCDate(d.getUTCDate() + days);
  return d.toISOString().slice(0, 10);
}

/** Midnight of a clinic day. The zone has no daylight saving; if it ever does, the loop below corrects the offset. */
function startOfClinicDay(date: string): string {
  let guess = Date.parse(`${date}T00:00:00Z`);
  for (let i = 0; i < 3; i++) {
    const shown = clinicDate(new Date(guess));
    const minutes = clinicMinutes(new Date(guess));
    if (shown === date && minutes === 0) break;
    const shownMs = Date.parse(`${shown}T00:00:00Z`) + minutes * 60_000;
    guess += Date.parse(`${date}T00:00:00Z`) - shownMs;
  }
  return new Date(guess).toISOString();
}
