import 'package:timezone/timezone.dart' as tz;

/// The API speaks UTC instants; people think in the wall clock of the company they book with. This is the one
/// place that converts, so no screen touches time zones. Needs `initializeTimeZones()` to have run once.
class CompanyClock {
  CompanyClock(String zoneName) : _zone = tz.getLocation(zoneName);

  final tz.Location _zone;

  /// An instant as wall-clock fields of the company (`hour`, `day`, ...). Do not compare it with other instants.
  DateTime wallClock(DateTime instant) => tz.TZDateTime.from(instant, _zone);

  /// The calendar day the instant falls on at the company, as a UTC midnight used only as a label.
  DateTime dayOf(DateTime instant) {
    final wall = wallClock(instant);
    return DateTime.utc(wall.year, wall.month, wall.day);
  }

  /// `yyyy-MM-dd`, the format of the availability endpoint.
  String dateParam(DateTime day) =>
      '${day.year.toString().padLeft(4, '0')}-${day.month.toString().padLeft(2, '0')}-${day.day.toString().padLeft(2, '0')}';

  /// [count] consecutive calendar days starting today at the company.
  List<DateTime> nextDays(DateTime now, int count) {
    final today = dayOf(now);
    return [for (var i = 0; i < count; i++) today.add(Duration(days: i))];
  }
}
