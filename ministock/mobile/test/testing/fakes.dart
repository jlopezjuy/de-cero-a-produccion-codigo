import 'dart:async';

import 'package:ministock_mobile/data/repositories/auth_repository.dart';
import 'package:ministock_mobile/data/repositories/product_repository.dart';
import 'package:ministock_mobile/data/services/api_client.dart';
import 'package:ministock_mobile/domain/models/product.dart';
import 'package:ministock_mobile/utils/result.dart';

/// Test double: returns what it was given and records what it was asked.
class FakeProductRepository implements ProductRepository {
  FakeProductRepository([this.items = const []]);

  List<Product> items;
  Exception? failure;
  Completer<void>? gate;
  final List<String> searches = [];

  @override
  Future<Result<List<Product>>> search(String term) async {
    searches.add(term);
    await gate?.future;
    final f = failure;
    return f != null ? Result.error(f) : Result.ok(items);
  }
}

class FakeAuthRepository implements AuthRepository {
  FakeAuthRepository({this.session = false});

  bool session;
  Exception? loginFailure;
  final List<({String username, String password})> attempts = [];

  @override
  Future<bool> hasSession() async => session;

  @override
  Future<Result<void>> login(String username, String password) async {
    attempts.add((username: username, password: password));
    final failure = loginFailure;
    if (failure != null) return Result.error(failure);
    session = true;
    return const Result.ok(null);
  }

  @override
  Future<void> logout() async => session = false;
}

Product product({int id = 1, String sku = 'LAP-1', String? barcode = '7791234567890', String name = 'Lápiz negro', double price = 2.5, int stock = 20, int minStock = 5}) =>
    Product(id: id, sku: sku, barcode: barcode, name: name, salePrice: price, stock: stock, minStock: minStock);

const apiExpired = ApiException(ApiErrorKind.unauthorized, status: 401);
