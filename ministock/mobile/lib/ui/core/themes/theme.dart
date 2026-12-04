import 'package:material_ui/material_ui.dart';

/// MiniStock "mostrador" tokens, the same as the Angular counter: white paper, near-black ink, one green, one orange.
/// The orange is never used alone: a warning always has an icon and words.
abstract final class AppColors {
  static const paper = Color(0xFFFFFFFF);
  static const paperDim = Color(0xFFF3F4F6);
  static const ink = Color(0xFF111418);
  static const inkSoft = Color(0xFF4B5563);
  static const line = Color(0xFFD1D5DB);
  static const accent = Color(0xFF0B6E4F);
  static const warn = Color(0xFFC2410C);
}

/// Prices and quantities line up in a column: monospaced digits of equal width.
const numberStyle = TextStyle(fontFamily: 'monospace', fontFeatures: [FontFeature.tabularFigures()]);

ThemeData buildTheme() {
  const scheme = ColorScheme(
    brightness: Brightness.light,
    primary: AppColors.accent,
    onPrimary: Colors.white,
    secondary: AppColors.accent,
    onSecondary: Colors.white,
    error: AppColors.warn,
    onError: Colors.white,
    surface: AppColors.paper,
    onSurface: AppColors.ink,
    onSurfaceVariant: AppColors.inkSoft,
    outline: AppColors.line,
  );
  final base = ThemeData(colorScheme: scheme, scaffoldBackgroundColor: AppColors.paper);
  const radius = BorderRadius.all(Radius.circular(4));
  return base.copyWith(
    textTheme: base.textTheme.copyWith(
      headlineMedium: const TextStyle(fontSize: 28, fontWeight: FontWeight.w600, color: AppColors.ink),
      titleMedium: const TextStyle(fontSize: 17, fontWeight: FontWeight.w600, color: AppColors.ink),
      bodyMedium: const TextStyle(fontSize: 15, color: AppColors.ink),
      bodySmall: const TextStyle(fontSize: 13, color: AppColors.inkSoft),
    ),
    inputDecorationTheme: const InputDecorationTheme(border: OutlineInputBorder(borderRadius: radius)),
    filledButtonTheme: FilledButtonThemeData(style: FilledButton.styleFrom(minimumSize: const Size(48, 48), shape: const RoundedRectangleBorder(borderRadius: radius))),
  );
}
