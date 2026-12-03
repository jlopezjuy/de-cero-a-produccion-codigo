import { AppointmentDto } from '../api/models/appointment-dto';

export type AppointmentStatus = AppointmentDto['status'];

export const STATUS_LABEL: Record<AppointmentStatus, string> = {
  BOOKED: 'Reservado',
  CONFIRMED: 'Confirmado',
  CANCELLED: 'Cancelado',
  COMPLETED: 'Atendido',
  NO_SHOW: 'No vino',
};
