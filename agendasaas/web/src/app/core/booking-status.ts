export type BookingStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED' | 'NO_SHOW';

/** A word for every status: a state is never shown by colour alone. */
export const STATUS_LABEL: Record<BookingStatus, string> = {
  PENDING: 'Pendiente',
  CONFIRMED: 'Confirmada',
  CANCELLED: 'Cancelada',
  COMPLETED: 'Atendida',
  NO_SHOW: 'No vino',
};

/** A symbol next to the word, so the state reads in grey-scale too. */
export const STATUS_ICON: Record<BookingStatus, string> = {
  PENDING: '◔',
  CONFIRMED: '✓',
  CANCELLED: '✕',
  COMPLETED: '●',
  NO_SHOW: '!',
};

const NEXT: Record<BookingStatus, BookingStatus[]> = {
  PENDING: ['CONFIRMED', 'CANCELLED'],
  CONFIRMED: ['COMPLETED', 'NO_SHOW', 'CANCELLED'],
  CANCELLED: [],
  COMPLETED: [],
  NO_SHOW: [],
};

/** What the panel offers from this status. The server does not restrict transitions yet: this is an interface rule. */
export const nextStatuses = (status: BookingStatus): BookingStatus[] => NEXT[status];
