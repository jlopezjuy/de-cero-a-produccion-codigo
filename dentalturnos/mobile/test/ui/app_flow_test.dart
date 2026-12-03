import 'package:dentalturnos_mobile/app.dart';
import 'package:dentalturnos_mobile/data/repositories/appointment_repository.dart';
import 'package:dentalturnos_mobile/data/repositories/auth_repository.dart';
import 'package:dentalturnos_mobile/data/repositories/catalog_repository.dart';
import 'package:dentalturnos_mobile/data/services/api_client.dart';
import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'package:provider/provider.dart';

import '../testing/fakes.dart';

void main() {
  // Thursday 2026-12-03 10:00 at the clinic.
  final now = DateTime.utc(2026, 12, 3, 13);

  late FakeAuthRepository auth;
  late FakeAppointmentRepository appointments;
  late FakeCatalogRepository catalog;

  setUpAll(() => initializeDateFormatting('es'));

  Future<void> launch(WidgetTester tester) async {
    await tester.binding.setSurfaceSize(const Size(390, 844));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    await tester.pumpWidget(
      MultiProvider(
        providers: [
          Provider<AuthRepository>.value(value: auth),
          Provider<AppointmentRepository>.value(value: appointments),
          Provider<CatalogRepository>.value(value: catalog),
        ],
        child: DentalTurnosApp(clock: () => now),
      ),
    );
    await tester.pumpAndSettle();
  }

  setUp(() {
    auth = FakeAuthRepository();
    appointments = FakeAppointmentRepository([]);
    catalog = FakeCatalogRepository();
  });

  group('login', () {
    testWidgets('without a session the app opens on the login', (tester) async {
      await launch(tester);

      expect(find.text('Ingresar'), findsOneWidget);
      expect(find.text('Mis turnos'), findsNothing);
    });

    testWidgets('blank fields are not sent', (tester) async {
      await launch(tester);

      await tester.tap(find.text('Ingresar'));
      await tester.pump();

      expect(find.text('Completá este dato'), findsNWidgets(2));
      expect(auth.attempts, isEmpty);
    });

    testWidgets('wrong credentials show a message and stay on the login', (tester) async {
      auth.loginFailure = apiExpired;
      await launch(tester);

      await tester.enterText(find.widgetWithText(TextFormField, 'Usuario'), 'ana');
      await tester.enterText(find.widgetWithText(TextFormField, 'Contraseña'), 'mala');
      await tester.tap(find.text('Ingresar'));
      await tester.pumpAndSettle();

      expect(find.text('Usuario o contraseña incorrectos.'), findsOneWidget);
      expect(find.text('Mis turnos'), findsNothing);
    });

    testWidgets('a good login lands on Mis turnos', (tester) async {
      await launch(tester);

      await tester.enterText(find.widgetWithText(TextFormField, 'Usuario'), 'ana');
      await tester.enterText(find.widgetWithText(TextFormField, 'Contraseña'), 'secreta');
      await tester.tap(find.text('Ingresar'));
      await tester.pumpAndSettle();

      expect(auth.attempts.single, (username: 'ana', password: 'secreta'));
      expect(find.text('Mis turnos'), findsOneWidget);
    });

    testWidgets('a stored session skips the login', (tester) async {
      auth.session = true;
      await launch(tester);

      expect(find.text('Mis turnos'), findsOneWidget);
      expect(find.text('Ingresar'), findsNothing);
    });
  });

  group('mis turnos', () {
    setUp(() => auth.session = true);

    testWidgets('shows the next appointment in clinic time with the right label', (tester) async {
      // 09:30 at the clinic tomorrow.
      appointments.items = [appointment(1, DateTime.utc(2026, 12, 4, 12, 30))];
      await launch(tester);

      expect(find.text('TU PRÓXIMO TURNO'), findsOneWidget);
      expect(find.text('Mañana'), findsOneWidget);
      expect(find.text('09:30'), findsOneWidget);
    });

    testWidgets('an appointment without a known specialty shows only the office, with no stray separator', (tester) async {
      appointments.items = [appointment(1, now.add(const Duration(days: 3)), specialty: '')];
      await launch(tester);

      expect(find.text('Consultorio 1'), findsOneWidget);
    });

    testWidgets('an empty list says so and still offers to book', (tester) async {
      await launch(tester);

      expect(find.text('No tenés turnos próximos'), findsOneWidget);
      expect(find.text('Reservar turno'), findsOneWidget);
    });

    testWidgets('cancelling asks first, then calls the API and moves it to history', (tester) async {
      appointments.items = [appointment(1, now.add(const Duration(days: 3)))];
      await launch(tester);

      await tester.tap(find.text('Cancelar turno'));
      await tester.pumpAndSettle();
      expect(find.textContaining('¿Cancelar el turno'), findsOneWidget);
      expect(appointments.cancelled, isEmpty);

      await tester.tap(find.text('Sí, cancelar'));
      await tester.pumpAndSettle();

      expect(appointments.cancelled, [1]);
      expect(find.text('Turno cancelado. La clínica ya lo sabe.'), findsOneWidget);
      expect(find.text('No tenés turnos próximos'), findsOneWidget);
    });

    testWidgets('"Volver" in the confirmation cancels nothing', (tester) async {
      appointments.items = [appointment(1, now.add(const Duration(days: 3)))];
      await launch(tester);

      await tester.tap(find.text('Cancelar turno'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Volver'));
      await tester.pumpAndSettle();

      expect(appointments.cancelled, isEmpty);
    });

    testWidgets('inside 24 h there is no cancel button, only the phone hint', (tester) async {
      appointments.items = [appointment(1, now.add(const Duration(hours: 5)))];
      await launch(tester);

      expect(find.text('Cancelar turno'), findsNothing);
      expect(find.textContaining('llamá a la clínica'), findsOneWidget);
    });

    testWidgets('an expired token sends the patient to the login with a notice', (tester) async {
      appointments.loadFailure = apiExpired;
      await launch(tester);

      expect(find.text('Ingresar'), findsOneWidget);
      expect(find.text('Tu sesión venció. Ingresá de nuevo.'), findsOneWidget);
    });

    testWidgets('when the list cannot be loaded the patient can retry', (tester) async {
      appointments.loadFailure = const ApiException(ApiErrorKind.unreachable);
      await launch(tester);
      expect(find.text('No pudimos conectarnos. Revisá tu conexión.'), findsOneWidget);

      appointments
        ..loadFailure = null
        ..items = [appointment(1, now.add(const Duration(days: 3)))];
      await tester.tap(find.text('Reintentar'));
      await tester.pumpAndSettle();

      expect(find.text('TU PRÓXIMO TURNO'), findsOneWidget);
    });

    testWidgets('signing out returns to the login', (tester) async {
      await launch(tester);

      await tester.tap(find.text('Salir'));
      await tester.pumpAndSettle();

      expect(find.text('Ingresar'), findsOneWidget);
      expect(auth.session, isFalse);
    });
  });

  group('reservar', () {
    final nineAm = DateTime.utc(2026, 12, 4, 12);

    setUp(() {
      auth.session = true;
      catalog.slotList = [freeSlot(nineAm), freeSlot(nineAm.add(const Duration(minutes: 30)))];
    });

    Future<void> walkToTimes(WidgetTester tester) async {
      await launch(tester);
      await tester.tap(find.text('Reservar turno'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Ortodoncia'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Lucía Paz'));
      await tester.pumpAndSettle();
      await tester.tap(find.textContaining('Viernes 4 de diciembre'));
      await tester.pumpAndSettle();
    }

    testWidgets('specialty, dentist, day, time and confirm create the booking and refresh the list', (tester) async {
      await walkToTimes(tester);
      expect(find.text('09:00'), findsOneWidget);
      expect(find.text('09:30'), findsOneWidget);

      await tester.tap(find.text('09:30'));
      await tester.pumpAndSettle();
      expect(find.text('Confirmá tu turno'), findsOneWidget);

      await tester.tap(find.text('Confirmar turno'));
      await tester.pumpAndSettle();

      expect(appointments.bookings.single.dentistId, 10);
      expect(appointments.bookings.single.slot.startAt, nineAm.add(const Duration(minutes: 30)));
      expect(find.text('Listo, te esperamos.'), findsOneWidget);

      await tester.tap(find.text('Ver mis turnos'));
      await tester.pumpAndSettle();

      expect(find.text('Mis turnos'), findsOneWidget);
      expect(find.text('TU PRÓXIMO TURNO'), findsOneWidget);
    });

    testWidgets('the system back button steps back through the wizard before leaving it', (tester) async {
      await walkToTimes(tester);

      await tester.tap(find.byType(BackButton));
      await tester.pumpAndSettle();
      expect(find.text('Elegí el día'), findsOneWidget);

      await tester.tap(find.byType(BackButton));
      await tester.pumpAndSettle();
      expect(find.text('Elegí profesional'), findsOneWidget);

      await tester.tap(find.byType(BackButton));
      await tester.pumpAndSettle();
      expect(find.text('¿Qué necesitás?'), findsOneWidget);

      await tester.tap(find.byType(BackButton));
      await tester.pumpAndSettle();
      expect(find.text('Mis turnos'), findsOneWidget);
    });

    testWidgets('a slot taken by somebody else returns to the times with a message', (tester) async {
      await walkToTimes(tester);
      await tester.tap(find.text('09:00'));
      await tester.pumpAndSettle();
      appointments.bookFailure = apiTaken;
      catalog.slotList = [freeSlot(nineAm.add(const Duration(minutes: 30)))];

      await tester.tap(find.text('Confirmar turno'));
      await tester.pumpAndSettle();

      expect(find.text('Elegí el horario'), findsOneWidget);
      expect(find.text('Ese horario se acaba de ocupar. Elegí otro.'), findsOneWidget);
      expect(find.text('09:00'), findsNothing);
      expect(find.text('09:30'), findsOneWidget);
    });

    testWidgets('a specialty without dentists says so', (tester) async {
      await launch(tester);
      await tester.tap(find.text('Reservar turno'));
      await tester.pumpAndSettle();

      await tester.tap(find.text('Odontología general'));
      await tester.pumpAndSettle();

      expect(find.text('No hay profesionales disponibles para esta especialidad.'), findsOneWidget);
    });

    testWidgets('a day without free times says so', (tester) async {
      catalog.slotList = [];
      await walkToTimes(tester);

      expect(find.text('No quedan horarios este día. Probá con otro.'), findsOneWidget);
    });
  });
}
