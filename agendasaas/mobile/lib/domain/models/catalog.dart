import 'company.dart';

class Branch {
  const Branch({required this.id, required this.name, this.address});

  factory Branch.fromJson(Map<String, dynamic> json) => Branch(id: (json['id'] as num).toInt(), name: json['name'] as String, address: json['address'] as String?);

  final int id;
  final String name;
  final String? address;
}

class Professional {
  const Professional({required this.id, required this.name, this.branchId});

  factory Professional.fromJson(Map<String, dynamic> json) =>
      Professional(id: (json['id'] as num).toInt(), name: json['name'] as String, branchId: (json['branchId'] as num?)?.toInt());

  final int id;
  final String name;
  final int? branchId;
}

class ServiceItem {
  const ServiceItem({required this.id, required this.name, required this.durationMinutes, required this.price});

  factory ServiceItem.fromJson(Map<String, dynamic> json) => ServiceItem(
    id: (json['id'] as num).toInt(),
    name: json['name'] as String,
    durationMinutes: (json['durationMinutes'] as num).toInt(),
    price: (json['price'] as num).toDouble(),
  );

  final int id;
  final String name;
  final int durationMinutes;
  final double price;
}

/// Everything the booking screens need. Any professional of the company can do any service.
class Catalog {
  const Catalog({required this.company, required this.branches, required this.professionals, required this.services});

  factory Catalog.fromJson(Map<String, dynamic> json) => Catalog(
    company: Company.fromJson(json['company'] as Map<String, dynamic>),
    branches: [for (final b in json['branches'] as List) Branch.fromJson(b as Map<String, dynamic>)],
    professionals: [for (final p in json['professionals'] as List) Professional.fromJson(p as Map<String, dynamic>)],
    services: [for (final s in json['services'] as List) ServiceItem.fromJson(s as Map<String, dynamic>)],
  );

  final Company company;
  final List<Branch> branches;
  final List<Professional> professionals;
  final List<ServiceItem> services;

  String? branchName(int? id) {
    for (final b in branches) {
      if (b.id == id) return b.name;
    }
    return null;
  }
}
