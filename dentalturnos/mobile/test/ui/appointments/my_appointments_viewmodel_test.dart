import 'package:dentalturnos_mobile/data/services/api_client.dart';
import 'package:dentalturnos_mobile/domain/models/appointment.dart';
import 'package:dentalturnos_mobile/ui/appointments/view_models/my_appointments_viewmodel.dart';
import 'package:dentalturnos_mobile/utils/result.dart';
import 'package:flutter_test/flutter_test.dart';

import '../../testing/fakes.dart';

void main() {
  final now = DateTime.utc(2026, 12, 3, 13);

  Future<MyAppointmentsViewModel> loaded(FakeAppointmentRepository repo, {void Function()? onExpired}) async {
    final vm = MyAppointmentsViewModel(repository: repo, clock: () => now, onSessionExpired: onExpired);
    await pumpEventQueue();
    return vm;
  }

  test('upcoming holds active future appointments, soonest first', () async {
    final repo = FakeAppointmentRepository([
      appointment(1, now.add(const Duration(days: 8))),
      appointment(2, now.add(const Duration(days: 1))),
      appointment(3, now.subtract(const Duration(days: 2)), status: AppointmentStatus.completed),
      appointment(4, now.add(const Duration(days: 3)), status: AppointmentStatus.cancelled),
    ]);
    final vm = await loaded(repo);

    expect(vm.upcoming.map((a) => a.id), [2, 1]);
    expect(vm.history.map((a) => a.id), [4, 3]);
  });

  test('an active appointment that already ended is history', () async {
    final vm = await loaded(FakeAppointmentRepository([appointment(1, now.subtract(const Duration(hours: 2)))]));

    expect(vm.upcoming, isEmpty);
    expect(vm.history, hasLength(1));
  });

  test('cancellation is allowed at exactly 24 h of notice and not one minute later', () async {
    final vm = await loaded(FakeAppointmentRepository([]));

    expect(vm.canCancel(appointment(1, now.add(const Duration(hours: 24)))), isTrue);
    expect(vm.canCancel(appointment(2, now.add(const Duration(hours: 23, minutes: 59)))), isFalse);
    expect(vm.canCancel(appointment(3, now.add(const Duration(days: 2)), status: AppointmentStatus.cancelled)), isFalse);
  });

  test('cancel inside the 24 h window is refused without calling the API', () async {
    final repo = FakeAppointmentRepository([appointment(1, now.add(const Duration(hours: 5)))]);
    final vm = await loaded(repo);

    await vm.cancel.execute(1);

    expect(repo.cancelled, isEmpty);
    final error = (vm.cancel.result as Error<void>).error as ApiException;
    expect(error.kind, ApiErrorKind.cancellationTooLate);
    expect(vm.upcoming.single.status, AppointmentStatus.booked);
  });

  test('cancel with enough notice moves the appointment to history', () async {
    final repo = FakeAppointmentRepository([appointment(1, now.add(const Duration(days: 2)))]);
    final vm = await loaded(repo);

    await vm.cancel.execute(1);

    expect(repo.cancelled, [1]);
    expect(vm.cancel.completed, isTrue);
    expect(vm.upcoming, isEmpty);
    expect(vm.history.single.status, AppointmentStatus.cancelled);
  });

  test('when the server says too late, the list is refreshed from the server', () async {
    final repo = FakeAppointmentRepository([appointment(1, now.add(const Duration(days: 2)))])
      ..cancelFailure = const ApiException(ApiErrorKind.cancellationTooLate, status: 400);
    final vm = await loaded(repo);
    repo.items = [appointment(1, now.add(const Duration(days: 2)), status: AppointmentStatus.confirmed)];

    await vm.cancel.execute(1);

    expect(vm.cancel.error, isTrue);
    expect(vm.upcoming.single.status, AppointmentStatus.confirmed);
  });

  test('a failed load exposes the error and keeps no data', () async {
    final repo = FakeAppointmentRepository([])..loadFailure = const ApiException(ApiErrorKind.unreachable);
    final vm = await loaded(repo);

    expect(vm.load.error, isTrue);
    expect(vm.upcoming, isEmpty);
  });

  test('a 401 while loading tells the app the session expired', () async {
    var expired = 0;
    final repo = FakeAppointmentRepository([])..loadFailure = apiExpired;

    await loaded(repo, onExpired: () => expired++);

    expect(expired, 1);
  });

  test('a network failure does not end the session', () async {
    var expired = 0;
    final repo = FakeAppointmentRepository([])..loadFailure = const ApiException(ApiErrorKind.unreachable);

    await loaded(repo, onExpired: () => expired++);

    expect(expired, 0);
  });
}
