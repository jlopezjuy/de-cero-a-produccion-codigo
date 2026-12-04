import '../../utils/result.dart';
import '../services/api_client.dart';
import '../services/token_store.dart';

typedef SignUpData = ({String fullName, String email, String login, String password, String phone});

abstract class AuthRepository {
  Future<bool> hasSession();
  Future<Result<void>> login(String username, String password);
  Future<Result<void>> signUp(String slug, SignUpData data);
  Future<void> logout();
}

class AuthRepositoryRemote implements AuthRepository {
  AuthRepositoryRemote({required this._api, required this._tokens});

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
  Future<Result<void>> signUp(String slug, SignUpData data) async {
    try {
      await _api.post('/api/public/companies/${Uri.encodeComponent(slug)}/signup', {
        'login': data.login,
        'email': data.email,
        'password': data.password,
        'fullName': data.fullName,
        if (data.phone.isNotEmpty) 'phone': data.phone,
      });
      return const Result.ok(null);
    } on ApiException catch (e) {
      return Result.error(e);
    }
  }

  @override
  Future<void> logout() => _tokens.clear();
}
