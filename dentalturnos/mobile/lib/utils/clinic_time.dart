/// The clinic works in America/Argentina/Buenos_Aires (UTC-3, no daylight saving). The API speaks UTC instants;
/// patients think in clinic time. These helpers convert at the edge so the UI never touches time zones.
const clinicOffset = Duration(hours: -3);

/// An instant shown as clinic wall-clock time. The result is flagged UTC only so that `.hour`, `.day`
/// and friends read the shifted fields; do not compare it with real instants.
DateTime toClinicWallClock(DateTime instant) => instant.toUtc().add(clinicOffset);

/// Today's date at the clinic, as `yyyy-MM-dd` (the format of the free-slots endpoint).
String clinicDateParam(DateTime date) {
  final d = date;
  return '${d.year.toString().padLeft(4, '0')}-${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}';
}

/// The calendar day at the clinic for an instant, with no time part.
DateTime clinicDay(DateTime instant) {
  final w = toClinicWallClock(instant);
  return DateTime.utc(w.year, w.month, w.day);
}
