import 'package:flutter/foundation.dart';

import '../../data/repositories/appointment_repository.dart';
import '../../data/repositories/catalog_repository.dart';
import '../../data/services/api_client.dart';
import '../../domain/models/appointment.dart';
import '../../domain/models/catalog.dart';
import '../../utils/clinic_time.dart';
import '../../utils/command.dart';
import '../../utils/result.dart';

enum BookingStep { specialty, dentist, day, time, confirm }

/// How many days ahead a patient can look. The API has no limit; this keeps the day picker short.
const bookingHorizonDays = 14;

/// The booking wizard: specialty -> dentist -> day -> time -> confirm. Each choice clears the ones after it,
/// so [step] is always derived from what is selected and "back" is just "forget the last choice".
class BookingViewModel extends ChangeNotifier {
  BookingViewModel({
    required this._catalog,
    required this._appointments,
    required this._clock,
    this._onSessionExpired,
  }) {
    loadSpecialties = Command0(_loadSpecialties)..execute();
    loadDentists = Command0(_loadDentists);
    loadSlots = Command0(_loadSlots);
    confirm = Command0(_confirm);
  }

  final CatalogRepository _catalog;
  final AppointmentRepository _appointments;
  final DateTime Function() _clock;
  final VoidCallback? _onSessionExpired;

  late final Command0<void> loadSpecialties;
  late final Command0<void> loadDentists;
  late final Command0<void> loadSlots;
  late final Command0<Appointment> confirm;

  List<Specialty> specialties = const [];
  List<Dentist> dentists = const [];
  List<FreeSlot> slots = const [];

  Specialty? specialty;
  Dentist? dentist;
  DateTime? day;
  FreeSlot? slot;
  Appointment? booked;

  /// The next [bookingHorizonDays] calendar days at the clinic, starting today.
  List<DateTime> get days {
    final today = clinicDay(_clock());
    return [for (var i = 0; i < bookingHorizonDays; i++) today.add(Duration(days: i))];
  }

  BookingStep get step {
    if (specialty == null) return BookingStep.specialty;
    if (dentist == null) return BookingStep.dentist;
    if (day == null) return BookingStep.day;
    if (slot == null) return BookingStep.time;
    return BookingStep.confirm;
  }

  bool get canGoBack => booked == null && step != BookingStep.specialty;

  void chooseSpecialty(Specialty value) {
    specialty = value;
    dentist = day = slot = null;
    dentists = const [];
    slots = const [];
    notifyListeners();
    loadDentists.execute();
  }

  void chooseDentist(Dentist value) {
    dentist = value;
    day = slot = null;
    slots = const [];
    notifyListeners();
  }

  void chooseDay(DateTime value) {
    day = value;
    slot = null;
    slots = const [];
    notifyListeners();
    loadSlots.execute();
  }

  void chooseSlot(FreeSlot value) {
    slot = value;
    confirm.clearResult();
    notifyListeners();
  }

  void back() {
    switch (step) {
      case BookingStep.specialty:
        return;
      case BookingStep.dentist:
        specialty = null;
        dentists = const [];
      case BookingStep.day:
        dentist = null;
      case BookingStep.time:
        day = null;
        slots = const [];
      case BookingStep.confirm:
        slot = null;
        confirm.clearResult();
    }
    notifyListeners();
  }

  Future<Result<void>> _loadSpecialties() async => _take(await _catalog.specialties(), (v) => specialties = v);

  Future<Result<void>> _loadDentists() async {
    final chosen = specialty;
    if (chosen == null) return const Result.ok(null);
    return _take(await _catalog.dentists(chosen.id), (v) => dentists = v);
  }

  Future<Result<void>> _loadSlots() async {
    final chosenDentist = dentist;
    final chosenDay = day;
    if (chosenDentist == null || chosenDay == null) return const Result.ok(null);
    final result = await _catalog.freeSlots(chosenDentist.id, chosenDay);
    // The patient may have moved on while the request was in flight.
    if (day != chosenDay || dentist != chosenDentist) return const Result.ok(null);
    return _take(result, (v) => slots = v);
  }

  Future<Result<Appointment>> _confirm() async {
    final chosenDentist = dentist;
    final chosenSlot = slot;
    if (chosenDentist == null || chosenSlot == null) {
      return const Result.error(ApiException(ApiErrorKind.rejected));
    }
    final result = await _appointments.book(dentistId: chosenDentist.id, slot: chosenSlot);
    switch (result) {
      case Ok(:final value):
        booked = value;
        notifyListeners();
      case Error(:final error):
        _checkSession(error);
        if (error is ApiException && (error.kind == ApiErrorKind.slotTaken || error.kind == ApiErrorKind.slotNotAvailable)) {
          // Somebody was faster: go back to the times and show what is still free.
          slot = null;
          notifyListeners();
          await loadSlots.execute();
        }
    }
    return result;
  }

  Result<void> _take<T>(Result<T> result, void Function(T) assign) {
    switch (result) {
      case Ok(:final value):
        assign(value);
        notifyListeners();
        return const Result.ok(null);
      case Error(:final error):
        _checkSession(error);
        return Result.error(error);
    }
  }

  void _checkSession(Exception error) {
    if (error is ApiException && error.kind == ApiErrorKind.unauthorized) _onSessionExpired?.call();
  }
}
