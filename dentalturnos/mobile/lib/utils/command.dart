import 'package:flutter/foundation.dart';

import 'result.dart';

/// Wraps an async action and exposes running/error state to the UI (Command pattern from the Flutter guide).
abstract class Command<T> extends ChangeNotifier {
  bool _running = false;
  Result<T>? _result;

  bool get running => _running;
  bool get error => _result is Error;
  bool get completed => _result is Ok;
  Result<T>? get result => _result;

  void clearResult() {
    _result = null;
    notifyListeners();
  }

  Future<void> _execute(Future<Result<T>> Function() action) async {
    if (_running) return;
    _running = true;
    _result = null;
    notifyListeners();
    try {
      _result = await action();
    } catch (e, stackTrace) {
      // A response the app could not understand must not leave the screen silent. Casting a missing JSON field
      // throws a TypeError, which is not an Exception, so everything is caught here and logged.
      debugPrint('Command failed: $e\n$stackTrace');
      _result = Result.error(e is Exception ? e : Exception('Unexpected failure: $e'));
    } finally {
      _running = false;
      notifyListeners();
    }
  }
}

class Command0<T> extends Command<T> {
  Command0(this._action);
  final Future<Result<T>> Function() _action;

  Future<void> execute() => _execute(_action);
}

class Command1<T, A> extends Command<T> {
  Command1(this._action);
  final Future<Result<T>> Function(A) _action;

  Future<void> execute(A argument) => _execute(() => _action(argument));
}
