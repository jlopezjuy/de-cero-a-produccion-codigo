import 'package:flutter/foundation.dart';

import '../../data/repositories/auth_repository.dart';
import '../../data/repositories/company_repository.dart';
import '../../data/services/api_client.dart';
import '../../domain/models/company.dart';
import '../../utils/result.dart';

/// Which company the person is in and whether they are signed in. [loading] while the saved state is read.
class SessionViewModel extends ChangeNotifier {
  SessionViewModel({required this._auth, required this._companies});

  final AuthRepository _auth;
  final CompanyRepository _companies;

  bool loading = true;
  bool signedIn = false;
  Company? company;

  /// Set when the saved company could not be loaded for lack of a connection: the app offers to retry.
  Exception? startError;

  /// True after the API rejected the token, so the sign-in can say why it is showing again.
  bool expiredNotice = false;

  Future<void> start() async {
    startError = null;
    signedIn = await _auth.hasSession();
    final slug = await _companies.savedSlug();
    company = null;
    if (slug != null) {
      switch (await _companies.bySlug(slug)) {
        case Ok(:final value):
          company = value;
        case Error(:final error):
          if (error is ApiException && (error.kind == ApiErrorKind.unreachable || error.kind == ApiErrorKind.server)) {
            startError = error;
          } else {
            // The company is gone: forget it, and the session that belonged to it.
            await _companies.forget();
            await _auth.logout();
            signedIn = false;
          }
      }
    }
    loading = false;
    notifyListeners();
  }

  Future<void> chooseCompany(Company chosen) async {
    await _companies.remember(chosen.slug);
    company = chosen;
    notifyListeners();
  }

  void signedInNow() {
    signedIn = true;
    expiredNotice = false;
    notifyListeners();
  }

  /// The API said 401: the token is gone, show the sign-in again.
  void expired() {
    if (!signedIn) return;
    signedIn = false;
    expiredNotice = true;
    notifyListeners();
  }

  Future<void> signOut() async {
    await _auth.logout();
    signedIn = false;
    expiredNotice = false;
    notifyListeners();
  }

  Future<void> changeCompany() async {
    await _auth.logout();
    await _companies.forget();
    company = null;
    signedIn = false;
    expiredNotice = false;
    notifyListeners();
  }
}
