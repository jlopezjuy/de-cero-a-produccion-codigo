import 'dart:async';

import 'package:agendasaas_mobile/data/repositories/auth_repository.dart';
import 'package:agendasaas_mobile/data/repositories/booking_repository.dart';
import 'package:agendasaas_mobile/data/repositories/catalog_repository.dart';
import 'package:agendasaas_mobile/data/repositories/company_repository.dart';
import 'package:agendasaas_mobile/data/services/api_client.dart';
import 'package:agendasaas_mobile/domain/models/booking.dart';
import 'package:agendasaas_mobile/domain/models/catalog.dart';
import 'package:agendasaas_mobile/domain/models/company.dart';
import 'package:agendasaas_mobile/utils/result.dart';

const barberia = Company(name: 'Barbería Norte', slug: 'barberia-norte', timezone: 'America/Argentina/Buenos_Aires', brandColor: '#3A5BA0', radiusPx: 8);
const estetica = Company(name: 'Estética Sur', slug: 'estetica-sur', timezone: 'America/Argentina/Buenos_Aires', brandColor: '#0B6E4F', radiusPx: 4);

const corte = ServiceItem(id: 1, name: 'Corte', durationMinutes: 30, price: 12000);
const barba = ServiceItem(id: 2, name: 'Barba', durationMinutes: 20, price: 8000);
const bruno = Professional(id: 10, name: 'Bruno', branchId: 100);

Catalog catalogOf(Company company) => Catalog(
  company: company,
  branches: const [Branch(id: 100, name: 'Sucursal Centro', address: 'Calle 1')],
  professionals: const [bruno],
  services: const [corte, barba],
);

Booking booking(int id, DateTime startAt, {BookingStatus status = BookingStatus.pending}) => Booking(
  id: id,
  startAt: startAt,
  endAt: startAt.add(const Duration(minutes: 30)),
  status: status,
  serviceName: 'Corte',
  professionalName: 'Bruno',
  branchName: 'Sucursal Centro',
);

class FakeCompanyRepository implements CompanyRepository {
  FakeCompanyRepository({this.saved});

  String? saved;
  Map<String, Company> known = {'barberia-norte': barberia, 'estetica-sur': estetica};
  Exception? failure;
  final List<String> lookups = [];

  @override
  Future<Result<Company>> bySlug(String slug) async {
    lookups.add(slug);
    if (failure != null) return Result.error(failure!);
    final company = known[slug];
    return company == null ? Result.error(const ApiException(ApiErrorKind.notFound, status: 404)) : Result.ok(company);
  }

  @override
  Future<String?> savedSlug() async => saved;

  @override
  Future<void> remember(String slug) async => saved = slug;

  @override
  Future<void> forget() async => saved = null;
}

class FakeAuthRepository implements AuthRepository {
  FakeAuthRepository({this.session = false});

  bool session;
  Exception? loginFailure;
  Exception? signUpFailure;
  final List<({String username, String password})> logins = [];
  final List<({String slug, SignUpData data})> signUps = [];

  @override
  Future<bool> hasSession() async => session;

  @override
  Future<Result<void>> login(String username, String password) async {
    logins.add((username: username, password: password));
    if (loginFailure != null) return Result.error(loginFailure!);
    session = true;
    return const Result.ok(null);
  }

  @override
  Future<Result<void>> signUp(String slug, SignUpData data) async {
    signUps.add((slug: slug, data: data));
    if (signUpFailure != null) return Result.error(signUpFailure!);
    return const Result.ok(null);
  }

  @override
  Future<void> logout() async => session = false;
}

class FakeCatalogRepository implements CatalogRepository {
  Catalog catalogValue = catalogOf(barberia);
  Map<String, List<DateTime>> slotsByDay = {};
  List<DateTime> defaultSlots = [];
  Exception? failure;
  final List<({int serviceId, int professionalId, DateTime day})> slotRequests = [];

  @override
  Future<Result<Catalog>> catalog() async => failure != null ? Result.error(failure!) : Result.ok(catalogValue);

  @override
  Future<Result<List<DateTime>>> freeSlots({required int serviceId, required int professionalId, required DateTime day}) async {
    slotRequests.add((serviceId: serviceId, professionalId: professionalId, day: day));
    return failure != null ? Result.error(failure!) : Result.ok(defaultSlots);
  }
}

class FakeBookingRepository implements BookingRepository {
  FakeBookingRepository(this.items);

  List<Booking> items;
  Completer<void>? gate;
  Exception? loadFailure;
  Exception? bookFailure;
  Exception? cancelFailure;
  final List<({int professionalId, int serviceId, DateTime startAt})> requests = [];
  final List<int> cancelled = [];

  @override
  Future<Result<List<Booking>>> mine() async {
    await gate?.future;
    if (loadFailure != null) return Result.error(loadFailure!);
    return Result.ok(List.unmodifiable(items));
  }

  @override
  Future<Result<Booking>> book({required int professionalId, required int serviceId, required DateTime startAt}) async {
    requests.add((professionalId: professionalId, serviceId: serviceId, startAt: startAt));
    if (bookFailure != null) return Result.error(bookFailure!);
    final created = booking(100 + requests.length, startAt);
    items = [...items, created];
    return Result.ok(created);
  }

  @override
  Future<Result<Booking>> cancel(int id) async {
    cancelled.add(id);
    if (cancelFailure != null) return Result.error(cancelFailure!);
    items = [for (final b in items) b.id == id ? b.copyWith(status: BookingStatus.cancelled) : b];
    return Result.ok(items.firstWhere((b) => b.id == id));
  }
}
