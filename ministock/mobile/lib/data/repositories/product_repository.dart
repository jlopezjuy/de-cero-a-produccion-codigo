import '../../domain/models/product.dart';
import '../../utils/result.dart';
import '../services/api_client.dart';

abstract class ProductRepository {
  /// Products that match a barcode, a SKU or part of a name. Exact matches come first. No match is an empty list.
  Future<Result<List<Product>>> search(String term);
}

class ProductRepositoryRemote implements ProductRepository {
  ProductRepositoryRemote(this._api);

  final ApiClient _api;

  Future<List<Product>> _query(String filter, String term) async {
    final body = await _api.get('/api/products', query: {filter: term, 'active.equals': 'true', 'size': '20'});
    return [for (final json in body as List) Product.fromJson((json as Map).cast<String, Object?>())];
  }

  @override
  Future<Result<List<Product>>> search(String term) async {
    try {
      final found = await Future.wait([_query('barcode.equals', term), _query('sku.equals', term), _query('name.contains', term)]);
      final seen = <int>{};
      return Result.ok([for (final list in found) for (final p in list) if (seen.add(p.id)) p]);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }
}
