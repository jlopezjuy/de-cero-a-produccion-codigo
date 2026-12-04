import '../../domain/models/company.dart';
import '../../utils/result.dart';
import '../services/api_client.dart';
import '../services/token_store.dart';

abstract class CompanyRepository {
  Future<Result<Company>> bySlug(String slug);
  Future<String?> savedSlug();
  Future<void> remember(String slug);
  Future<void> forget();
}

class CompanyRepositoryRemote implements CompanyRepository {
  CompanyRepositoryRemote({required this._api, required this._store});

  final ApiClient _api;
  final CompanyStore _store;

  @override
  Future<Result<Company>> bySlug(String slug) async {
    try {
      final body = await _api.get('/api/public/companies/${Uri.encodeComponent(slug)}');
      return Result.ok(Company.fromJson(body as Map<String, dynamic>));
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<String?> savedSlug() => _store.read();

  @override
  Future<void> remember(String slug) => _store.save(slug);

  @override
  Future<void> forget() => _store.clear();
}
