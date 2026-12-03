import 'package:material_ui/material_ui.dart';

import '../../../domain/models/appointment.dart';

/// DentalTurnos tokens ("clínica cálida"), shared with the Angular panel (docs/entrega-03 §6).
abstract final class AppColors {
  static const paper = Color(0xFFFBF8F4);
  static const paperDeep = Color(0xFFF3EDE4);
  static const ink = Color(0xFF2B2622);
  static const inkSoft = Color(0xFF5C544D);
  static const line = Color(0xFFE4DCD0);
  /// Control outlines: 3:1 or more on paper, paperDeep and sageSoft (WCAG 1.4.11).
  static const lineStrong = Color(0xFF8C8279);
  static const sage = Color(0xFF4F6E5B);
  static const sageSoft = Color(0xFFE3EBE5);
  static const sand = Color(0xFFC9A96E);
  static const sandSoft = Color(0xFFF4EAD8);
  static const goldInk = Color(0xFF7A5D26);
  static const terracotta = Color(0xFFB5543C);
  static const terracottaInk = Color(0xFF9A432C);
  static const terracottaSoft = Color(0xFFF6E3DD);
}

const displayFont = 'Fraunces';
const textFont = 'AtkinsonHyperlegible';

/// Domain colours that ColorScheme cannot express: one pair per appointment status.
@immutable
class AppointmentColors extends ThemeExtension<AppointmentColors> {
  const AppointmentColors(this.byStatus);

  final Map<AppointmentStatus, ({Color background, Color foreground, String label})> byStatus;

  static const standard = AppointmentColors({
    AppointmentStatus.booked: (background: AppColors.sandSoft, foreground: AppColors.goldInk, label: 'Reservado'),
    AppointmentStatus.confirmed: (background: AppColors.sageSoft, foreground: AppColors.sage, label: 'Confirmado'),
    AppointmentStatus.completed: (background: AppColors.paperDeep, foreground: AppColors.inkSoft, label: 'Atendido'),
    AppointmentStatus.cancelled: (background: AppColors.paperDeep, foreground: AppColors.inkSoft, label: 'Cancelado'),
    AppointmentStatus.noShow: (background: AppColors.terracottaSoft, foreground: AppColors.terracottaInk, label: 'No asistió'),
  });

  @override
  AppointmentColors copyWith({Map<AppointmentStatus, ({Color background, Color foreground, String label})>? byStatus}) =>
      AppointmentColors(byStatus ?? this.byStatus);

  @override
  AppointmentColors lerp(AppointmentColors? other, double t) => t < 0.5 ? this : (other ?? this);
}

ThemeData buildTheme() {
  const scheme = ColorScheme(
    brightness: Brightness.light,
    primary: AppColors.sage,
    onPrimary: Colors.white,
    secondary: AppColors.sand,
    onSecondary: AppColors.ink,
    error: AppColors.terracottaInk,
    onError: Colors.white,
    surface: AppColors.paper,
    onSurface: AppColors.ink,
    onSurfaceVariant: AppColors.inkSoft,
    outline: AppColors.line,
  );
  final base = ThemeData(colorScheme: scheme, fontFamily: textFont, scaffoldBackgroundColor: AppColors.paper);
  return base.copyWith(
    textTheme: base.textTheme.copyWith(
      headlineMedium: const TextStyle(fontFamily: displayFont, fontSize: 30, fontWeight: FontWeight.w600, color: AppColors.ink, height: 1.1),
      titleLarge: const TextStyle(fontFamily: displayFont, fontSize: 24, fontWeight: FontWeight.w600, color: AppColors.ink, height: 1.15),
      titleMedium: const TextStyle(fontFamily: textFont, fontSize: 17, fontWeight: FontWeight.w700, color: AppColors.ink),
      bodyMedium: const TextStyle(fontFamily: textFont, fontSize: 15, color: AppColors.ink, height: 1.35),
      bodySmall: const TextStyle(fontFamily: textFont, fontSize: 13, color: AppColors.inkSoft),
      labelLarge: const TextStyle(fontFamily: textFont, fontSize: 15, fontWeight: FontWeight.w700),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(minimumSize: const Size(48, 48), shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10))),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        minimumSize: const Size(48, 48),
        foregroundColor: AppColors.ink,
        side: const BorderSide(color: AppColors.lineStrong),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
      ),
    ),
    extensions: const [AppointmentColors.standard],
  );
}
