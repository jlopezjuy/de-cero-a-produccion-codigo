import 'package:material_ui/material_ui.dart';

import '../../../domain/models/booking.dart';
import '../../../domain/models/company.dart';

/// Fallback until the company is known. Same defaults as the API (`BrandRules`).
const defaultBrand = Company(name: 'AgendaSaaS', slug: '', timezone: 'UTC', brandColor: '#3A5BA0', radiusPx: 8);

abstract final class AppColors {
  static const surface = Color(0xFFF7F7F8);
  static const ink = Color(0xFF1F2328);
  static const inkSoft = Color(0xFF59636E);
  static const line = Color(0xFFD0D7DE);
  static const danger = Color(0xFFB42318);
  static const warningBackground = Color(0xFFFEF3C7);
  static const warningInk = Color(0xFF7A4A00);
  static const okBackground = Color(0xFFDCFCE7);
  static const okInk = Color(0xFF14532D);
  static const mutedBackground = Color(0xFFE9ECEF);
}

/// The brand of the company as a theme extension, for widgets that need the radius and not only the scheme.
@immutable
class BrandTheme extends ThemeExtension<BrandTheme> {
  const BrandTheme({required this.radius});

  final double radius;

  @override
  BrandTheme copyWith({double? radius}) => BrandTheme(radius: radius ?? this.radius);

  @override
  BrandTheme lerp(BrandTheme? other, double t) => BrandTheme(radius: other == null ? radius : radius + (other.radius - radius) * t);
}

/// One pair of colours and a label per booking status.
@immutable
class BookingColors extends ThemeExtension<BookingColors> {
  const BookingColors(this.byStatus);

  final Map<BookingStatus, ({Color background, Color foreground, String label})> byStatus;

  static const standard = BookingColors({
    BookingStatus.pending: (background: AppColors.warningBackground, foreground: AppColors.warningInk, label: 'Pendiente'),
    BookingStatus.confirmed: (background: AppColors.okBackground, foreground: AppColors.okInk, label: 'Confirmada'),
    BookingStatus.completed: (background: AppColors.mutedBackground, foreground: AppColors.inkSoft, label: 'Atendida'),
    BookingStatus.cancelled: (background: AppColors.mutedBackground, foreground: AppColors.inkSoft, label: 'Cancelada'),
    BookingStatus.noShow: (background: AppColors.mutedBackground, foreground: AppColors.danger, label: 'No asistió'),
  });

  @override
  BookingColors copyWith({Map<BookingStatus, ({Color background, Color foreground, String label})>? byStatus}) => BookingColors(byStatus ?? this.byStatus);

  @override
  BookingColors lerp(BookingColors? other, double t) => t < 0.5 ? this : (other ?? this);
}

Color parseBrandColor(String hex) => Color(0xFF000000 | int.parse(hex.substring(1), radix: 16));

/// The theme of one company: its colour as `primary`, its radius on every control. White text on the brand colour
/// is safe because the API only accepts colours that reach 4.5:1 against white.
ThemeData buildTheme(Company? company) {
  final brand = company ?? defaultBrand;
  final primary = parseBrandColor(brand.brandColor);
  final radius = BorderRadius.circular(brand.radiusPx.toDouble());
  final scheme = ColorScheme(
    brightness: Brightness.light,
    primary: primary,
    onPrimary: Colors.white,
    secondary: primary,
    onSecondary: Colors.white,
    error: AppColors.danger,
    onError: Colors.white,
    surface: AppColors.surface,
    onSurface: AppColors.ink,
    onSurfaceVariant: AppColors.inkSoft,
    outline: AppColors.line,
  );
  final base = ThemeData(colorScheme: scheme, scaffoldBackgroundColor: AppColors.surface);
  return base.copyWith(
    textTheme: base.textTheme.copyWith(
      headlineMedium: const TextStyle(fontSize: 28, fontWeight: FontWeight.w700, color: AppColors.ink, height: 1.15),
      titleMedium: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700, color: AppColors.ink),
      bodyMedium: const TextStyle(fontSize: 15, color: AppColors.ink, height: 1.35),
      bodySmall: const TextStyle(fontSize: 13, color: AppColors.inkSoft),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(minimumSize: const Size(48, 48), shape: RoundedRectangleBorder(borderRadius: radius)),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        minimumSize: const Size(48, 48),
        foregroundColor: AppColors.ink,
        side: const BorderSide(color: AppColors.inkSoft),
        shape: RoundedRectangleBorder(borderRadius: radius),
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(border: OutlineInputBorder(borderRadius: radius)),
    cardTheme: CardThemeData(
      color: Colors.white,
      elevation: 0,
      shape: RoundedRectangleBorder(borderRadius: radius, side: const BorderSide(color: AppColors.line)),
    ),
    extensions: [BrandTheme(radius: brand.radiusPx.toDouble()), BookingColors.standard],
  );
}
