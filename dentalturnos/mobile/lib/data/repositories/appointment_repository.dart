import '../../domain/models/appointment.dart';
import '../../domain/models/catalog.dart';
import '../../utils/result.dart';
import '../services/api_client.dart';

/// Single source of truth for the patient's appointments.
abstract class AppointmentRepository {
  Future<Result<List<Appointment>>> getMyAppointments();
  Future<Result<Appointment>> book({required int dentistId, required FreeSlot slot, String? reason});
  Future<Result<void>> cancel(int appointmentId, {String? reason});
}

class AppointmentRepositoryRemote implements AppointmentRepository {
  AppointmentRepositoryRemote(this._api);

  final ApiClient _api;

  @override
  Future<Result<List<Appointment>>> getMyAppointments() async {
    try {
      final body = await _api.get('/api/me/appointments', query: {'size': '100', 'sort': 'startAt,desc'});
      return Result.ok([for (final json in body as List) _appointment(json as Map<String, dynamic>)]);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<Result<Appointment>> book({required int dentistId, required FreeSlot slot, String? reason}) async {
    try {
      final body = await _api.post('/api/me/appointments', {
        'dentistId': dentistId,
        'officeId': slot.officeId,
        'startAt': slot.startAt.toUtc().toIso8601String(),
        'endAt': slot.endAt.toUtc().toIso8601String(),
        if (reason != null && reason.trim().isNotEmpty) 'reason': reason.trim(),
      });
      return Result.ok(_appointment(body as Map<String, dynamic>));
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<Result<void>> cancel(int appointmentId, {String? reason}) async {
    try {
      await _api.post('/api/me/appointments/$appointmentId/cancel', {
        if (reason != null && reason.trim().isNotEmpty) 'reason': reason.trim(),
      });
      return const Result.ok(null);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  Appointment _appointment(Map<String, dynamic> json) {
    final dentist = json['dentist'] as Map<String, dynamic>;
    final specialties = (dentist['specialtieses'] as List?) ?? const [];
    return Appointment(
      id: json['id'] as int,
      dentistName: '${dentist['firstName']} ${dentist['lastName']}',
      specialty: specialties.isEmpty ? '' : (specialties.first as Map)['name'] as String,
      office: (json['office'] as Map)['name'] as String,
      startAt: DateTime.parse(json['startAt'] as String),
      endAt: DateTime.parse(json['endAt'] as String),
      status: AppointmentStatus.fromApi(json['status'] as String),
      reason: json['reason'] as String?,
    );
  }
}
