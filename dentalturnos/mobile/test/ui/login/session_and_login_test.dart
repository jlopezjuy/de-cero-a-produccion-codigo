import 'package:dentalturnos_mobile/data/services/api_client.dart';
import 'package:dentalturnos_mobile/ui/login/login_viewmodel.dart';
import 'package:dentalturnos_mobile/ui/session/session_viewmodel.dart';
import 'package:dentalturnos_mobile/utils/result.dart';
import 'package:flutter_test/flutter_test.dart';

import '../../testing/fakes.dart';

void main() {
  test('the session starts unknown, then follows the stored token', () async {
    final session = SessionViewModel(auth: FakeAuthRepository(session: true));
    expect(session.signedIn, isNull);

    await session.start();

    expect(session.signedIn, isTrue);
  });

  test('expired and sign out both return to signed-out', () async {
    final auth = FakeAuthRepository(session: true);
    final session = SessionViewModel(auth: auth);
    await session.start();

    session.expired();
    expect(session.signedIn, isFalse);

    session.signedInNow();
    await session.signOut();
    expect(session.signedIn, isFalse);
    expect(auth.session, isFalse);
  });

  test('a successful login trims the username and signs in', () async {
    final auth = FakeAuthRepository();
    var signedIn = 0;
    final vm = LoginViewModel(auth: auth, onSignedIn: () => signedIn++);

    await vm.login.execute((username: '  ana ', password: 'secret'));

    expect(auth.attempts.single, (username: 'ana', password: 'secret'));
    expect(vm.login.completed, isTrue);
    expect(signedIn, 1);
  });

  test('wrong credentials stay on the login with an error', () async {
    final auth = FakeAuthRepository()..loginFailure = apiExpired;
    var signedIn = 0;
    final vm = LoginViewModel(auth: auth, onSignedIn: () => signedIn++);

    await vm.login.execute((username: 'ana', password: 'bad'));

    expect(((vm.login.result as Error).error as ApiException).kind, ApiErrorKind.unauthorized);
    expect(signedIn, 0);
  });
}
