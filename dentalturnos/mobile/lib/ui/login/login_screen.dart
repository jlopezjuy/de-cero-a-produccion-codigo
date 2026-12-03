import 'package:material_ui/material_ui.dart';

import '../../data/services/api_client.dart';
import '../../utils/result.dart';
import '../core/messages.dart';
import '../core/themes/theme.dart';
import 'login_viewmodel.dart';

class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key, required this.viewModel, this.notice});

  final LoginViewModel viewModel;

  /// Shown above the form, for example "Tu sesión venció".
  final String? notice;

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _form = GlobalKey<FormState>();
  final _username = TextEditingController();
  final _password = TextEditingController();

  @override
  void dispose() {
    _username.dispose();
    _password.dispose();
    super.dispose();
  }

  void _submit() {
    if (!_form.currentState!.validate()) return;
    widget.viewModel.login.execute((username: _username.text, password: _password.text));
  }

  String? _required(String? value) => (value == null || value.trim().isEmpty) ? 'Completá este dato' : null;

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
              child: Form(
                key: _form,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Text('DentalTurnos', style: text.headlineMedium),
                    const SizedBox(height: 4),
                    Text('Ingresá para ver y reservar tus turnos.', style: text.bodyMedium),
                    const SizedBox(height: 24),
                    if (widget.notice != null) ...[
                      Text(widget.notice!, style: text.bodyMedium!.copyWith(color: AppColors.terracottaInk)),
                      const SizedBox(height: 16),
                    ],
                    TextFormField(
                      controller: _username,
                      decoration: const InputDecoration(labelText: 'Usuario', border: OutlineInputBorder()),
                      autofillHints: const [AutofillHints.username],
                      textInputAction: TextInputAction.next,
                      autocorrect: false,
                      enableSuggestions: false,
                      smartDashesType: SmartDashesType.disabled,
                      smartQuotesType: SmartQuotesType.disabled,
                      validator: _required,
                    ),
                    const SizedBox(height: 16),
                    TextFormField(
                      controller: _password,
                      decoration: const InputDecoration(labelText: 'Contraseña', border: OutlineInputBorder()),
                      autofillHints: const [AutofillHints.password],
                      obscureText: true,
                      textInputAction: TextInputAction.done,
                      onFieldSubmitted: (_) => _submit(),
                      validator: _required,
                    ),
                    const SizedBox(height: 20),
                    ListenableBuilder(
                      listenable: widget.viewModel.login,
                      builder: (context, _) {
                        final login = widget.viewModel.login;
                        final error = login.result is Error ? (login.result as Error).error : null;
                        return Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            if (error != null) ...[
                              Semantics(
                                liveRegion: true,
                                child: Text(
                                  error is ApiException && error.kind == ApiErrorKind.unauthorized
                                      ? 'Usuario o contraseña incorrectos.'
                                      : messageFor(error),
                                  style: text.bodyMedium!.copyWith(color: AppColors.terracottaInk),
                                ),
                              ),
                              const SizedBox(height: 12),
                            ],
                            FilledButton(
                              onPressed: login.running ? null : _submit,
                              child: login.running
                                  ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2))
                                  : const Text('Ingresar'),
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
      ),
    );
  }
}
