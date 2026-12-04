import 'package:material_ui/material_ui.dart';

import '../../data/services/api_client.dart';
import '../../domain/models/company.dart';
import '../../utils/command.dart';
import '../../utils/result.dart';
import '../core/messages.dart';
import '../core/themes/theme.dart';
import 'auth_viewmodel.dart';

/// Sign in or create an account in the chosen company. The screen already wears the brand of that company.
class AuthScreen extends StatefulWidget {
  const AuthScreen({super.key, required this.viewModel, required this.company, required this.onChangeCompany, this.notice});

  final AuthViewModel viewModel;
  final Company company;
  final VoidCallback onChangeCompany;

  /// Shown above the form, for example "Tu sesión venció".
  final String? notice;

  @override
  State<AuthScreen> createState() => _AuthScreenState();
}

class _AuthScreenState extends State<AuthScreen> {
  final _form = GlobalKey<FormState>();
  final _fullName = TextEditingController();
  final _email = TextEditingController();
  final _phone = TextEditingController();
  final _username = TextEditingController();
  final _password = TextEditingController();
  bool _creating = false;

  @override
  void dispose() {
    for (final c in [_fullName, _email, _phone, _username, _password]) {
      c.dispose();
    }
    super.dispose();
  }

  void _submit() {
    if (!_form.currentState!.validate()) return;
    if (_creating) {
      widget.viewModel.signUp.execute((
        fullName: _fullName.text.trim(),
        email: _email.text.trim(),
        login: _username.text.trim(),
        password: _password.text,
        phone: _phone.text.trim(),
      ));
    } else {
      widget.viewModel.login.execute((username: _username.text, password: _password.text));
    }
  }

  String? _required(String? value) => (value == null || value.trim().isEmpty) ? 'Completá este dato' : null;

  String? _emailRule(String? value) {
    final missing = _required(value);
    if (missing != null) return missing;
    return value!.contains('@') ? null : 'Escribí un email válido';
  }

  String? _passwordRule(String? value) {
    final missing = _required(value);
    if (missing != null || !_creating) return missing;
    return value!.length >= 4 ? null : 'Mínimo 4 caracteres';
  }

  String _messageFor(Object error) {
    if (error is ApiException && error.kind == ApiErrorKind.unauthorized) return 'Usuario o contraseña incorrectos.';
    return messageFor(error);
  }

  Widget _field(TextEditingController controller, String label, {String? Function(String?)? validator, bool obscure = false, TextInputType? keyboard, List<String>? hints, bool last = false}) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: TextFormField(
        controller: controller,
        decoration: InputDecoration(labelText: label),
        keyboardType: keyboard,
        autofillHints: hints,
        obscureText: obscure,
        textInputAction: last ? TextInputAction.done : TextInputAction.next,
        onFieldSubmitted: last ? (_) => _submit() : null,
        autocorrect: false,
        enableSuggestions: false,
        smartDashesType: SmartDashesType.disabled,
        smartQuotesType: SmartQuotesType.disabled,
        validator: validator,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final text = Theme.of(context).textTheme;
    final command = _creating ? widget.viewModel.signUp : widget.viewModel.login;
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
                    Text(widget.company.name, style: text.headlineMedium),
                    const SizedBox(height: 4),
                    Text(_creating ? 'Creá tu cuenta para reservar.' : 'Ingresá para ver y reservar tus turnos.', style: text.bodyMedium),
                    const SizedBox(height: 20),
                    if (widget.notice != null) ...[
                      Text(widget.notice!, style: text.bodyMedium!.copyWith(color: AppColors.danger)),
                      const SizedBox(height: 16),
                    ],
                    if (_creating) ...[
                      _field(_fullName, 'Nombre y apellido', validator: _required, hints: const [AutofillHints.name]),
                      _field(_email, 'Email', validator: _emailRule, keyboard: TextInputType.emailAddress, hints: const [AutofillHints.email]),
                      _field(_phone, 'Teléfono (opcional)', keyboard: TextInputType.phone, hints: const [AutofillHints.telephoneNumber]),
                    ],
                    _field(_username, 'Usuario', validator: _required, hints: const [AutofillHints.username]),
                    _field(_password, 'Contraseña', validator: _passwordRule, obscure: true, hints: const [AutofillHints.password], last: true),
                    ListenableBuilder(
                      listenable: command,
                      builder: (context, _) {
                        final Command<void> active = command;
                        final error = active.result is Error ? (active.result as Error).error : null;
                        return Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            if (error != null) ...[
                              Semantics(liveRegion: true, child: Text(_messageFor(error), style: text.bodyMedium!.copyWith(color: AppColors.danger))),
                              const SizedBox(height: 12),
                            ],
                            FilledButton(
                              onPressed: active.running ? null : _submit,
                              child: active.running
                                  ? const SizedBox(height: 20, width: 20, child: CircularProgressIndicator(strokeWidth: 2))
                                  : Text(_creating ? 'Crear cuenta' : 'Ingresar'),
                            ),
                          ],
                        );
                      },
                    ),
                    const SizedBox(height: 8),
                    TextButton(
                      onPressed: () => setState(() => _creating = !_creating),
                      child: Text(_creating ? 'Ya tengo cuenta' : 'Crear cuenta'),
                    ),
                    TextButton(onPressed: widget.onChangeCompany, child: const Text('Cambiar de negocio')),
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
