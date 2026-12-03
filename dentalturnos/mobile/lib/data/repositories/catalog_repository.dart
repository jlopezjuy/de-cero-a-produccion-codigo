import '../../domain/models/catalog.dart';
import '../../utils/clinic_time.dart';
import '../../utils/result.dart';
import '../services/api_client.dart';

/// What a patient can choose from when booking.
abstract class CatalogRepository {
  Future<Result<List<Specialty>>> specialties();
  Future<Result<List<Dentist>>> dentists(int specialtyId);

  /// [day] is a calendar day at the clinic (only year, month and day are read).
  Future<Result<List<FreeSlot>>> freeSlots(int dentistId, DateTime day);
}

class CatalogRepositoryRemote implements CatalogRepository {
  CatalogRepositoryRemote(this._api);

  final ApiClient _api;

  @override
  Future<Result<List<Specialty>>> specialties() => _list('/api/me/specialties', null, (j) => Specialty(id: j['id'] as int, name: j['name'] as String));

  @override
  Future<Result<List<Dentist>>> dentists(int specialtyId) => _list(
        '/api/me/dentists',
        {'specialtyId': '$specialtyId'},
        (j) => Dentist(id: j['id'] as int, firstName: j['firstName'] as String, lastName: j['lastName'] as String),
      );

  @override
  Future<Result<List<FreeSlot>>> freeSlots(int dentistId, DateTime day) => _list(
        '/api/me/dentists/$dentistId/free-slots',
        {'date': clinicDateParam(day)},
        (j) => FreeSlot(
          startAt: DateTime.parse(j['startAt'] as String),
          endAt: DateTime.parse(j['endAt'] as String),
          officeId: j['officeId'] as int,
          officeName: j['officeName'] as String,
        ),
      );

  Future<Result<List<T>>> _list<T>(String path, Map<String, String>? query, T Function(Map<String, dynamic>) parse) async {
    try {
      final body = await _api.get(path, query: query);
      return Result.ok([for (final json in body as List) parse(json as Map<String, dynamic>)]);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }
}
