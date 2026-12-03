import 'package:dentalturnos_mobile/data/services/api_client.dart';
import 'package:dentalturnos_mobile/ui/booking/booking_viewmodel.dart';
import 'package:dentalturnos_mobile/utils/result.dart';
import 'package:flutter_test/flutter_test.dart';

import '../../testing/fakes.dart';

void main() {
  // 2026-12-03 10:00 at the clinic.
  final now = DateTime.utc(2026, 12, 3, 13);
  final tomorrow = DateTime.utc(2026, 12, 4);
  final nineAm = DateTime.utc(2026, 12, 4, 12);

  late FakeCatalogRepository catalog;
  late FakeAppointmentRepository appointments;
  late int expired;

  Future<BookingViewModel> start() async {
    final vm = BookingViewModel(catalog: catalog, appointments: appointments, clock: () => now, onSessionExpired: () => expired++);
    await pumpEventQueue();
    return vm;
  }

  Future<void> settle() => pumpEventQueue();

  setUp(() {
    catalog = FakeCatalogRepository()..slotList = [freeSlot(nineAm), freeSlot(nineAm.add(const Duration(minutes: 30)))];
    appointments = FakeAppointmentRepository([]);
    expired = 0;
  });

  test('starts at the specialty step with the specialties loaded', () async {
    final vm = await start();

    expect(vm.step, BookingStep.specialty);
    expect(vm.specialties.map((s) => s.name), ['Ortodoncia', 'Odontología general']);
    expect(vm.canGoBack, isFalse);
  });

  test('each choice moves to the next step and loads what that step needs', () async {
    final vm = await start();

    vm.chooseSpecialty(vm.specialties.first);
    await settle();
    expect(vm.step, BookingStep.dentist);
    expect(vm.dentists.single.fullName, 'Lucía Paz');

    vm.chooseDentist(vm.dentists.single);
    expect(vm.step, BookingStep.day);

    vm.chooseDay(tomorrow);
    await settle();
    expect(vm.step, BookingStep.time);
    expect(vm.slots, hasLength(2));
    expect(catalog.slotRequests.single, (dentistId: 10, day: tomorrow));

    vm.chooseSlot(vm.slots.first);
    expect(vm.step, BookingStep.confirm);
  });

  test('the day picker starts today at the clinic and spans two weeks', () async {
    final vm = await start();

    expect(vm.days.first, DateTime.utc(2026, 12, 3));
    expect(vm.days, hasLength(bookingHorizonDays));
    expect(vm.days.last, DateTime.utc(2026, 12, 16));
  });

  test('just after midnight UTC it is still yesterday at the clinic', () async {
    final vm = BookingViewModel(catalog: catalog, appointments: appointments, clock: () => DateTime.utc(2026, 12, 4, 1));

    expect(vm.days.first, DateTime.utc(2026, 12, 3));
  });

  test('back forgets the last choice only', () async {
    final vm = await start();
    vm.chooseSpecialty(vm.specialties.first);
    await settle();
    vm.chooseDentist(vm.dentists.single);
    vm.chooseDay(tomorrow);
    await settle();
    vm.chooseSlot(vm.slots.first);

    vm.back();
    expect(vm.step, BookingStep.time);
    expect(vm.day, tomorrow);

    vm.back();
    expect(vm.step, BookingStep.day);
    expect(vm.dentist, isNotNull);

    vm.back();
    expect(vm.step, BookingStep.dentist);
    expect(vm.specialty, isNotNull);

    vm.back();
    expect(vm.step, BookingStep.specialty);
    expect(vm.dentists, isEmpty);
  });

  test('changing the specialty drops the dentist, day and time that depended on it', () async {
    final vm = await start();
    vm.chooseSpecialty(vm.specialties.first);
    await settle();
    vm.chooseDentist(vm.dentists.single);
    vm.chooseDay(tomorrow);
    await settle();
    vm.chooseSlot(vm.slots.first);

    vm.chooseSpecialty(vm.specialties.last);
    await settle();

    expect((vm.dentist, vm.day, vm.slot), (null, null, null));
    expect(vm.slots, isEmpty);
    expect(vm.dentists, isEmpty);
    expect(vm.step, BookingStep.dentist);
  });

  test('confirming books exactly the chosen slot for the chosen dentist', () async {
    final vm = await start();
    vm.chooseSpecialty(vm.specialties.first);
    await settle();
    vm.chooseDentist(vm.dentists.single);
    vm.chooseDay(tomorrow);
    await settle();
    vm.chooseSlot(vm.slots.last);

    await vm.confirm.execute();

    expect(appointments.bookings.single.dentistId, 10);
    expect(appointments.bookings.single.slot, vm.slots.last);
    expect(vm.confirm.completed, isTrue);
    expect(vm.booked, isNotNull);
    expect(vm.canGoBack, isFalse);
  });

  test('a slot taken meanwhile sends the patient back to the times, refreshed', () async {
    final vm = await start();
    vm.chooseSpecialty(vm.specialties.first);
    await settle();
    vm.chooseDentist(vm.dentists.single);
    vm.chooseDay(tomorrow);
    await settle();
    vm.chooseSlot(vm.slots.first);
    appointments.bookFailure = apiTaken;
    catalog.slotList = [freeSlot(nineAm.add(const Duration(minutes: 30)))];

    await vm.confirm.execute();

    expect(vm.confirm.error, isTrue);
    expect(((vm.confirm.result as Error).error as ApiException).kind, ApiErrorKind.slotTaken);
    expect(vm.step, BookingStep.time);
    expect(vm.slots, hasLength(1));
    expect(vm.booked, isNull);
  });

  test('a failed catalog call does not end the session, a 401 does', () async {
    catalog.failure = const ApiException(ApiErrorKind.unreachable);
    await start();
    expect(expired, 0);

    catalog.failure = apiExpired;
    await start();
    expect(expired, 1);
  });

  test('a late answer for a day the patient already left is ignored', () async {
    final vm = await start();
    vm.chooseSpecialty(vm.specialties.first);
    await settle();
    vm.chooseDentist(vm.dentists.single);
    vm.chooseDay(tomorrow);
    vm.back(); // before the slots arrive
    await settle();

    expect(vm.step, BookingStep.day);
    expect(vm.slots, isEmpty);
  });
}
