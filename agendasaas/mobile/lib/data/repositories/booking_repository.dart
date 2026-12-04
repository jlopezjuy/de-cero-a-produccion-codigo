import '../../domain/models/booking.dart';
import '../../utils/result.dart';
import '../services/api_client.dart';

abstract class BookingRepository {
  Future<Result<List<Booking>>> mine();
  Future<Result<Booking>> book({required int professionalId, required int serviceId, required DateTime startAt});
  Future<Result<Booking>> cancel(int id);
}

class BookingRepositoryRemote implements BookingRepository {
  BookingRepositoryRemote(this._api);

  final ApiClient _api;

  @override
  Future<Result<List<Booking>>> mine() async {
    try {
      final body = await _api.get('/api/me/bookings');
      return Result.ok([for (final b in body as List) Booking.fromJson(b as Map<String, dynamic>)]);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<Result<Booking>> book({required int professionalId, required int serviceId, required DateTime startAt}) async {
    try {
      final body = await _api.post('/api/me/bookings', {'professionalId': professionalId, 'serviceId': serviceId, 'startAt': startAt.toUtc().toIso8601String()});
      return Result.ok(Booking.fromJson(body as Map<String, dynamic>));
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<Result<Booking>> cancel(int id) async {
    try {
      return Result.ok(Booking.fromJson(await _api.post('/api/me/bookings/$id/cancel', null) as Map<String, dynamic>));
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }
}
