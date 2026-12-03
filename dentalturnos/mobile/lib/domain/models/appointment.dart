enum AppointmentStatus {
  booked,
  confirmed,
  cancelled,
  completed,
  noShow;

  static AppointmentStatus fromApi(String value) => switch (value) {
        'BOOKED' => booked,
        'CONFIRMED' => confirmed,
        'CANCELLED' => cancelled,
        'COMPLETED' => completed,
        'NO_SHOW' => noShow,
        _ => throw FormatException('Unknown appointment status: $value'),
      };
}

/// An appointment as the patient sees it. [startAt] and [endAt] are real instants (UTC).
class Appointment {
  const Appointment({
    required this.id,
    required this.dentistName,
    required this.specialty,
    required this.office,
    required this.startAt,
    required this.endAt,
    required this.status,
    this.reason,
  });

  final int id;
  final String dentistName;
  final String specialty;
  final String office;
  final DateTime startAt;
  final DateTime endAt;
  final AppointmentStatus status;
  final String? reason;

  bool get isActive => status == AppointmentStatus.booked || status == AppointmentStatus.confirmed;

  Appointment copyWith({AppointmentStatus? status}) => Appointment(
        id: id,
        dentistName: dentistName,
        specialty: specialty,
        office: office,
        startAt: startAt,
        endAt: endAt,
        status: status ?? this.status,
        reason: reason,
      );
}
