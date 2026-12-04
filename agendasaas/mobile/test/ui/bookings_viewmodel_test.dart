import 'package:agendasaas_mobile/data/services/api_client.dart';
import 'package:agendasaas_mobile/domain/models/booking.dart';
import 'package:agendasaas_mobile/ui/bookings/bookings_viewmodel.dart';
import 'package:flutter_test/flutter_test.dart';

import '../testing/fakes.dart';

void main() {
  final now = DateTime.utc(2030, 1, 5, 15);
  final tomorrow = DateTime.utc(2030, 1, 6, 13);
  final nextWeek = DateTime.utc(2030, 1, 12, 13);
  final lastWeek = DateTime.utc(2029, 12, 29, 13);

  late FakeBookingRepository repository;
  var expired = 0;

  BookingsViewModel build() => BookingsViewModel(repository: repository, clock: () => now, onSessionExpired: () => expired++);

  setUp(() {
    expired = 0;
    repository = FakeBookingRepository([
      booking(1, nextWeek),
      booking(2, tomorrow, status: BookingStatus.confirmed),
      booking(3, lastWeek, status: BookingStatus.completed),
      booking(4, nextWeek.add(const Duration(days: 1)), status: BookingStatus.cancelled),
    ]);
  });

  test('upcoming holds only open future bookings, the soonest first', () async {
    final vm = build();
    await vm.load.execute();

    expect(vm.upcoming.map((b) => b.id), [2, 1]);
  });

  test('past holds everything else, the most recent first', () async {
    final vm = build();
    await vm.load.execute();

    expect(vm.past.map((b) => b.id), [4, 3]);
  });

  test('cancelling asks the API and reloads the list', () async {
    final vm = build();
    await vm.load.execute();

    await vm.cancel.execute(vm.upcoming.first);

    expect(repository.cancelled, [2]);
    expect(vm.upcoming.map((b) => b.id), [1]);
    expect(vm.past.map((b) => b.id), containsAll([2, 4, 3]));
  });

  test('a failed cancellation leaves the list as it was and exposes the error', () async {
    repository.cancelFailure = const ApiException(ApiErrorKind.conflict);
    final vm = build();
    await vm.load.execute();

    await vm.cancel.execute(vm.upcoming.first);

    expect(vm.cancel.error, isTrue);
    expect(vm.upcoming.map((b) => b.id), [2, 1]);
  });

  test('a 401 asks the session to end', () async {
    repository.loadFailure = const ApiException(ApiErrorKind.unauthorized);
    final vm = build();

    await vm.load.execute();

    expect(expired, 1);
  });

  test('only an open booking in the future can be cancelled', () {
    expect(booking(1, tomorrow).canCancel(now), isTrue);
    expect(booking(1, tomorrow, status: BookingStatus.cancelled).canCancel(now), isFalse);
    expect(booking(1, lastWeek).canCancel(now), isFalse);
  });
}
