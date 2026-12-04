import 'package:flutter_test/flutter_test.dart';
import 'package:ministock_mobile/ui/lookup/lookup_viewmodel.dart';
import 'package:ministock_mobile/utils/result.dart';

import '../../testing/fakes.dart';

void main() {
  test('starts with nothing searched', () {
    final vm = LookupViewModel(repository: FakeProductRepository(), onSessionExpired: () {});

    expect(vm.searched, isNull);
    expect(vm.products, isEmpty);
  });

  test('a search keeps the term and the products it found', () async {
    final repo = FakeProductRepository([product()]);
    final vm = LookupViewModel(repository: repo, onSessionExpired: () {});

    await vm.search.execute('  lapiz ');

    expect(repo.searches, ['lapiz']);
    expect(vm.searched, 'lapiz');
    expect(vm.products.single.sku, 'LAP-1');
  });

  test('an empty term does not call the server', () async {
    final repo = FakeProductRepository([product()]);
    final vm = LookupViewModel(repository: repo, onSessionExpired: () {});

    await vm.search.execute('   ');

    expect(repo.searches, isEmpty);
    expect(vm.searched, isNull);
  });

  test('a failed search keeps what was on screen and exposes the error', () async {
    final repo = FakeProductRepository([product()]);
    final vm = LookupViewModel(repository: repo, onSessionExpired: () {});
    await vm.search.execute('lapiz');

    repo.failure = Exception('down');
    await vm.search.execute('regla');

    expect(vm.search.error, isTrue);
    expect(vm.searched, 'lapiz');
    expect(vm.products, hasLength(1));
  });

  test('an expired token sends the app back to the login', () async {
    var expired = 0;
    final vm = LookupViewModel(repository: FakeProductRepository()..failure = apiExpired, onSessionExpired: () => expired++);

    await vm.search.execute('x');

    expect(expired, 1);
    expect(vm.search.result, isA<Error>());
  });
}
