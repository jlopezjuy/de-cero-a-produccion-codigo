import 'package:agendasaas_mobile/data/services/api_client.dart';
import 'package:agendasaas_mobile/ui/booking/booking_viewmodel.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:timezone/data/latest.dart' as tzdata;

import '../testing/fakes.dart';

void main() {
  // Saturday 2030-01-05 12:00 in Buenos Aires.
  final now = DateTime.utc(2030, 1, 5, 15);
  final monday = DateTime.utc(2030, 1, 7);
  final slot = DateTime.utc(2030, 1, 7, 12, 30);

  late FakeCatalogRepository catalog;
  late FakeBookingRepository bookings;
  var expired = 0;

  setUpAll(tzdata.initializeTimeZones);

  Future<BookingViewModel> started() async {
    final vm = BookingViewModel(catalog: catalog, bookings: bookings, clock: () => now, onSessionExpired: () => expired++);
    await vm.loadCatalog.execute();
    return vm;
  }

  setUp(() {
    expired = 0;
    catalog = FakeCatalogRepository()..defaultSlots = [slot];
    bookings = FakeBookingRepository([]);
  });

  test('it starts asking for the service once the catalogue is in', () async {
    final vm = await started();

    expect(vm.step, BookingStep.service);
    expect(vm.catalog!.services, hasLength(2));
  });

  test('each choice moves to the next step and "back" forgets the last one', () async {
    final vm = await started();

    vm.chooseService(corte);
    expect(vm.step, BookingStep.professional);
    vm.chooseProfessional(bruno);
    expect(vm.step, BookingStep.day);
    await vm.chooseDay(monday);
    expect(vm.step, BookingStep.time);
    vm.chooseSlot(slot);
    expect(vm.step, BookingStep.confirm);

    vm.back();
    expect(vm.step, BookingStep.time);
    vm.back();
    expect(vm.step, BookingStep.day);
    expect(vm.day, isNull);
  });

  test('changing the service drops what depended on it', () async {
    final vm = await started();
    vm.chooseService(corte);
    vm.chooseProfessional(bruno);
    await vm.chooseDay(monday);
    vm.chooseSlot(slot);

    vm.chooseService(barba);

    expect(vm.step, BookingStep.professional);
    expect(vm.professional, isNull);
    expect(vm.slot, isNull);
  });

  test('the days start today in the company calendar', () async {
    final vm = await started();

    expect(vm.days.first, DateTime.utc(2030, 1, 5));
    expect(vm.days, hasLength(bookingHorizonDays));
  });

  test('choosing a day asks the free slots of that service and professional', () async {
    final vm = await started();
    vm.chooseService(barba);
    vm.chooseProfessional(bruno);

    await vm.chooseDay(monday);

    expect(catalog.slotRequests.single, (serviceId: 2, professionalId: 10, day: monday));
    expect(vm.slots, [slot]);
  });

  test('confirming sends the chosen ids and instant and keeps the booking', () async {
    final vm = await started();
    vm.chooseService(corte);
    vm.chooseProfessional(bruno);
    await vm.chooseDay(monday);
    vm.chooseSlot(slot);

    await vm.confirm.execute();

    expect(bookings.requests.single, (professionalId: 10, serviceId: 1, startAt: slot));
    expect(vm.booked!.startAt, slot);
  });

  test('a conflict on confirm goes back to the times and reloads them', () async {
    final vm = await started();
    vm.chooseService(corte);
    vm.chooseProfessional(bruno);
    await vm.chooseDay(monday);
    vm.chooseSlot(slot);
    bookings.bookFailure = const ApiException(ApiErrorKind.conflict, status: 409);
    catalog.defaultSlots = [];

    await vm.confirm.execute();

    expect(vm.step, BookingStep.time);
    expect(vm.slots, isEmpty);
    expect(vm.slotTaken, isTrue);
    expect(vm.booked, isNull);
  });

  test('a 401 asks the session to end', () async {
    catalog.failure = const ApiException(ApiErrorKind.unauthorized);

    await started();

    expect(expired, 1);
  });
}
