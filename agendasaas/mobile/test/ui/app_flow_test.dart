import 'package:agendasaas_mobile/app.dart';
import 'package:agendasaas_mobile/data/repositories/auth_repository.dart';
import 'package:agendasaas_mobile/data/repositories/booking_repository.dart';
import 'package:agendasaas_mobile/data/repositories/catalog_repository.dart';
import 'package:agendasaas_mobile/data/repositories/company_repository.dart';
import 'package:agendasaas_mobile/data/services/api_client.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:timezone/data/latest.dart' as tzdata;

import '../testing/fakes.dart';

void main() {
  // Saturday 2030-01-05 12:00 in Buenos Aires.
  final now = DateTime.utc(2030, 1, 5, 15);
  final monday9 = DateTime.utc(2030, 1, 7, 12); // 09:00 local

  late FakeCompanyRepository companies;
  late FakeAuthRepository auth;
  late FakeCatalogRepository catalog;
  late FakeBookingRepository bookings;

  setUpAll(() async {
    tzdata.initializeTimeZones();
    await initializeDateFormatting('es');
  });

  Future<void> launch(WidgetTester tester) async {
    await tester.binding.setSurfaceSize(const Size(390, 844));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    await tester.pumpWidget(
      MultiProvider(
        providers: [
          Provider<CompanyRepository>.value(value: companies),
          Provider<AuthRepository>.value(value: auth),
          Provider<CatalogRepository>.value(value: catalog),
          Provider<BookingRepository>.value(value: bookings),
        ],
        child: AgendaSaasApp(clock: () => now),
      ),
    );
    await tester.pumpAndSettle();
  }

  Color primary(WidgetTester tester) => tester.widget<MaterialApp>(find.byType(MaterialApp)).theme!.colorScheme.primary;

  setUp(() {
    companies = FakeCompanyRepository();
    auth = FakeAuthRepository();
    catalog = FakeCatalogRepository()..defaultSlots = [monday9, monday9.add(const Duration(minutes: 15))];
    bookings = FakeBookingRepository([]);
  });

  group('choosing the company', () {
    testWidgets('without a saved company the app asks for its code', (tester) async {
      await launch(tester);

      expect(find.text('Código del negocio'), findsOneWidget);
      expect(primary(tester), const Color(0xFF3A5BA0)); // the default brand
    });

    testWidgets('the code field keeps the hyphens of a slug as typed (no smart punctuation)', (tester) async {
      await launch(tester);

      final field = tester.widget<TextField>(find.byType(TextField));

      expect(field.smartDashesType, SmartDashesType.disabled);
      expect(field.smartQuotesType, SmartQuotesType.disabled);
      expect(field.autocorrect, isFalse);
    });

    testWidgets('an unknown code says so and stays', (tester) async {
      await launch(tester);

      await tester.enterText(find.byType(TextFormField), 'nope');
      await tester.tap(find.text('Continuar'));
      await tester.pumpAndSettle();

      expect(find.text('No encontramos ese negocio. Revisá el código.'), findsOneWidget);
      expect(companies.saved, isNull);
    });

    testWidgets('a known code shows the sign-in with the brand of that company', (tester) async {
      await launch(tester);

      await tester.enterText(find.byType(TextFormField), ' Estetica-Sur ');
      await tester.tap(find.text('Continuar'));
      await tester.pumpAndSettle();

      expect(companies.lookups, ['estetica-sur']);
      expect(find.text('Estética Sur'), findsWidgets);
      expect(find.text('Ingresar'), findsWidgets);
      expect(primary(tester), const Color(0xFF0B6E4F));
      expect(companies.saved, 'estetica-sur');
    });
  });

  group('signing in and up', () {
    setUp(() => companies.saved = 'barberia-norte');

    testWidgets('blank fields are not sent', (tester) async {
      await launch(tester);

      await tester.tap(find.widgetWithText(FilledButton, 'Ingresar'));
      await tester.pump();

      expect(find.text('Completá este dato'), findsNWidgets(2));
      expect(auth.logins, isEmpty);
    });

    testWidgets('a wrong password is explained', (tester) async {
      auth.loginFailure = const ApiException(ApiErrorKind.unauthorized, status: 401);
      await launch(tester);

      await tester.enterText(find.widgetWithText(TextFormField, 'Usuario'), 'ana');
      await tester.enterText(find.widgetWithText(TextFormField, 'Contraseña'), 'mala');
      await tester.tap(find.widgetWithText(FilledButton, 'Ingresar'));
      await tester.pumpAndSettle();

      expect(find.text('Usuario o contraseña incorrectos.'), findsOneWidget);
    });

    testWidgets('signing in shows my bookings', (tester) async {
      bookings.items = [booking(1, monday9)];
      await launch(tester);

      await tester.enterText(find.widgetWithText(TextFormField, 'Usuario'), 'ana');
      await tester.enterText(find.widgetWithText(TextFormField, 'Contraseña'), 'secreta');
      await tester.tap(find.widgetWithText(FilledButton, 'Ingresar'));
      await tester.pumpAndSettle();

      expect(auth.logins.single, (username: 'ana', password: 'secreta'));
      expect(find.text('Mis reservas'), findsOneWidget);
      expect(find.text('Corte'), findsOneWidget);
      expect(find.textContaining('09:00'), findsOneWidget);
    });

    testWidgets('creating an account signs up in this company and then signs in', (tester) async {
      await launch(tester);

      await tester.tap(find.text('Crear cuenta'));
      await tester.pumpAndSettle();
      await tester.enterText(find.widgetWithText(TextFormField, 'Nombre y apellido'), 'Ana Pérez');
      await tester.enterText(find.widgetWithText(TextFormField, 'Email'), 'ana@example.com');
      await tester.enterText(find.widgetWithText(TextFormField, 'Usuario'), 'ana');
      await tester.enterText(find.widgetWithText(TextFormField, 'Contraseña'), 'secreta');
      await tester.tap(find.widgetWithText(FilledButton, 'Crear cuenta'));
      await tester.pumpAndSettle();

      expect(auth.signUps.single.slug, 'barberia-norte');
      expect(auth.signUps.single.data.login, 'ana');
      expect(auth.logins.single.username, 'ana');
      expect(find.text('Mis reservas'), findsOneWidget);
    });

    testWidgets('a taken login is explained and nobody is signed in', (tester) async {
      auth.signUpFailure = const ApiException(ApiErrorKind.loginTaken, status: 400);
      await launch(tester);

      await tester.tap(find.text('Crear cuenta'));
      await tester.pumpAndSettle();
      await tester.enterText(find.widgetWithText(TextFormField, 'Nombre y apellido'), 'Ana Pérez');
      await tester.enterText(find.widgetWithText(TextFormField, 'Email'), 'ana@example.com');
      await tester.enterText(find.widgetWithText(TextFormField, 'Usuario'), 'ana');
      await tester.enterText(find.widgetWithText(TextFormField, 'Contraseña'), 'secreta');
      await tester.tap(find.widgetWithText(FilledButton, 'Crear cuenta'));
      await tester.pumpAndSettle();

      expect(find.text('Ese usuario ya existe. Elegí otro.'), findsOneWidget);
      expect(auth.logins, isEmpty);
    });
  });

  group('signed in', () {
    setUp(() {
      companies.saved = 'barberia-norte';
      auth.session = true;
    });

    testWidgets('with no bookings it invites to book', (tester) async {
      await launch(tester);

      expect(find.text('No tenés reservas próximas.'), findsOneWidget);
      expect(find.text('Reservar'), findsWidgets);
    });

    testWidgets('booking: service, professional, day, time, confirm', (tester) async {
      await launch(tester);

      await tester.tap(find.widgetWithText(FilledButton, 'Reservar'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Corte'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Bruno'));
      await tester.pumpAndSettle();
      await tester.tap(find.textContaining('Lun 7'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('09:00'));
      await tester.pumpAndSettle();

      expect(find.text('Confirmá tu reserva'), findsOneWidget);
      await tester.tap(find.widgetWithText(FilledButton, 'Confirmar'));
      await tester.pumpAndSettle();

      expect(bookings.requests.single, (professionalId: 10, serviceId: 1, startAt: monday9));
      expect(find.text('Mis reservas'), findsOneWidget);
      expect(find.text('Corte'), findsOneWidget);
    });

    testWidgets('a slot that was just taken sends the person back to the times with a message', (tester) async {
      bookings.bookFailure = const ApiException(ApiErrorKind.conflict, status: 409);
      await launch(tester);

      await tester.tap(find.widgetWithText(FilledButton, 'Reservar'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Corte'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('Bruno'));
      await tester.pumpAndSettle();
      await tester.tap(find.textContaining('Lun 7'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('09:00'));
      await tester.pumpAndSettle();
      await tester.tap(find.widgetWithText(FilledButton, 'Confirmar'));
      await tester.pumpAndSettle();

      expect(find.text('Ese horario se acaba de ocupar. Elegí otro.'), findsOneWidget);
      expect(find.text('Elegí un horario'), findsOneWidget);
    });

    testWidgets('cancelling asks for confirmation and then cancels', (tester) async {
      bookings.items = [booking(1, monday9)];
      await launch(tester);

      await tester.tap(find.text('Cancelar reserva'));
      await tester.pumpAndSettle();
      expect(bookings.cancelled, isEmpty);
      await tester.tap(find.text('Sí, cancelar'));
      await tester.pumpAndSettle();

      expect(bookings.cancelled, [1]);
      expect(find.text('No tenés reservas próximas.'), findsOneWidget);
    });

    testWidgets('keeping the booking in the dialog cancels nothing', (tester) async {
      bookings.items = [booking(1, monday9)];
      await launch(tester);

      await tester.tap(find.text('Cancelar reserva'));
      await tester.pumpAndSettle();
      await tester.tap(find.text('No, mantenerla'));
      await tester.pumpAndSettle();

      expect(bookings.cancelled, isEmpty);
      expect(find.text('Corte'), findsOneWidget);
    });

    testWidgets('an expired token goes back to the sign-in with a notice', (tester) async {
      bookings.loadFailure = const ApiException(ApiErrorKind.unauthorized, status: 401);
      await launch(tester);

      expect(find.text('Tu sesión venció. Ingresá de nuevo.'), findsOneWidget);
      expect(find.widgetWithText(FilledButton, 'Ingresar'), findsOneWidget);
    });

    testWidgets('signing out returns to the sign-in of the same company', (tester) async {
      await launch(tester);

      await tester.tap(find.byTooltip('Salir'));
      await tester.pumpAndSettle();

      expect(auth.session, isFalse);
      expect(find.widgetWithText(FilledButton, 'Ingresar'), findsOneWidget);
      expect(companies.saved, 'barberia-norte');
    });
  });
}
