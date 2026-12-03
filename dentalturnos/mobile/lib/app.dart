import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import 'data/repositories/appointment_repository.dart';
import 'data/repositories/auth_repository.dart';
import 'data/repositories/catalog_repository.dart';
import 'ui/appointments/view_models/my_appointments_viewmodel.dart';
import 'ui/appointments/widgets/my_appointments_screen.dart';
import 'ui/booking/booking_screen.dart';
import 'ui/booking/booking_viewmodel.dart';
import 'ui/core/themes/theme.dart';
import 'ui/login/login_screen.dart';
import 'ui/login/login_viewmodel.dart';
import 'ui/session/session_viewmodel.dart';

/// Expects [AuthRepository], [AppointmentRepository] and [CatalogRepository] above it in the tree.
class DentalTurnosApp extends StatelessWidget {
  const DentalTurnosApp({super.key, this.clock = DateTime.now});

  final DateTime Function() clock;

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider(
      create: (context) => SessionViewModel(auth: context.read<AuthRepository>())..start(),
      child: MaterialApp(
        title: 'DentalTurnos',
        theme: buildTheme(),
        locale: const Locale('es', 'AR'),
        supportedLocales: const [Locale('es', 'AR')],
        localizationsDelegates: GlobalMaterialLocalizations.delegates,
        home: _Gate(clock: clock),
      ),
    );
  }
}

/// Login when there is no session, the patient's appointments when there is.
class _Gate extends StatefulWidget {
  const _Gate({required this.clock});

  final DateTime Function() clock;

  @override
  State<_Gate> createState() => _GateState();
}

class _GateState extends State<_Gate> {
  MyAppointmentsViewModel? _appointments;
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
      _appointments = null;
      _login ??= LoginViewModel(auth: context.read<AuthRepository>(), onSignedIn: session.signedInNow);
      return LoginScreen(viewModel: _login!, notice: expired ? 'Tu sesión venció. Ingresá de nuevo.' : null);
    }

    _login = null;
    final vm = _appointments ??= MyAppointmentsViewModel(
      repository: context.read<AppointmentRepository>(),
      clock: widget.clock,
      onSessionExpired: session.expired,
    );
    return MyAppointmentsScreen(
      viewModel: vm,
      onSignOut: session.signOut,
      onBook: () async {
        final booked = await Navigator.push<bool>(
          context,
          MaterialPageRoute(
            builder: (_) => BookingScreen(
              viewModel: BookingViewModel(
                catalog: context.read<CatalogRepository>(),
                appointments: context.read<AppointmentRepository>(),
                clock: widget.clock,
                onSessionExpired: session.expired,
              ),
            ),
          ),
        );
        if (booked == true) await vm.refresh();
      },
    );
  }
}
