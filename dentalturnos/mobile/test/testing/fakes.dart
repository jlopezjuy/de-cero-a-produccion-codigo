import 'dart:async';

import 'package:dentalturnos_mobile/data/repositories/appointment_repository.dart';
import 'package:dentalturnos_mobile/data/repositories/auth_repository.dart';
import 'package:dentalturnos_mobile/data/repositories/catalog_repository.dart';
import 'package:dentalturnos_mobile/data/services/api_client.dart';
import 'package:dentalturnos_mobile/domain/models/appointment.dart';
import 'package:dentalturnos_mobile/domain/models/catalog.dart';
import 'package:dentalturnos_mobile/utils/result.dart';

/// Test double: returns what it was given and records what it was asked.
class FakeAppointmentRepository implements AppointmentRepository {
  FakeAppointmentRepository(this.items);

  List<Appointment> items;
  Completer<void>? gate;
  Exception? loadFailure;
  Exception? cancelFailure;
  Exception? bookFailure;
  final List<int> cancelled = [];
  final List<({int dentistId, FreeSlot slot})> bookings = [];

  @override
  Future<Result<List<Appointment>>> getMyAppointments() async {
    await gate?.future;
    final failure = loadFailure;
    if (failure != null) return Result.error(failure);
    return Result.ok(List.unmodifiable(items));
  }

  @override
  Future<Result<void>> cancel(int appointmentId, {String? reason}) async {
    cancelled.add(appointmentId);
    final failure = cancelFailure;
    if (failure != null) return Result.error(failure);
    items = [for (final a in items) a.id == appointmentId ? a.copyWith(status: AppointmentStatus.cancelled) : a];
    return const Result.ok(null);
  }

  @override
  Future<Result<Appointment>> book({required int dentistId, required FreeSlot slot, String? reason}) async {
    bookings.add((dentistId: dentistId, slot: slot));
    final failure = bookFailure;
    if (failure != null) return Result.error(failure);
    final created = appointment(100 + bookings.length, slot.startAt);
    items = [...items, created];
    return Result.ok(created);
  }
}

class FakeCatalogRepository implements CatalogRepository {
  List<Specialty> specialtyList = const [Specialty(id: 1, name: 'Ortodoncia'), Specialty(id: 2, name: 'Odontología general')];
  Map<int, List<Dentist>> dentistsBySpecialty = {
    1: const [Dentist(id: 10, firstName: 'Lucía', lastName: 'Paz')],
    2: const [],
  };
  List<FreeSlot> slotList = [];
  Exception? failure;
  final List<({int dentistId, DateTime day})> slotRequests = [];

  @override
  Future<Result<List<Specialty>>> specialties() async => failure != null ? Result.error(failure!) : Result.ok(specialtyList);

  @override
  Future<Result<List<Dentist>>> dentists(int specialtyId) async =>
      failure != null ? Result.error(failure!) : Result.ok(dentistsBySpecialty[specialtyId] ?? const []);

  @override
  Future<Result<List<FreeSlot>>> freeSlots(int dentistId, DateTime day) async {
    slotRequests.add((dentistId: dentistId, day: day));
    return failure != null ? Result.error(failure!) : Result.ok(slotList);
  }
}

class FakeAuthRepository implements AuthRepository {
  FakeAuthRepository({this.session = false});

  bool session;
  Exception? loginFailure;
  final List<({String username, String password})> attempts = [];

  @override
  Future<bool> hasSession() async => session;

  @override
  Future<Result<void>> login(String username, String password) async {
    attempts.add((username: username, password: password));
    final failure = loginFailure;
    if (failure != null) return Result.error(failure);
    session = true;
    return const Result.ok(null);
  }

  @override
  Future<void> logout() async => session = false;
}

Appointment appointment(int id, DateTime start, {AppointmentStatus status = AppointmentStatus.booked, String specialty = 'Odontología general'}) => Appointment(
      id: id,
      dentistName: 'Dra. Prueba',
      specialty: specialty,
      office: 'Consultorio 1',
      startAt: start,
      endAt: start.add(const Duration(minutes: 30)),
      status: status,
    );

FreeSlot freeSlot(DateTime start, {int officeId = 2}) =>
    FreeSlot(startAt: start, endAt: start.add(const Duration(minutes: 30)), officeId: officeId, officeName: 'Consultorio 1');

const apiTaken = ApiException(ApiErrorKind.slotTaken, status: 409);
const apiExpired = ApiException(ApiErrorKind.unauthorized, status: 401);
