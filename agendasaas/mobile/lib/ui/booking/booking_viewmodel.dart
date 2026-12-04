import 'package:flutter/foundation.dart';

import '../../data/repositories/booking_repository.dart';
import '../../data/repositories/catalog_repository.dart';
import '../../data/services/api_client.dart';
import '../../domain/models/booking.dart';
import '../../domain/models/catalog.dart';
import '../../utils/command.dart';
import '../../utils/company_clock.dart';
import '../../utils/result.dart';

enum BookingStep { service, professional, day, time, confirm }

/// How many days ahead a customer can look. The API has no limit; this keeps the day list short.
const bookingHorizonDays = 14;

/// The booking wizard: service -> professional -> day -> time -> confirm. Each choice clears the ones after it,
/// so [step] is always derived from what is selected and "back" is just "forget the last choice".
class BookingViewModel extends ChangeNotifier {
  BookingViewModel({required this._catalog, required this._bookings, required this._clock, this._onSessionExpired}) {
    loadCatalog = Command0(_loadCatalog);
    loadSlots = Command0(_loadSlots);
    confirm = Command0(_confirm);
  }

  final CatalogRepository _catalog;
  final BookingRepository _bookings;
  final DateTime Function() _clock;
  final VoidCallback? _onSessionExpired;

  late final Command0<void> loadCatalog;
  late final Command0<void> loadSlots;
  late final Command0<Booking> confirm;

  Catalog? catalog;
  ServiceItem? service;
  Professional? professional;
  DateTime? day;
  DateTime? slot;
  Booking? booked;
  List<DateTime> slots = const [];

  /// True when the last confirmation lost the race for the slot: the screen says so above the new list of times.
  bool slotTaken = false;

  CompanyClock? get companyClock => catalog == null ? null : CompanyClock(catalog!.company.timezone);

  /// The next [bookingHorizonDays] calendar days at the company, starting today.
  List<DateTime> get days => companyClock?.nextDays(_clock(), bookingHorizonDays) ?? const [];

  BookingStep get step {
    if (service == null) return BookingStep.service;
    if (professional == null) return BookingStep.professional;
    if (day == null) return BookingStep.day;
    if (slot == null) return BookingStep.time;
    return BookingStep.confirm;
  }

  void chooseService(ServiceItem chosen) {
    service = chosen;
    professional = null;
    _forgetFromDay();
    notifyListeners();
  }

  void chooseProfessional(Professional chosen) {
    professional = chosen;
    _forgetFromDay();
    notifyListeners();
  }

  Future<void> chooseDay(DateTime chosen) {
    day = chosen;
    slot = null;
    slots = const [];
    slotTaken = false;
    notifyListeners();
    return loadSlots.execute();
  }

  void chooseSlot(DateTime chosen) {
    slot = chosen;
    notifyListeners();
  }

  /// Forgets the last choice. False when there is nothing to forget: the screen should leave.
  bool back() {
    if (slot != null) {
      slot = null;
    } else if (day != null) {
      day = null;
      slots = const [];
      slotTaken = false;
    } else if (professional != null) {
      professional = null;
    } else if (service != null) {
      service = null;
    } else {
      return false;
    }
    notifyListeners();
    return true;
  }

  void _forgetFromDay() {
    day = null;
    slot = null;
    slots = const [];
    slotTaken = false;
  }

  Future<Result<void>> _loadCatalog() async {
    final result = await _catalog.catalog();
    switch (result) {
      case Ok(:final value):
        catalog = value;
        notifyListeners();
        return const Result.ok(null);
      case Error(:final error):
        _expireIfUnauthorized(error);
        return Result.error(error);
    }
  }

  Future<Result<void>> _loadSlots() async {
    final result = await _catalog.freeSlots(serviceId: service!.id, professionalId: professional!.id, day: day!);
    switch (result) {
      case Ok(:final value):
        slots = value;
        notifyListeners();
        return const Result.ok(null);
      case Error(:final error):
        _expireIfUnauthorized(error);
        return Result.error(error);
    }
  }

  Future<Result<Booking>> _confirm() async {
    final result = await _bookings.book(professionalId: professional!.id, serviceId: service!.id, startAt: slot!);
    switch (result) {
      case Ok(:final value):
        booked = value;
        notifyListeners();
      case Error(:final error):
        _expireIfUnauthorized(error);
        if (error is ApiException && error.kind == ApiErrorKind.conflict) {
          slot = null;
          slotTaken = true;
          await loadSlots.execute();
        }
    }
    return result;
  }

  void _expireIfUnauthorized(Exception error) {
    if (error is ApiException && error.kind == ApiErrorKind.unauthorized) _onSessionExpired?.call();
  }
}
