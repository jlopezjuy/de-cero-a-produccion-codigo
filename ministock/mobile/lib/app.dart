import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import 'data/repositories/auth_repository.dart';
import 'data/repositories/product_repository.dart';
import 'ui/core/themes/theme.dart';
import 'ui/login/login_screen.dart';
import 'ui/login/login_viewmodel.dart';
import 'ui/lookup/lookup_screen.dart';
import 'ui/lookup/lookup_viewmodel.dart';
import 'ui/session/session_viewmodel.dart';

/// Expects [AuthRepository] and [ProductRepository] above it in the tree.
class MiniStockApp extends StatelessWidget {
  const MiniStockApp({super.key});

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider(
      create: (context) => SessionViewModel(auth: context.read<AuthRepository>())..start(),
      child: MaterialApp(
        title: 'MiniStock',
        theme: buildTheme(),
        locale: const Locale('es', 'AR'),
        supportedLocales: const [Locale('es', 'AR')],
        localizationsDelegates: GlobalMaterialLocalizations.delegates,
        home: const _Gate(),
      ),
    );
  }
}

/// Login when there is no session, the product lookup when there is.
class _Gate extends StatefulWidget {
  const _Gate();

  @override
  State<_Gate> createState() => _GateState();
}

class _GateState extends State<_Gate> {
  LookupViewModel? _lookup;
  LoginViewModel? _login;
  bool? _wasSignedIn;

  @override
  Widget build(BuildContext context) {
    final session = context.watch<SessionViewModel>();
    final signedIn = session.signedIn;
    if (signedIn == null) return const Scaffold(body: Center(child: CircularProgressIndicator()));

    final expired = _wasSignedIn == true && !signedIn;
    _wasSignedIn = signedIn;

    if (!signedIn) {
      _lookup = null;
      _login ??= LoginViewModel(auth: context.read<AuthRepository>(), onSignedIn: session.signedInNow);
      return LoginScreen(viewModel: _login!, notice: expired ? 'Tu sesión venció. Ingresá de nuevo.' : null);
    }

    _login = null;
    final vm = _lookup ??= LookupViewModel(repository: context.read<ProductRepository>(), onSessionExpired: session.expired);
    return LookupScreen(viewModel: vm, onSignOut: session.signOut);
  }
}
