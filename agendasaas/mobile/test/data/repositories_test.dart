import 'dart:convert';

import 'package:agendasaas_mobile/data/repositories/auth_repository.dart';
import 'package:agendasaas_mobile/data/repositories/booking_repository.dart';
import 'package:agendasaas_mobile/data/repositories/catalog_repository.dart';
import 'package:agendasaas_mobile/data/repositories/company_repository.dart';
import 'package:agendasaas_mobile/data/services/api_client.dart';
import 'package:agendasaas_mobile/data/services/token_store.dart';
import 'package:agendasaas_mobile/domain/models/booking.dart';
import 'package:agendasaas_mobile/utils/result.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  late InMemoryTokenStore tokens;
  late List<http.Request> sent;
  late http.Response Function(http.Request) answer;

  http.Response json(Object body, [int status = 200]) => http.Response(jsonEncode(body), status, headers: {'content-type': 'application/json'});

  ApiClient api() {
    sent = [];
    return ApiClient(
      baseUrl: Uri.parse('http://api.test'),
      tokens: tokens,
      httpClient: MockClient((request) async {
        sent.add(request);
        return answer(request);
      }),
    );
  }

  setUp(() => tokens = InMemoryTokenStore());

  group('CompanyRepositoryRemote', () {
    test('reads the public company by slug', () async {
      answer = (_) => json({'name': 'Estética Sur', 'slug': 'estetica-sur', 'timezone': 'America/Argentina/Buenos_Aires', 'brandColor': '#0B6E4F', 'radiusPx': 4});
      final repo = CompanyRepositoryRemote(api: api(), store: InMemoryCompanyStore());

      final result = await repo.bySlug('estetica-sur');

      expect(sent.single.url.path, '/api/public/companies/estetica-sur');
      final company = (result as Ok).value;
      expect((company.name, company.brandColor, company.radiusPx), ('Estética Sur', '#0B6E4F', 4));
    });

    test('remembers and forgets the chosen company', () async {
      final repo = CompanyRepositoryRemote(api: api(), store: InMemoryCompanyStore());

      await repo.remember('estetica-sur');
      expect(await repo.savedSlug(), 'estetica-sur');
      await repo.forget();
      expect(await repo.savedSlug(), isNull);
    });
  });

  group('AuthRepositoryRemote', () {
    test('login stores the id_token', () async {
      answer = (_) => json({'id_token': 'jwt'});
      final repo = AuthRepositoryRemote(api: api(), tokens: tokens);

      final result = await repo.login('ana', 'secret');

      expect(result, isA<Ok<void>>());
      expect(await tokens.read(), 'jwt');
      expect(jsonDecode(sent.single.body), {'username': 'ana', 'password': 'secret', 'rememberMe': true});
    });

    test('a wrong password is an error and stores nothing', () async {
      answer = (_) => json({'message': 'error.http.401'}, 401);
      final repo = AuthRepositoryRemote(api: api(), tokens: tokens);

      expect(await repo.login('ana', 'nope'), isA<Error<void>>());
      expect(await tokens.read(), isNull);
    });

    test('sign-up posts the data to the company of the slug', () async {
      answer = (_) => http.Response('', 201);
      final repo = AuthRepositoryRemote(api: api(), tokens: tokens);

      final result = await repo.signUp('barberia-norte', (fullName: 'Ana Pérez', email: 'ana@example.com', login: 'ana', password: 'secret', phone: ''));

      expect(result, isA<Ok<void>>());
      expect(sent.single.url.path, '/api/public/companies/barberia-norte/signup');
      expect(jsonDecode(sent.single.body), {'login': 'ana', 'email': 'ana@example.com', 'password': 'secret', 'fullName': 'Ana Pérez'});
    });

    test('logout clears the token', () async {
      await tokens.save('jwt');

      await AuthRepositoryRemote(api: api(), tokens: tokens).logout();

      expect(await tokens.read(), isNull);
    });
  });

  group('CatalogRepositoryRemote', () {
    test('reads the catalogue', () async {
      answer = (_) => json({
        'company': {'name': 'Barbería Norte', 'slug': 'barberia-norte', 'timezone': 'America/Argentina/Buenos_Aires', 'brandColor': '#3A5BA0', 'radiusPx': 8},
        'branches': [
          {'id': 100, 'name': 'Centro', 'address': null},
        ],
        'professionals': [
          {'id': 10, 'name': 'Bruno', 'branchId': 100},
        ],
        'services': [
          {'id': 1, 'name': 'Corte', 'durationMinutes': 30, 'price': 12000.0},
        ],
      });

      final catalog = (await CatalogRepositoryRemote(api()).catalog() as Ok).value;

      expect(sent.single.url.path, '/api/me/catalog');
      expect(catalog.company.name, 'Barbería Norte');
      expect(catalog.professionals.single.branchId, 100);
      expect(catalog.services.single.durationMinutes, 30);
      expect(catalog.services.single.price, 12000);
    });

    test('free slots are asked by service, professional and day, and come back as UTC instants', () async {
      answer = (_) => json(['2030-01-07T12:30:00Z', '2030-01-07T12:45:00Z']);

      final slots = (await CatalogRepositoryRemote(api()).freeSlots(serviceId: 1, professionalId: 10, day: DateTime.utc(2030, 1, 7)) as Ok).value;

      expect(sent.single.url.path, '/api/me/availability');
      expect(sent.single.url.queryParameters, {'serviceId': '1', 'professionalId': '10', 'date': '2030-01-07'});
      expect(slots, [DateTime.utc(2030, 1, 7, 12, 30), DateTime.utc(2030, 1, 7, 12, 45)]);
      expect(slots.first.isUtc, isTrue);
    });
  });

  group('BookingRepositoryRemote', () {
    final bookingJson = {
      'id': 5,
      'startAt': '2030-01-07T13:00:00Z',
      'endAt': '2030-01-07T13:30:00Z',
      'status': 'PENDING',
      'serviceName': 'Corte',
      'professionalName': 'Bruno',
      'branchName': 'Centro',
    };

    test('lists my bookings', () async {
      answer = (_) => json([bookingJson, {...bookingJson, 'id': 6, 'status': 'NO_SHOW'}]);

      final items = (await BookingRepositoryRemote(api()).mine() as Ok).value;

      expect(sent.single.url.path, '/api/me/bookings');
      expect(items.map((b) => b.status), [BookingStatus.pending, BookingStatus.noShow]);
      expect(items.first.startAt, DateTime.utc(2030, 1, 7, 13));
    });

    test('books by ids and a UTC start, nothing else', () async {
      answer = (_) => json(bookingJson, 201);

      final created = (await BookingRepositoryRemote(api()).book(professionalId: 10, serviceId: 1, startAt: DateTime.utc(2030, 1, 7, 13)) as Ok).value;

      expect(sent.single.method, 'POST');
      expect(sent.single.url.path, '/api/me/bookings');
      expect(jsonDecode(sent.single.body), {'professionalId': 10, 'serviceId': 1, 'startAt': '2030-01-07T13:00:00.000Z'});
      expect(created.id, 5);
    });

    test('a taken slot is a conflict error', () async {
      answer = (_) => json({'detail': 'That time is not available.'}, 409);

      final result = await BookingRepositoryRemote(api()).book(professionalId: 10, serviceId: 1, startAt: DateTime.utc(2030, 1, 7, 13));

      expect(((result as Error).error as ApiException).kind, ApiErrorKind.conflict);
    });

    test('cancels by id', () async {
      answer = (_) => json({...bookingJson, 'status': 'CANCELLED'});

      final cancelled = (await BookingRepositoryRemote(api()).cancel(5) as Ok).value;

      expect(sent.single.method, 'POST');
      expect(sent.single.url.path, '/api/me/bookings/5/cancel');
      expect(cancelled.status, BookingStatus.cancelled);
    });
  });
}
