import 'dart:convert';

import 'package:agendasaas_mobile/data/services/api_client.dart';
import 'package:agendasaas_mobile/data/services/token_store.dart';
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

  http.Response json(Object body, [int status = 200]) => http.Response(jsonEncode(body), status, headers: {'content-type': 'application/json'});

  Future<ApiException> failureOf(Future<Object?> call) async {
    try {
      await call;
    } on ApiException catch (e) {
      return e;
    }
    fail('expected an ApiException');
  }

  setUp(() => tokens = InMemoryTokenStore());

  test('sends the stored token as a bearer header', () async {
    await tokens.save('abc');
    final api = clientAnswering((_) => json([]));

    await api.get('/api/me/bookings');

    expect(sent.single.headers['Authorization'], 'Bearer abc');
    expect(sent.single.url.toString(), 'http://api.test/api/me/bookings');
  });

  test('sends no Authorization header when there is no token', () async {
    final api = clientAnswering((_) => json({}));

    await api.get('/api/public/companies/x');

    expect(sent.single.headers.containsKey('Authorization'), isFalse);
  });

  test('sends a JSON body with its content type', () async {
    final api = clientAnswering((_) => json({}, 201));

    await api.post('/api/me/bookings', {'serviceId': 1});

    expect(sent.single.headers['Content-Type'], startsWith('application/json'));
    expect(jsonDecode(sent.single.body), {'serviceId': 1});
  });

  test('an empty successful body is null', () async {
    final api = clientAnswering((_) => http.Response('', 201));

    expect(await api.post('/api/public/companies/x/signup', {}), isNull);
  });

  test('401 clears the stored token and says unauthorized', () async {
    await tokens.save('abc');
    final api = clientAnswering((_) => json({'message': 'error.http.401'}, 401));

    final failure = await failureOf(api.get('/api/me/bookings'));

    expect(failure.kind, ApiErrorKind.unauthorized);
    expect(await tokens.read(), isNull);
  });

  test('409 is a conflict, 404 is not found, 400 is rejected, 500 is a server error', () async {
    expect((await failureOf(clientAnswering((_) => json({}, 409)).get('/x'))).kind, ApiErrorKind.conflict);
    expect((await failureOf(clientAnswering((_) => json({}, 404)).get('/x'))).kind, ApiErrorKind.notFound);
    expect((await failureOf(clientAnswering((_) => json({}, 400)).get('/x'))).kind, ApiErrorKind.rejected);
    expect((await failureOf(clientAnswering((_) => json({}, 500)).get('/x'))).kind, ApiErrorKind.server);
  });

  test('the taken login and e-mail codes of the API have their own kind', () async {
    final login = await failureOf(clientAnswering((_) => json({'message': 'error.userexists'}, 400)).post('/x', {}));
    final email = await failureOf(clientAnswering((_) => json({'message': 'error.emailexists'}, 400)).post('/x', {}));

    expect(login.kind, ApiErrorKind.loginTaken);
    expect(email.kind, ApiErrorKind.emailTaken);
  });

  test('a network failure is unreachable', () async {
    final api = ApiClient(
      baseUrl: Uri.parse('http://api.test'),
      tokens: tokens,
      httpClient: MockClient((_) async => throw http.ClientException('down')),
    );

    expect((await failureOf(api.get('/x'))).kind, ApiErrorKind.unreachable);
  });
}
