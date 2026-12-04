import 'package:agendasaas_mobile/utils/company_clock.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:timezone/data/latest.dart' as tzdata;

void main() {
  setUpAll(tzdata.initializeTimeZones);

  group('Buenos Aires (UTC-3, no daylight saving)', () {
    late CompanyClock clock;
    setUp(() => clock = CompanyClock('America/Argentina/Buenos_Aires'));

    test('an instant is read in the company wall clock', () {
      final wall = clock.wallClock(DateTime.utc(2030, 1, 7, 12, 30));

      expect((wall.year, wall.month, wall.day, wall.hour, wall.minute), (2030, 1, 7, 9, 30));
    });

    test('the day of an instant just after midnight UTC is still the day before', () {
      final day = clock.dayOf(DateTime.utc(2030, 1, 8, 1, 0));

      expect((day.year, day.month, day.day), (2030, 1, 7));
    });

    test('the date parameter is yyyy-MM-dd with zero padding', () {
      expect(clock.dateParam(DateTime.utc(2030, 1, 7)), '2030-01-07');
    });

    test('the next days start today in the company calendar and are consecutive', () {
      final days = clock.nextDays(DateTime.utc(2030, 1, 8, 1, 0), 3);

      expect(days.map(clock.dateParam), ['2030-01-07', '2030-01-08', '2030-01-09']);
    });
  });

  group('a zone with daylight saving', () {
    late CompanyClock clock;
    setUp(() => clock = CompanyClock('America/New_York'));

    test('winter and summer have different offsets', () {
      expect(clock.wallClock(DateTime.utc(2030, 1, 7, 14, 0)).hour, 9);
      expect(clock.wallClock(DateTime.utc(2030, 7, 8, 13, 0)).hour, 9);
    });
  });
}
