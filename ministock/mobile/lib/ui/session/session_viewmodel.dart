import 'package:flutter/foundation.dart';

import '../../data/repositories/auth_repository.dart';

/// Whether somebody is signed in. `null` while the stored token is still being read.
class SessionViewModel extends ChangeNotifier {
  SessionViewModel({required this._auth});

  final AuthRepository _auth;

  bool? _signedIn;
  bool? get signedIn => _signedIn;

  Future<void> start() async {
    _signedIn = await _auth.hasSession();
    notifyListeners();
  }

  void signedInNow() {
    _signedIn = true;
    notifyListeners();
  }

  /// The API said 401: the token is gone, show the login again.
  void expired() {
    if (_signedIn == false) return;
    _signedIn = false;
    notifyListeners();
  }

  Future<void> signOut() async {
    await _auth.logout();
    _signedIn = false;
    notifyListeners();
  }
}
