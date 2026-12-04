/// A company as anyone may see it: name, how it looks and the time zone its calendar runs in.
class Company {
  const Company({required this.name, required this.slug, required this.timezone, required this.brandColor, required this.radiusPx});

  factory Company.fromJson(Map<String, dynamic> json) => Company(
    name: json['name'] as String,
    slug: json['slug'] as String,
    timezone: json['timezone'] as String,
    brandColor: json['brandColor'] as String,
    radiusPx: (json['radiusPx'] as num).toInt(),
  );

  final String name;
  final String slug;
  final String timezone;

  /// `#RRGGBB`. The API guarantees it reads on white (WCAG AA), so white text on it is safe.
  final String brandColor;
  final int radiusPx;

  @override
  bool operator ==(Object other) => other is Company && other.slug == slug && other.brandColor == brandColor && other.radiusPx == radiusPx && other.name == name;

  @override
  int get hashCode => Object.hash(slug, name, brandColor, radiusPx);
}
