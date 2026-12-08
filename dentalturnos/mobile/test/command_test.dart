import 'package:dentalturnos_mobile/utils/command.dart';
import 'package:dentalturnos_mobile/utils/result.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('an exception thrown by the action becomes an error result instead of escaping', () async {
    final command = Command0<void>(() async => throw const FormatException('unexpected response'));

    await command.execute();

    expect(command.running, isFalse);
    expect(command.error, isTrue);
    expect(((command.result as Error).error), isA<FormatException>());
  });

  test('a response with a missing field becomes an error result too', () async {
    // Casting a null JSON field throws a TypeError, which is a Dart Error and not an Exception.
    final command = Command0<String>(() async => Result.ok(<String, Object?>{'name': null}['name'] as String));

    await command.execute();

    expect(command.running, isFalse);
    expect(command.error, isTrue);
    expect(command.completed, isFalse);
  });

  test('a second call while one is running is ignored', () async {
    var calls = 0;
    final command = Command0<void>(() async {
      calls++;
      await Future<void>.delayed(const Duration(milliseconds: 10));
      return const Result.ok(null);
    });

    await Future.wait([command.execute(), command.execute()]);

    expect(calls, 1);
  });
}
