import 'package:material_ui/material_ui.dart';

import '../../domain/models/product.dart';
import '../../utils/result.dart';
import '../core/messages.dart';
import '../core/themes/theme.dart';
import 'lookup_viewmodel.dart';

class LookupScreen extends StatefulWidget {
  const LookupScreen({super.key, required this.viewModel, required this.onSignOut});

  final LookupViewModel viewModel;
  final VoidCallback onSignOut;

  @override
  State<LookupScreen> createState() => _LookupScreenState();
}

class _LookupScreenState extends State<LookupScreen> {
  final _controller = TextEditingController();
  final _focus = FocusNode();

  @override
  void dispose() {
    _controller.dispose();
    _focus.dispose();
    super.dispose();
  }

  /// A reader types the code and sends Enter. Whatever is left in the box is selected, so the next scan replaces it.
  Future<void> _submit(String term) async {
    await widget.viewModel.search.execute(term);
    if (!mounted) return;
    _controller.selection = TextSelection(baseOffset: 0, extentOffset: _controller.text.length);
    _focus.requestFocus();
  }

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    return Scaffold(
      appBar: AppBar(
        title: const Text('MiniStock · Consulta'),
        actions: [IconButton(tooltip: 'Salir', icon: const Icon(Icons.logout), onPressed: widget.onSignOut)],
      ),
      body: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            TextField(
              controller: _controller,
              focusNode: _focus,
              autofocus: true,
              autocorrect: false,
              enableSuggestions: false,
              textInputAction: TextInputAction.search,
              style: numberStyle.copyWith(fontSize: 18),
              decoration: const InputDecoration(labelText: 'Código de barras, SKU o nombre', prefixIcon: Icon(Icons.search)),
              onSubmitted: _submit,
            ),
            const SizedBox(height: 12),
            Expanded(
              child: ListenableBuilder(
                listenable: Listenable.merge([widget.viewModel, widget.viewModel.search]),
                builder: (context, _) {
                  final vm = widget.viewModel;
                  final failure = vm.search.result is Error ? (vm.search.result as Error).error : null;
                  return Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      if (vm.search.running) const LinearProgressIndicator(),
                      if (failure != null)
                        Semantics(
                          liveRegion: true,
                          child: Padding(
                            padding: const EdgeInsets.only(bottom: 8),
                            child: Text(messageFor(failure), style: text.bodyMedium!.copyWith(color: AppColors.warn)),
                          ),
                        ),
                      Expanded(child: _results(vm, text)),
                    ],
                  );
                },
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _results(LookupViewModel vm, TextTheme text) {
    final searched = vm.searched;
    if (searched == null) return Center(child: Text('Escaneá o escribí un código y apretá Enter.', style: text.bodySmall));
    if (vm.products.isEmpty) return Center(child: Text('No encontramos productos para «$searched».', style: text.bodyMedium));
    return ListView.separated(
      itemCount: vm.products.length,
      separatorBuilder: (_, _) => const Divider(height: 1),
      itemBuilder: (_, i) => _ProductTile(product: vm.products[i]),
    );
  }
}

class _ProductTile extends StatelessWidget {
  const _ProductTile({required this.product});

  final Product product;

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 10),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(product.name, style: text.titleMedium),
                Text(product.sku, style: numberStyle.copyWith(fontSize: 13, color: AppColors.inkSoft)),
                const SizedBox(height: 4),
                _StockBadge(product: product),
              ],
            ),
          ),
          Text(product.priceLabel, style: numberStyle.copyWith(fontSize: 20, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}

/// Stock is never colour alone: the warning states have an icon and words.
class _StockBadge extends StatelessWidget {
  const _StockBadge({required this.product});

  final Product product;

  @override
  Widget build(BuildContext context) {
    final style = Theme.of(context).textTheme.bodyMedium!;
    Widget warning(IconData icon, String label) => Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Icon(icon, size: 18, color: AppColors.warn),
        const SizedBox(width: 4),
        Text(label, style: style.copyWith(color: AppColors.warn, fontWeight: FontWeight.w600)),
      ],
    );
    return switch (product.status) {
      StockStatus.soldOut => warning(Icons.block, 'Sin stock'),
      StockStatus.low => warning(Icons.warning_amber_rounded, 'Stock bajo · quedan ${product.stock}'),
      StockStatus.ok => Text('${product.stock} u. en stock', style: style.copyWith(color: AppColors.inkSoft)),
    };
  }
}
