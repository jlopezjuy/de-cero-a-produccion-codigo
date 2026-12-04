import 'package:intl/intl.dart';

import '../../utils/company_clock.dart';

/// "Lunes 7 de enero", in the wall clock of the company.
String dayLabel(CompanyClock clock, DateTime instant) =>
    toBeginningOfSentenceCase(DateFormat("EEEE d 'de' MMMM", 'es').format(clock.wallClock(instant)));

/// "09:30", in the wall clock of the company.
String timeLabel(CompanyClock clock, DateTime instant) => DateFormat('HH:mm', 'es').format(clock.wallClock(instant));

/// "Lun 7 ene" for a calendar day of the company (a UTC midnight used as a label).
String calendarDayLabel(DateTime day) => toBeginningOfSentenceCase(DateFormat('EEE d MMM', 'es').format(day));

String priceLabel(double price) => NumberFormat.currency(locale: 'es_AR', symbol: r'$', decimalDigits: 0).format(price);
