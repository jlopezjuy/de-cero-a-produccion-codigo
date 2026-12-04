import 'package:agendasaas_mobile/data/services/api_client.dart';
import 'package:agendasaas_mobile/ui/session/session_viewmodel.dart';
import 'package:flutter_test/flutter_test.dart';

import '../testing/fakes.dart';

void main() {
  test('before it starts nothing is known', () {
    final session = SessionViewModel(auth: FakeAuthRepository(), companies: FakeCompanyRepository());

    expect(session.loading, isTrue);
  });

  test('with no saved company the person must choose one', () async {
    final session = SessionViewModel(auth: FakeAuthRepository(), companies: FakeCompanyRepository());

    await session.start();

    expect(session.loading, isFalse);
    expect(session.company, isNull);
    expect(session.signedIn, isFalse);
  });

  test('a saved company is loaded again, with its brand', () async {
    final session = SessionViewModel(auth: FakeAuthRepository(session: true), companies: FakeCompanyRepository(saved: 'estetica-sur'));

    await session.start();

    expect(session.company, estetica);
    expect(session.signedIn, isTrue);
  });

  test('no connection at start keeps the choice and offers to retry', () async {
    final companies = FakeCompanyRepository(saved: 'estetica-sur')..failure = const ApiException(ApiErrorKind.unreachable);
    final session = SessionViewModel(auth: FakeAuthRepository(), companies: companies);

    await session.start();

    expect(session.startError, isNotNull);
    expect(companies.saved, 'estetica-sur');

    companies.failure = null;
    await session.start();

    expect(session.startError, isNull);
    expect(session.company, estetica);
  });

  test('a saved company that no longer exists is forgotten', () async {
    final companies = FakeCompanyRepository(saved: 'gone');
    final session = SessionViewModel(auth: FakeAuthRepository(), companies: companies);

    await session.start();

    expect(session.company, isNull);
    expect(companies.saved, isNull);
  });

  test('choosing a company remembers it', () async {
    final companies = FakeCompanyRepository();
    final session = SessionViewModel(auth: FakeAuthRepository(), companies: companies);
    await session.start();

    await session.chooseCompany(estetica);

    expect(session.company, estetica);
    expect(companies.saved, 'estetica-sur');
  });

  test('an expired token shows the sign-in again but keeps the company', () async {
    final session = SessionViewModel(auth: FakeAuthRepository(session: true), companies: FakeCompanyRepository(saved: 'barberia-norte'));
    await session.start();

    session.expired();

    expect(session.signedIn, isFalse);
    expect(session.expiredNotice, isTrue);
    expect(session.company, barberia);
  });

  test('signing out keeps the company, changing company forgets it', () async {
    final auth = FakeAuthRepository(session: true);
    final companies = FakeCompanyRepository(saved: 'barberia-norte');
    final session = SessionViewModel(auth: auth, companies: companies);
    await session.start();

    await session.signOut();
    expect(auth.session, isFalse);
    expect(session.company, barberia);
    expect(session.expiredNotice, isFalse);

    await session.changeCompany();
    expect(session.company, isNull);
    expect(companies.saved, isNull);
  });
}
