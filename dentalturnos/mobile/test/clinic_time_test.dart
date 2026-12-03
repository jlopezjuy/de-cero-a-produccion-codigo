import 'package:dentalturnos_mobile/utils/clinic_time.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('09:00 at the clinic is 12:00 UTC', () {
    final wall = toClinicWallClock(DateTime.utc(2027, 5, 3, 12));

    expect((wall.hour, wall.minute, wall.day), (9, 0, 3));
  });

  test('late evening UTC is still the previous day at the clinic', () {
    expect(clinicDay(DateTime.utc(2027, 5, 4, 1, 30)), DateTime.utc(2027, 5, 3));
  });

  test('the date parameter is zero padded', () {
    expect(clinicDateParam(DateTime.utc(2027, 1, 5)), '2027-01-05');
  });
}
