import 'package:intl/date_symbol_data_local.dart';
import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';
import 'package:timezone/data/latest.dart' as tzdata;

import 'app.dart';
import 'data/repositories/auth_repository.dart';
import 'data/repositories/booking_repository.dart';
import 'data/repositories/catalog_repository.dart';
import 'data/repositories/company_repository.dart';
import 'data/services/api_client.dart';
import 'data/services/token_store.dart';

/// `flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080` on the Android emulator.
/// The iOS simulator reaches the Mac at localhost.
const _baseUrl = String.fromEnvironment('API_BASE_URL', defaultValue: 'http://localhost:8080');

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await initializeDateFormatting('es');
  tzdata.initializeTimeZones();

  final tokens = SecureTokenStore();
  final api = ApiClient(baseUrl: Uri.parse(_baseUrl), tokens: tokens);

  runApp(
    MultiProvider(
      providers: [
        Provider<CompanyRepository>(create: (_) => CompanyRepositoryRemote(api: api, store: SecureCompanyStore())),
        Provider<AuthRepository>(create: (_) => AuthRepositoryRemote(api: api, tokens: tokens)),
        Provider<CatalogRepository>(create: (_) => CatalogRepositoryRemote(api)),
        Provider<BookingRepository>(create: (_) => BookingRepositoryRemote(api)),
      ],
      child: const AgendaSaasApp(),
    ),
  );
}
