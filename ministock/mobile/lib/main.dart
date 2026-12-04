import 'package:material_ui/material_ui.dart';
import 'package:provider/provider.dart';

import 'app.dart';
import 'data/repositories/auth_repository.dart';
import 'data/repositories/product_repository.dart';
import 'data/services/api_client.dart';
import 'data/services/token_store.dart';

/// `flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080` on the Android emulator.
/// The iOS simulator reaches the Mac at localhost.
const _baseUrl = String.fromEnvironment('API_BASE_URL', defaultValue: 'http://localhost:8080');

void main() {
  WidgetsFlutterBinding.ensureInitialized();

  final tokens = SecureTokenStore();
  final api = ApiClient(baseUrl: Uri.parse(_baseUrl), tokens: tokens);

  runApp(
    MultiProvider(
      providers: [
        Provider<AuthRepository>(create: (_) => AuthRepositoryRemote(api: api, tokens: tokens)),
        Provider<ProductRepository>(create: (_) => ProductRepositoryRemote(api)),
      ],
      child: const MiniStockApp(),
    ),
  );
}
