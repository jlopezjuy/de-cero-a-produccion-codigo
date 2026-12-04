import 'package:flutter/foundation.dart';

import '../../data/repositories/company_repository.dart';
import '../../domain/models/company.dart';
import '../../utils/command.dart';
import '../../utils/result.dart';

class WelcomeViewModel extends ChangeNotifier {
  WelcomeViewModel({required this._companies, required this._onFound}) {
    lookup = Command1(_lookup);
  }

  final CompanyRepository _companies;
  final Future<void> Function(Company) _onFound;

  late final Command1<Company, String> lookup;

  Future<Result<Company>> _lookup(String code) async {
    final result = await _companies.bySlug(code.trim().toLowerCase());
    if (result is Ok<Company>) await _onFound(result.value);
    return result;
  }
}
