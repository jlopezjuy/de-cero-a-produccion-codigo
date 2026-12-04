import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import 'data/repositories/auth_repository.dart';
import 'data/repositories/booking_repository.dart';
import 'data/repositories/catalog_repository.dart';
import 'data/repositories/company_repository.dart';
import 'ui/auth/auth_screen.dart';
import 'ui/auth/auth_viewmodel.dart';
import 'ui/booking/booking_screen.dart';
import 'ui/booking/booking_viewmodel.dart';
import 'ui/bookings/bookings_screen.dart';
import 'ui/bookings/bookings_viewmodel.dart';
import 'ui/core/messages.dart';
import 'ui/core/themes/theme.dart';
import 'ui/session/session_viewmodel.dart';
import 'ui/welcome/welcome_screen.dart';
import 'ui/welcome/welcome_viewmodel.dart';
import 'utils/company_clock.dart';

/// Expects [CompanyRepository], [AuthRepository], [CatalogRepository] and [BookingRepository] above it in the tree.
/// The whole app wears the brand of the company the customer chose.
class AgendaSaasApp extends StatelessWidget {
  const AgendaSaasApp({super.key, this.clock = DateTime.now});

  final DateTime Function() clock;

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider(
      create: (context) => SessionViewModel(auth: context.read<AuthRepository>(), companies: context.read<CompanyRepository>())..start(),
      child: Consumer<SessionViewModel>(
        builder: (context, session, _) => MaterialApp(
          title: 'AgendaSaaS',
          theme: buildTheme(session.company),
          locale: const Locale('es', 'AR'),
          supportedLocales: const [Locale('es', 'AR')],
          localizationsDelegates: GlobalMaterialLocalizations.delegates,
          home: _Gate(clock: clock),
        ),
      ),
    );
  }
}

/// Which screen to show: loading, retry, choose a company, sign in, or my bookings.
class _Gate extends StatefulWidget {
  const _Gate({required this.clock});

  final DateTime Function() clock;

  @override
  State<_Gate> createState() => _GateState();
}

class _GateState extends State<_Gate> {
  WelcomeViewModel? _welcome;
  AuthViewModel? _auth;
  BookingsViewModel? _bookings;
  bool _wasSignedIn = false;

  @override
  Widget build(BuildContext context) {
    final session = context.watch<SessionViewModel>();
    if (session.loading) return const Scaffold(body: Center(child: CircularProgressIndicator()));

    if (session.startError != null) {
      return Scaffold(
        body: Center(
          child: Padding(
            padding: const EdgeInsets.all(24),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(messageFor(session.startError!), textAlign: TextAlign.center),
                const SizedBox(height: 12),
                OutlinedButton(onPressed: session.start, child: const Text('Reintentar')),
              ],
            ),
          ),
        ),
      );
    }

    final company = session.company;
    if (company == null) {
      _auth = null;
      _bookings = null;
      return WelcomeScreen(viewModel: _welcome ??= WelcomeViewModel(companies: context.read<CompanyRepository>(), onFound: session.chooseCompany));
    }
    _welcome = null;

    if (!session.signedIn) {
      if (_wasSignedIn) {
        // The token went away while a pushed screen (the booking wizard) was open: show the sign-in, not that screen.
        WidgetsBinding.instance.addPostFrameCallback((_) {
          if (mounted) Navigator.of(context).popUntil((route) => route.isFirst);
        });
      }
      _wasSignedIn = false;
      _bookings = null;
      if (_auth == null || _auth!.slug != company.slug) {
        _auth = AuthViewModel(auth: context.read<AuthRepository>(), slug: company.slug, onSignedIn: session.signedInNow);
      }
      return AuthScreen(
        viewModel: _auth!,
        company: company,
        onChangeCompany: session.changeCompany,
        notice: session.expiredNotice ? 'Tu sesión venció. Ingresá de nuevo.' : null,
      );
    }
    _wasSignedIn = true;
    _auth = null;

    final clock = CompanyClock(company.timezone);
    final bookings = _bookings ??= BookingsViewModel(repository: context.read<BookingRepository>(), clock: widget.clock, onSessionExpired: session.expired)
      ..load.execute();
    return BookingsScreen(
      viewModel: bookings,
      company: company,
      clock: clock,
      onSignOut: session.signOut,
      onBook: () async {
        final booked = await Navigator.push<bool>(
          context,
          MaterialPageRoute(
            builder: (_) => BookingScreen(
              viewModel: BookingViewModel(
                catalog: context.read<CatalogRepository>(),
                bookings: context.read<BookingRepository>(),
                clock: widget.clock,
                onSessionExpired: session.expired,
              ),
            ),
          ),
        );
        if (booked == true) await bookings.load.execute();
      },
    );
  }
}
