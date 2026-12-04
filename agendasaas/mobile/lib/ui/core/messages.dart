import '../../data/services/api_client.dart';

/// What to tell the customer for each way a call can fail.
String messageFor(Object error) {
  if (error is! ApiException) return 'Algo salió mal. Probá de nuevo.';
  return switch (error.kind) {
    ApiErrorKind.unauthorized => 'Tu sesión venció. Ingresá de nuevo.',
    ApiErrorKind.conflict => 'Ese horario se acaba de ocupar. Elegí otro.',
    ApiErrorKind.notFound => 'No encontramos lo que buscabas.',
    ApiErrorKind.loginTaken => 'Ese usuario ya existe. Elegí otro.',
    ApiErrorKind.emailTaken => 'Ese email ya está registrado.',
    ApiErrorKind.unreachable => 'No pudimos conectarnos. Revisá tu conexión.',
    ApiErrorKind.rejected => 'Revisá los datos e intentá de nuevo.',
    ApiErrorKind.server => 'Algo salió mal de nuestro lado. Probá de nuevo en un rato.',
  };
}
