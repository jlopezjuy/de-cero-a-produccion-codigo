import '../../domain/models/catalog.dart';
import '../../utils/result.dart';
import '../services/api_client.dart';

abstract class CatalogRepository {
  Future<Result<Catalog>> catalog();

  /// Free starts, as UTC instants, of [professionalId] doing [serviceId] on the company calendar [day].
  Future<Result<List<DateTime>>> freeSlots({required int serviceId, required int professionalId, required DateTime day});
}

class CatalogRepositoryRemote implements CatalogRepository {
  CatalogRepositoryRemote(this._api);

  final ApiClient _api;

  @override
  Future<Result<Catalog>> catalog() async {
    try {
      return Result.ok(Catalog.fromJson(await _api.get('/api/me/catalog') as Map<String, dynamic>));
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<Result<List<DateTime>>> freeSlots({required int serviceId, required int professionalId, required DateTime day}) async {
    try {
      final date = '${day.year.toString().padLeft(4, '0')}-${day.month.toString().padLeft(2, '0')}-${day.day.toString().padLeft(2, '0')}';
      final body = await _api.get('/api/me/availability', query: {'serviceId': '$serviceId', 'professionalId': '$professionalId', 'date': date});
      return Result.ok([for (final s in body as List) DateTime.parse(s as String).toUtc()]);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }
}
