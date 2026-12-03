import 'dart:convert';

import 'package:dentalturnos_mobile/data/repositories/appointment_repository.dart';
import 'package:dentalturnos_mobile/data/repositories/auth_repository.dart';
import 'package:dentalturnos_mobile/data/repositories/catalog_repository.dart';
import 'package:dentalturnos_mobile/data/services/api_client.dart';
import 'package:dentalturnos_mobile/data/services/token_store.dart';
import 'package:dentalturnos_mobile/domain/models/appointment.dart';
import 'package:dentalturnos_mobile/domain/models/catalog.dart';
import 'package:dentalturnos_mobile/utils/result.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  late InMemoryTokenStore tokens;
  late List<http.Request> sent;
  late ApiClient api;

  void answerWith(Object? body, [int status = 200]) {
    sent = [];
    api = ApiClient(
      baseUrl: Uri.parse('http://api.test'),
      tokens: tokens,
      httpClient: MockClient((request) async {
        sent.add(request);
        return http.Response.bytes(utf8.encode(jsonEncode(body)), status, headers: {'content-type': 'application/json'});
      }),
    );
  }

  setUp(() => tokens = InMemoryTokenStore());

  group('AuthRepository', () {
    test('login stores the token the API returns', () async {
      answerWith({'id_token': 'jwt-1'});

      final result = await AuthRepositoryRemote(api: api, tokens: tokens).login('ana', 'secret');

      expect(result, isA<Ok<void>>());
      expect(await tokens.read(), 'jwt-1');
      expect(jsonDecode(sent.single.body), containsPair('username', 'ana'));
      expect(sent.single.url.path, '/api/authenticate');
    });

    test('wrong credentials leave no token and report unauthorized', () async {
      answerWith({'message': 'error.http.401'}, 401);

      final result = await AuthRepositoryRemote(api: api, tokens: tokens).login('ana', 'bad');

      expect(((result as Error).error as ApiException).kind, ApiErrorKind.unauthorized);
      expect(await tokens.read(), isNull);
    });

    test('hasSession follows the stored token and logout clears it', () async {
      answerWith(null);
      final auth = AuthRepositoryRemote(api: api, tokens: tokens);
      expect(await auth.hasSession(), isFalse);

      await tokens.save('t');
      expect(await auth.hasSession(), isTrue);

      await auth.logout();
      expect(await auth.hasSession(), isFalse);
    });
  });

  group('AppointmentRepository', () {
    Map<String, Object?> dto({int id = 7, String status = 'BOOKED'}) => {
          'id': id,
          'startAt': '2027-05-03T14:00:00Z',
          'endAt': '2027-05-03T14:30:00Z',
          'status': status,
          'reason': 'Limpieza',
          'dentist': {
            'id': 3,
            'firstName': 'Lucía',
            'lastName': 'Paz',
            'specialtieses': [
              {'id': 1, 'name': 'Odontología general'},
            ],
          },
          'office': {'id': 2, 'name': 'Consultorio 1'},
        };

    test('maps the API appointments to the domain model', () async {
      answerWith([dto(), dto(id: 8, status: 'NO_SHOW')]);

      final result = await AppointmentRepositoryRemote(api).getMyAppointments();

      final list = (result as Ok<List<Appointment>>).value;
      expect(list, hasLength(2));
      expect(list.first.id, 7);
      expect(list.first.dentistName, 'Lucía Paz');
      expect(list.first.specialty, 'Odontología general');
      expect(list.first.office, 'Consultorio 1');
      expect(list.first.startAt, DateTime.utc(2027, 5, 3, 14));
      expect(list.first.status, AppointmentStatus.booked);
      expect(list.first.reason, 'Limpieza');
      expect(list.last.status, AppointmentStatus.noShow);
      expect(sent.single.url.queryParameters, {'size': '100', 'sort': 'startAt,desc'});
    });

    test('an appointment whose dentist has no specialty still maps', () async {
      answerWith([
        dto()..['dentist'] = {'id': 3, 'firstName': 'A', 'lastName': 'B', 'specialtieses': <Object>[]},
      ]);

      final result = await AppointmentRepositoryRemote(api).getMyAppointments();

      expect((result as Ok<List<Appointment>>).value.single.specialty, '');
    });

    test('book sends exactly the offered slot, in UTC, and returns the created appointment', () async {
      answerWith(dto(id: 9), 201);
      final slot = FreeSlot(startAt: DateTime.utc(2027, 5, 3, 14), endAt: DateTime.utc(2027, 5, 3, 14, 30), officeId: 2, officeName: 'Consultorio 1');

      final result = await AppointmentRepositoryRemote(api).book(dentistId: 3, slot: slot, reason: '  Control  ');

      expect((result as Ok<Appointment>).value.id, 9);
      expect(sent.single.url.path, '/api/me/appointments');
      expect(jsonDecode(sent.single.body), {
        'dentistId': 3,
        'officeId': 2,
        'startAt': '2027-05-03T14:00:00.000Z',
        'endAt': '2027-05-03T14:30:00.000Z',
        'reason': 'Control',
      });
    });

    test('book omits a blank reason', () async {
      answerWith(dto(), 201);
      final slot = FreeSlot(startAt: DateTime.utc(2027, 5, 3, 14), endAt: DateTime.utc(2027, 5, 3, 14, 30), officeId: 2, officeName: 'x');

      await AppointmentRepositoryRemote(api).book(dentistId: 3, slot: slot, reason: '   ');

      expect(jsonDecode(sent.single.body), isNot(contains('reason')));
    });

    test('a slot somebody else took comes back as slotTaken', () async {
      answerWith({'message': 'error.appointmentoverlap'}, 409);
      final slot = FreeSlot(startAt: DateTime.utc(2027, 5, 3, 14), endAt: DateTime.utc(2027, 5, 3, 14, 30), officeId: 2, officeName: 'x');

      final result = await AppointmentRepositoryRemote(api).book(dentistId: 3, slot: slot);

      expect(((result as Error).error as ApiException).kind, ApiErrorKind.slotTaken);
    });

    test('cancel posts to the appointment and reports a too-late cancellation', () async {
      answerWith({'message': 'error.cancellationtoolate'}, 400);

      final result = await AppointmentRepositoryRemote(api).cancel(7, reason: 'No puedo ir');

      expect(sent.single.url.path, '/api/me/appointments/7/cancel');
      expect(jsonDecode(sent.single.body), {'reason': 'No puedo ir'});
      expect(((result as Error).error as ApiException).kind, ApiErrorKind.cancellationTooLate);
    });

    test('cancel without a reason sends an empty object', () async {
      answerWith(dto(status: 'CANCELLED'));

      final result = await AppointmentRepositoryRemote(api).cancel(7);

      expect(result, isA<Ok<void>>());
      expect(jsonDecode(sent.single.body), isEmpty);
    });
  });

  group('CatalogRepository', () {
    test('lists specialties', () async {
      answerWith([
        {'id': 1, 'name': 'Ortodoncia'},
      ]);

      final result = await CatalogRepositoryRemote(api).specialties();

      final value = (result as Ok<List<Specialty>>).value;
      expect(value.single.name, 'Ortodoncia');
      expect(sent.single.url.path, '/api/me/specialties');
    });

    test('lists the dentists of a specialty', () async {
      answerWith([
        {'id': 3, 'firstName': 'Lucía', 'lastName': 'Paz'},
      ]);

      final result = await CatalogRepositoryRemote(api).dentists(1);

      expect((result as Ok<List<Dentist>>).value.single.fullName, 'Lucía Paz');
      expect(sent.single.url.queryParameters, {'specialtyId': '1'});
    });

    test('asks for free slots by clinic date and parses them', () async {
      answerWith([
        {'startAt': '2027-05-03T12:00:00Z', 'endAt': '2027-05-03T12:30:00Z', 'officeId': 2, 'officeName': 'Consultorio 1'},
      ]);

      final result = await CatalogRepositoryRemote(api).freeSlots(3, DateTime.utc(2027, 5, 3));

      final slot = (result as Ok<List<FreeSlot>>).value.single;
      expect(slot.startAt, DateTime.utc(2027, 5, 3, 12));
      expect(slot.officeId, 2);
      expect(sent.single.url.path, '/api/me/dentists/3/free-slots');
      expect(sent.single.url.queryParameters, {'date': '2027-05-03'});
    });

    test('a failing call is returned as an error, not thrown', () async {
      answerWith({'message': 'x'}, 503);

      final result = await CatalogRepositoryRemote(api).specialties();

      expect(((result as Error).error as ApiException).kind, ApiErrorKind.server);
    });
  });
}
