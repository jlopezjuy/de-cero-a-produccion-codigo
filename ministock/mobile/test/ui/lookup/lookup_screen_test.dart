import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:ministock_mobile/ui/lookup/lookup_screen.dart';
import 'package:ministock_mobile/ui/lookup/lookup_viewmodel.dart';

import '../../testing/fakes.dart';

void main() {
  late FakeProductRepository repo;
  var signedOut = 0;

  Future<void> open(WidgetTester tester) async {
    repo = FakeProductRepository();
    signedOut = 0;
    final vm = LookupViewModel(repository: repo, onSessionExpired: () {});
    await tester.pumpWidget(MaterialApp(home: LookupScreen(viewModel: vm, onSignOut: () => signedOut++)));
  }

  Future<void> search(WidgetTester tester, String term) async {
    await tester.enterText(find.byType(TextField), term);
    await tester.testTextInput.receiveAction(TextInputAction.search);
    await tester.pumpAndSettle();
  }

  testWidgets('the search box has the focus as soon as the screen opens, for a Bluetooth barcode reader', (tester) async {
    await open(tester);
    await tester.pump();

    final field = tester.widget<TextField>(find.byType(TextField));
    expect(field.focusNode?.hasFocus ?? field.autofocus, isTrue);
  });

  testWidgets('shows name, SKU, price and stock of what it finds', (tester) async {
    await open(tester);
    repo.items = [product()];

    await search(tester, '7791234567890');

    expect(find.text('Lápiz negro'), findsOneWidget);
    expect(find.text('LAP-1'), findsOneWidget);
    expect(find.text(r'$ 2,50'), findsOneWidget);
    expect(find.textContaining('20'), findsWidgets);
  });

  testWidgets('says "Sin stock" and "Stock bajo" in words, each with an icon', (tester) async {
    await open(tester);
    repo.items = [product(id: 1, stock: 0), product(id: 2, sku: 'B', stock: 3, minStock: 5)];

    await search(tester, 'x');

    expect(find.text('Sin stock'), findsOneWidget);
    expect(find.textContaining('Stock bajo'), findsOneWidget);
    expect(find.byIcon(Icons.block), findsOneWidget);
    expect(find.byIcon(Icons.warning_amber_rounded), findsOneWidget);
  });

  testWidgets('says so when nothing matches', (tester) async {
    await open(tester);

    await search(tester, 'zzz');

    expect(find.textContaining('No encontramos productos para «zzz»'), findsOneWidget);
  });

  testWidgets('shows a message and keeps the screen usable when the search fails', (tester) async {
    await open(tester);
    repo.failure = Exception('down');

    await search(tester, 'x');

    expect(find.textContaining('Algo salió mal'), findsOneWidget);
    expect(find.byType(TextField), findsOneWidget);
  });

  testWidgets('selects the text after a search so the next scan replaces it', (tester) async {
    await open(tester);
    repo.items = [product()];

    await search(tester, '7791234567890');

    final field = tester.widget<TextField>(find.byType(TextField));
    expect(field.controller!.selection, const TextSelection(baseOffset: 0, extentOffset: 13));
  });

  testWidgets('signs out', (tester) async {
    await open(tester);

    await tester.tap(find.byTooltip('Salir'));

    expect(signedOut, 1);
  });
}
