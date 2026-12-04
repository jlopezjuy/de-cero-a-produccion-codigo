import 'package:flutter/foundation.dart';

import '../../data/repositories/auth_repository.dart';
import '../../utils/command.dart';
import '../../utils/result.dart';

class AuthViewModel extends ChangeNotifier {
  AuthViewModel({required this._auth, required this.slug, required this._onSignedIn}) {
    login = Command1(_login);
    signUp = Command1(_signUp);
  }

  final AuthRepository _auth;
  final String slug;
  final VoidCallback _onSignedIn;

  late final Command1<void, ({String username, String password})> login;
  late final Command1<void, SignUpData> signUp;

  Future<Result<void>> _login(({String username, String password}) credentials) async {
    final result = await _auth.login(credentials.username.trim(), credentials.password);
    if (result is Ok) _onSignedIn();
    return result;
  }

  /// Creates the account in this company and signs in with it, so the person lands on their bookings.
  Future<Result<void>> _signUp(SignUpData data) async {
    final created = await _auth.signUp(slug, data);
    if (created is Error) return created;
    return _login((username: data.login, password: data.password));
  }
}
