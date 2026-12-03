import '../../data/services/api_client.dart';

/// What to tell the patient for each way a call can fail.
String messageFor(Object error) {
  if (error is! ApiException) return 'Algo salió mal. Probá de nuevo.';
  return switch (error.kind) {
    ApiErrorKind.unauthorized => 'Tu sesión venció. Ingresá de nuevo.',
    ApiErrorKind.slotTaken => 'Ese horario se acaba de ocupar. Elegí otro.',
    ApiErrorKind.slotNotAvailable => 'Ese horario ya no está disponible. Elegí otro.',
    ApiErrorKind.cancellationTooLate => 'Faltan menos de 24 h: llamá a la clínica para cancelar.',
    ApiErrorKind.unreachable => 'No pudimos conectarnos. Revisá tu conexión.',
    ApiErrorKind.server || ApiErrorKind.rejected => 'Algo salió mal de nuestro lado. Probá de nuevo en un rato.',
  };
}
