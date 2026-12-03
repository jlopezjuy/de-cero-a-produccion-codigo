class Specialty {
  const Specialty({required this.id, required this.name});
  final int id;
  final String name;
}

class Dentist {
  const Dentist({required this.id, required this.firstName, required this.lastName});
  final int id;
  final String firstName;
  final String lastName;

  String get fullName => '$firstName $lastName';
}

/// A time the patient can book. [startAt] and [endAt] are real instants (UTC).
class FreeSlot {
  const FreeSlot({required this.startAt, required this.endAt, required this.officeId, required this.officeName});
  final DateTime startAt;
  final DateTime endAt;
  final int officeId;
  final String officeName;
}
