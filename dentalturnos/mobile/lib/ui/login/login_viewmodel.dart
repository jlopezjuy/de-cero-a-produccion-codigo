import 'package:flutter/foundation.dart';

import '../../data/repositories/auth_repository.dart';
import '../../utils/command.dart';
import '../../utils/result.dart';

class LoginViewModel extends ChangeNotifier {
  LoginViewModel({required this._auth, required this._onSignedIn}) {
    login = Command1(_login);
  }

  final AuthRepository _auth;
  final VoidCallback _onSignedIn;

  late final Command1<void, ({String username, String password})> login;

  Future<Result<void>> _login(({String username, String password}) credentials) async {
    final result = await _auth.login(credentials.username.trim(), credentials.password);
    if (result is Ok) _onSignedIn();
    return result;
  }
}
