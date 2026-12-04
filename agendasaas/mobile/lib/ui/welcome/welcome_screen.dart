import 'package:material_ui/material_ui.dart';

import '../../data/services/api_client.dart';
import '../../utils/result.dart';
import '../core/messages.dart';
import '../core/themes/theme.dart';
import 'welcome_viewmodel.dart';

/// First screen when no company is chosen: the code that identifies the business (its slug).
class WelcomeScreen extends StatefulWidget {
  const WelcomeScreen({super.key, required this.viewModel});

  final WelcomeViewModel viewModel;

  @override
  State<WelcomeScreen> createState() => _WelcomeScreenState();
}

class _WelcomeScreenState extends State<WelcomeScreen> {
  final _code = TextEditingController();

  @override
  void dispose() {
    _code.dispose();
    super.dispose();
  }

  void _submit() {
    if (_code.text.trim().isEmpty) return;
    widget.viewModel.lookup.execute(_code.text);
  }

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Text('AgendaSaaS', style: text.headlineMedium),
                  const SizedBox(height: 4),
                  Text('Reservá tu turno en tu negocio.', style: text.bodyMedium),
                  const SizedBox(height: 24),
                  TextFormField(
                    controller: _code,
                    decoration: const InputDecoration(labelText: 'Código del negocio', helperText: 'Te lo da tu negocio. Por ejemplo: barberia-norte'),
                    autocorrect: false,
                    enableSuggestions: false,
                    // iOS smart punctuation rewrites quotes and dashes while typing, which would corrupt the slug and fail the lookup.
                    smartDashesType: SmartDashesType.disabled,
                    smartQuotesType: SmartQuotesType.disabled,
                    textInputAction: TextInputAction.done,
                    onFieldSubmitted: (_) => _submit(),
                  ),
                  const SizedBox(height: 20),
                  ListenableBuilder(
                    listenable: widget.viewModel.lookup,
                    builder: (context, _) {
                      final lookup = widget.viewModel.lookup;
                      final error = lookup.result is Error ? (lookup.result as Error).error : null;
                      return Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          if (error != null) ...[
                            Semantics(
                              liveRegion: true,
                              child: Text(
                                error is ApiException && error.kind == ApiErrorKind.notFound
                                    ? 'No encontramos ese negocio. Revisá el código.'
                                    : messageFor(error),
                                style: text.bodyMedium!.copyWith(color: AppColors.danger),
                              ),
                            ),
                            const SizedBox(height: 12),
                          ],
                          FilledButton(
                            onPressed: lookup.running ? null : _submit,
                            child: lookup.running
                                ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2))
                                : const Text('Continuar'),
                          ),
                        ],
                      );
                    },
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}
