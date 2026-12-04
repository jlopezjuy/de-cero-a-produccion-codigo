import '../../data/services/api_client.dart';

/// What to tell the seller for each way a call can fail.
String messageFor(Object error) {
  if (error is! ApiException) return 'Algo salió mal. Probá de nuevo.';
  return switch (error.kind) {
    ApiErrorKind.unauthorized => 'Tu sesión venció. Ingresá de nuevo.',
    ApiErrorKind.unreachable => 'No pudimos conectarnos. Revisá tu conexión.',
    ApiErrorKind.server || ApiErrorKind.rejected => 'Algo salió mal de nuestro lado. Probá de nuevo en un rato.',
  };
}
