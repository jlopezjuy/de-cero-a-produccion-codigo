import 'package:flutter/foundation.dart';

import '../../data/repositories/booking_repository.dart';
import '../../data/services/api_client.dart';
import '../../domain/models/booking.dart';
import '../../utils/command.dart';
import '../../utils/result.dart';

/// My bookings, split into what is still to come and what is not. Call `load.execute()` to start.
class BookingsViewModel extends ChangeNotifier {
  BookingsViewModel({required this._repository, required this._clock, this._onSessionExpired}) {
    load = Command0(_load);
    cancel = Command1(_cancel);
  }

  final BookingRepository _repository;
  final DateTime Function() _clock;
  final VoidCallback? _onSessionExpired;

  late final Command0<void> load;
  late final Command1<void, Booking> cancel;

  List<Booking> _all = const [];

  /// Open bookings that have not started, the soonest first.
  List<Booking> get upcoming => _all.where((b) => b.isUpcoming(_clock())).toList()..sort((a, b) => a.startAt.compareTo(b.startAt));

  /// Everything else, the most recent first.
  List<Booking> get past => _all.where((b) => !b.isUpcoming(_clock())).toList()..sort((a, b) => b.startAt.compareTo(a.startAt));

  Future<Result<void>> _load() async {
    final result = await _repository.mine();
    switch (result) {
      case Ok(:final value):
        _all = value;
        notifyListeners();
        return const Result.ok(null);
      case Error(:final error):
        _expireIfUnauthorized(error);
        return Result.error(error);
    }
  }

  Future<Result<void>> _cancel(Booking booking) async {
    final result = await _repository.cancel(booking.id);
    switch (result) {
      case Ok():
        final reloaded = await _repository.mine();
        if (reloaded is Ok<List<Booking>>) {
          _all = reloaded.value;
          notifyListeners();
        }
        return const Result.ok(null);
      case Error(:final error):
        _expireIfUnauthorized(error);
        return Result.error(error);
    }
  }

  void _expireIfUnauthorized(Exception error) {
    if (error is ApiException && error.kind == ApiErrorKind.unauthorized) _onSessionExpired?.call();
  }
}
