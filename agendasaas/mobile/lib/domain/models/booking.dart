enum BookingStatus {
  pending('PENDING'),
  confirmed('CONFIRMED'),
  cancelled('CANCELLED'),
  completed('COMPLETED'),
  noShow('NO_SHOW');

  const BookingStatus(this.wire);

  final String wire;

  static BookingStatus fromWire(String value) => values.firstWhere((s) => s.wire == value);
}

class Booking {
  const Booking({
    required this.id,
    required this.startAt,
    required this.endAt,
    required this.status,
    required this.serviceName,
    required this.professionalName,
    this.branchName,
  });

  factory Booking.fromJson(Map<String, dynamic> json) => Booking(
    id: (json['id'] as num).toInt(),
    startAt: DateTime.parse(json['startAt'] as String).toUtc(),
    endAt: DateTime.parse(json['endAt'] as String).toUtc(),
    status: BookingStatus.fromWire(json['status'] as String),
    serviceName: json['serviceName'] as String,
    professionalName: json['professionalName'] as String,
    branchName: json['branchName'] as String?,
  );

  final int id;
  final DateTime startAt;
  final DateTime endAt;
  final BookingStatus status;
  final String serviceName;
  final String professionalName;
  final String? branchName;

  /// Still to happen: not cancelled and not already over.
  bool isUpcoming(DateTime now) => (status == BookingStatus.pending || status == BookingStatus.confirmed) && startAt.isAfter(now);

  /// The server refuses anything else with 409; the app just does not offer it.
  bool canCancel(DateTime now) => isUpcoming(now);

  Booking copyWith({BookingStatus? status}) => Booking(
    id: id,
    startAt: startAt,
    endAt: endAt,
    status: status ?? this.status,
    serviceName: serviceName,
    professionalName: professionalName,
    branchName: branchName,
  );
}
