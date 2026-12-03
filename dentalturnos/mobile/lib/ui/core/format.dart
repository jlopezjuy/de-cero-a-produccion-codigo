import 'package:intl/intl.dart';

import '../../utils/clinic_time.dart';

/// "Jueves 3 de diciembre", in clinic time.
String dayLabel(DateTime instant) => toBeginningOfSentenceCase(DateFormat("EEEE d 'de' MMMM", 'es').format(toClinicWallClock(instant)));

/// "09:30", in clinic time.
String timeLabel(DateTime instant) => DateFormat('HH:mm', 'es').format(toClinicWallClock(instant));

/// "3 dic", in clinic time.
String shortDayLabel(DateTime instant) => DateFormat('d MMM', 'es').format(toClinicWallClock(instant));
