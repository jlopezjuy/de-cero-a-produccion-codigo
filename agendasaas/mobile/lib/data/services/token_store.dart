import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Where the session token lives between launches.
abstract class TokenStore {
  Future<String?> read();
  Future<void> save(String token);
  Future<void> clear();
}

/// Which company the person chose (its slug), so the app opens already branded.
abstract class CompanyStore {
  Future<String?> read();
  Future<void> save(String slug);
  Future<void> clear();
}

class InMemoryTokenStore implements TokenStore {
  String? _token;

  @override
  Future<String?> read() async => _token;

  @override
  Future<void> save(String token) async => _token = token;

  @override
  Future<void> clear() async => _token = null;
}

class InMemoryCompanyStore implements CompanyStore {
  String? _slug;

  @override
  Future<String?> read() async => _slug;

  @override
  Future<void> save(String slug) async => _slug = slug;

  @override
  Future<void> clear() async => _slug = null;
}

/// Keychain on iOS, encrypted preferences on Android. The token is a credential: never plain preferences.
class SecureTokenStore implements TokenStore {
  SecureTokenStore([FlutterSecureStorage? storage]) : _storage = storage ?? const FlutterSecureStorage();

  static const _key = 'session_token';
  final FlutterSecureStorage _storage;

  @override
  Future<String?> read() => _storage.read(key: _key);

  @override
  Future<void> save(String token) => _storage.write(key: _key, value: token);

  @override
  Future<void> clear() => _storage.delete(key: _key);
}

class SecureCompanyStore implements CompanyStore {
  SecureCompanyStore([FlutterSecureStorage? storage]) : _storage = storage ?? const FlutterSecureStorage();

  static const _key = 'company_slug';
  final FlutterSecureStorage _storage;

  @override
  Future<String?> read() => _storage.read(key: _key);

  @override
  Future<void> save(String slug) => _storage.write(key: _key, value: slug);

  @override
  Future<void> clear() => _storage.delete(key: _key);
}
