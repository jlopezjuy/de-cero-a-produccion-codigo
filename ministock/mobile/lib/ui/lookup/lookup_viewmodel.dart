import 'package:flutter/foundation.dart';

import '../../data/repositories/product_repository.dart';
import '../../data/services/api_client.dart';
import '../../domain/models/product.dart';
import '../../utils/command.dart';
import '../../utils/result.dart';

class LookupViewModel extends ChangeNotifier {
  LookupViewModel({required this._repository, required this._onSessionExpired}) {
    search = Command1(_search);
  }

  final ProductRepository _repository;
  final VoidCallback _onSessionExpired;

  late final Command1<void, String> search;

  List<Product> _products = const [];
  String? _searched;

  List<Product> get products => _products;

  /// The term the products on screen answer, or null before the first search.
  String? get searched => _searched;

  Future<Result<void>> _search(String raw) async {
    final term = raw.trim();
    if (term.isEmpty) return const Result.ok(null);
    final result = await _repository.search(term);
    switch (result) {
      case Ok(:final value):
        _products = value;
        _searched = term;
        notifyListeners();
      case Error(:final error):
        // What was on screen stays: a failed search must not erase the last good answer.
        if (error is ApiException && error.kind == ApiErrorKind.unauthorized) _onSessionExpired();
    }
    return result;
  }
}
