import '../../utils/result.dart';
import '../services/api_client.dart';
import '../services/token_store.dart';

abstract class AuthRepository {
  Future<bool> hasSession();
  Future<Result<void>> login(String username, String password);
  Future<void> logout();
}

class AuthRepositoryRemote implements AuthRepository {
  AuthRepositoryRemote({required ApiClient api, required TokenStore tokens})
      : _api = api,
        _tokens = tokens;

  final ApiClient _api;
  final TokenStore _tokens;

  @override
  Future<bool> hasSession() async => await _tokens.read() != null;

  @override
  Future<Result<void>> login(String username, String password) async {
    try {
      final body = await _api.post('/api/authenticate', {'username': username, 'password': password, 'rememberMe': true});
      await _tokens.save((body as Map)['id_token'] as String);
      return const Result.ok(null);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<void> logout() => _tokens.clear();
}
