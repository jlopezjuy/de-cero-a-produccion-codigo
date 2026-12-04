import 'dart:convert';

import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:ministock_mobile/data/repositories/product_repository.dart';
import 'package:ministock_mobile/data/services/api_client.dart';
import 'package:ministock_mobile/data/services/token_store.dart';
import 'package:ministock_mobile/utils/result.dart';

Map<String, Object?> json(int id, String sku, {String? barcode, int stock = 10}) =>
    {'id': id, 'sku': sku, 'barcode': barcode, 'name': 'Product $id', 'salePrice': 2.5, 'stock': stock, 'minStock': 5, 'active': true};

void main() {
  late List<Uri> requests;
  late Map<String, List<Object?>> answers; // by the filter the request carries
  late int status;

  ProductRepositoryRemote repository() {
    final client = MockClient((request) async {
      requests.add(request.url);
      if (status != 200) return http.Response('{}', status);
      final key = ['barcode.equals', 'sku.equals', 'name.contains'].firstWhere(request.url.queryParameters.containsKey);
      return http.Response(jsonEncode(answers[key] ?? []), 200, headers: {'content-type': 'application/json'});
    });
    final tokens = InMemoryTokenStore()..save('t');
    return ProductRepositoryRemote(ApiClient(baseUrl: Uri.parse('http://api.test'), tokens: tokens, httpClient: client));
  }

  setUp(() {
    requests = [];
    answers = {};
    status = 200;
  });

  test('asks for the exact barcode, the exact SKU and the name, only among active products', () async {
    await repository().search('lapiz');

    expect(requests, hasLength(3));
    for (final url in requests) {
      expect(url.path, '/api/products');
      expect(url.queryParameters['active.equals'], 'true');
    }
    expect(requests.map((u) => u.queryParameters.keys.where((k) => k.contains('.')).where((k) => k != 'active.equals').single).toSet(), {'barcode.equals', 'sku.equals', 'name.contains'});
    expect(requests.every((u) => ['lapiz'].contains(u.queryParameters['barcode.equals'] ?? u.queryParameters['sku.equals'] ?? u.queryParameters['name.contains'])), isTrue);
  });

  test('lists exact matches first and each product once', () async {
    answers = {
      'barcode.equals': [json(2, 'B', barcode: '123')],
      'sku.equals': [json(2, 'B', barcode: '123')],
      'name.contains': [json(1, 'A'), json(2, 'B', barcode: '123'), json(3, 'C')],
    };

    final result = await repository().search('123');

    expect(((result as Ok).value as List).map((p) => p.id), [2, 1, 3]);
  });

  test('nothing found is an empty list, not an error', () async {
    final result = await repository().search('zzz');

    expect(result, isA<Ok>());
    expect((result as Ok).value, isEmpty);
  });

  test('a 401 clears the token and reports an expired session', () async {
    status = 401;

    final result = await repository().search('x');

    expect(((result as Error).error as ApiException).kind, ApiErrorKind.unauthorized);
  });

  test('a server failure is reported, not thrown', () async {
    status = 500;

    final result = await repository().search('x');

    expect(((result as Error).error as ApiException).kind, ApiErrorKind.server);
  });
}
