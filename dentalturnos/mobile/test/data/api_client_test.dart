import 'dart:async';
import 'dart:convert';

import 'package:dentalturnos_mobile/data/services/api_client.dart';
import 'package:dentalturnos_mobile/data/services/token_store.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  late InMemoryTokenStore tokens;
  late List<http.Request> sent;

  ApiClient clientAnswering(http.Response Function(http.Request) answer) {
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

  http.Response json(Object body, [int status = 200]) =>
      http.Response(jsonEncode(body), status, headers: {'content-type': 'application/json'});

  setUp(() => tokens = InMemoryTokenStore());

  test('sends the stored token as a bearer header', () async {
    await tokens.save('abc');
    final api = clientAnswering((_) => json([]));

    await api.get('/api/me/appointments');

    expect(sent.single.headers['Authorization'], 'Bearer abc');
    expect(sent.single.url.toString(), 'http://api.test/api/me/appointments');
  });

  test('sends no Authorization header when there is no token', () async {
    final api = clientAnswering((_) => json({'id_token': 'x'}));

    await api.post('/api/authenticate', {'username': 'u', 'password': 'p'});

    expect(sent.single.headers.containsKey('Authorization'), isFalse);
    expect(sent.single.headers['Content-Type'], startsWith('application/json'));
    expect(jsonDecode(sent.single.body), {'username': 'u', 'password': 'p'});
  });

  test('passes query parameters', () async {
    final api = clientAnswering((_) => json([]));

    await api.get('/api/me/dentists', query: {'specialtyId': '3'});

    expect(sent.single.url.query, 'specialtyId=3');
  });

  test('decodes UTF-8 bodies correctly', () async {
    final api = clientAnswering((_) => http.Response.bytes(utf8.encode('[{"name":"Ortodoncia niños"}]'), 200));

    final body = await api.get('/api/me/specialties');

    expect((body as List).single['name'], 'Ortodoncia niños');
  });

  test('a 401 is reported as unauthorized and drops the stored token', () async {
    await tokens.save('expired');
    final api = clientAnswering((_) => http.Response('', 401));

    await expectLater(api.get('/api/me/appointments'), throwsA(isA<ApiException>().having((e) => e.kind, 'kind', ApiErrorKind.unauthorized)));

    expect(await tokens.read(), isNull);
  });

  test('a 409 is reported as slotTaken', () async {
    final api = clientAnswering((_) => json({'message': 'error.appointmentoverlap', 'status': 409}, 409));

    await expectLater(api.post('/api/me/appointments', {}), throwsA(isA<ApiException>().having((e) => e.kind, 'kind', ApiErrorKind.slotTaken)));
  });

  test('maps the business error codes of the API', () async {
    final cases = {
      'error.cancellationtoolate': ApiErrorKind.cancellationTooLate,
      'error.slotnotavailable': ApiErrorKind.slotNotAvailable,
      'error.somethingelse': ApiErrorKind.rejected,
    };
    for (final entry in cases.entries) {
      final api = clientAnswering((_) => json({'message': entry.key, 'status': 400}, 400));
      await expectLater(
        api.post('/x', {}),
        throwsA(isA<ApiException>().having((e) => e.kind, entry.key, entry.value)),
      );
    }
  });

  test('a 5xx is a server error, even without a body', () async {
    final api = clientAnswering((_) => http.Response('', 503));

    await expectLater(api.get('/x'), throwsA(isA<ApiException>().having((e) => e.kind, 'kind', ApiErrorKind.server)));
  });

  test('a network failure is reported as unreachable', () async {
    final api = ApiClient(
      baseUrl: Uri.parse('http://api.test'),
      tokens: tokens,
      httpClient: MockClient((_) async => throw http.ClientException('no route')),
    );

    await expectLater(api.get('/x'), throwsA(isA<ApiException>().having((e) => e.kind, 'kind', ApiErrorKind.unreachable)));
  });

  test('a server that never answers is reported as unreachable', () async {
    final api = ApiClient(
      baseUrl: Uri.parse('http://api.test'),
      tokens: tokens,
      httpClient: MockClient((_) => Completer<http.Response>().future),
      timeout: const Duration(milliseconds: 10),
    );

    await expectLater(api.get('/x'), throwsA(isA<ApiException>().having((e) => e.kind, 'kind', ApiErrorKind.unreachable)));
  });

  test('an empty successful body decodes to null', () async {
    final api = clientAnswering((_) => http.Response('', 200));

    expect(await api.get('/x'), isNull);
  });
}
