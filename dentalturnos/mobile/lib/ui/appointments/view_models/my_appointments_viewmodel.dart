import 'package:flutter/foundation.dart';

import '../../../data/repositories/appointment_repository.dart';
import '../../../data/services/api_client.dart';
import '../../../domain/models/appointment.dart';
import '../../../utils/command.dart';
import '../../../utils/result.dart';

/// Patients may cancel online up to 24 h before the appointment (DentalTurnos RF5). The API enforces it too;
/// this copy only hides a button that would be refused.
const cancellationNotice = Duration(hours: 24);

class MyAppointmentsViewModel extends ChangeNotifier {
  MyAppointmentsViewModel({required this._repository, required this._clock, this._onSessionExpired}) {
    load = Command0(_load)..execute();
    cancel = Command1(_cancel);
  }

  final AppointmentRepository _repository;
  final DateTime Function() _clock;
  final VoidCallback? _onSessionExpired;

  late final Command0<void> load;
  late final Command1<void, int> cancel;

  List<Appointment> _appointments = const [];

  DateTime get now => _clock();

  /// Active appointments that have not ended yet, soonest first.
  List<Appointment> get upcoming =>
      _appointments.where((a) => a.isActive && a.endAt.isAfter(now)).toList()..sort((x, y) => x.startAt.compareTo(y.startAt));

  /// Everything else, most recent first.
  List<Appointment> get history =>
      _appointments.where((a) => !a.isActive || !a.endAt.isAfter(now)).toList()..sort((x, y) => y.startAt.compareTo(x.startAt));

  bool canCancel(Appointment a) => a.isActive && a.startAt.difference(now) >= cancellationNotice;

  /// Used after a booking made elsewhere in the app.
  Future<void> refresh() => load.execute();

  Future<Result<void>> _load() async {
    final result = await _repository.getMyAppointments();
    switch (result) {
      case Ok(:final value):
        _appointments = value;
        notifyListeners();
        return const Result.ok(null);
      case Error(:final error):
        _checkSession(error);
        return Result.error(error);
    }
  }

  Future<Result<void>> _cancel(int id) async {
    final appointment = _appointments.firstWhere((a) => a.id == id);
    if (!canCancel(appointment)) {
      return const Result.error(ApiException(ApiErrorKind.cancellationTooLate));
    }
    final result = await _repository.cancel(id);
    switch (result) {
      case Ok():
        await _load();
      case Error(:final error):
        _checkSession(error);
        // The server's clock disagreed with ours: show what it knows.
        if (error is ApiException && error.kind == ApiErrorKind.cancellationTooLate) await _load();
    }
    return result;
  }

  void _checkSession(Exception error) {
    if (error is ApiException && error.kind == ApiErrorKind.unauthorized) _onSessionExpired?.call();
  }
}
