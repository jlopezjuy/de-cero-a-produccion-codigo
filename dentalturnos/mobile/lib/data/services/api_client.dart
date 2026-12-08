import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'token_store.dart';

/// What went wrong, in the terms the UI cares about.
enum ApiErrorKind {
  unauthorized,
  slotTaken,
  slotNotAvailable,
  cancellationTooLate,
  rejected,
  server,
  unreachable,
}

class ApiException implements Exception {
  const ApiException(this.kind, {this.status, this.code});

  final ApiErrorKind kind;
  final int? status;

  /// The API's machine-readable message, for example `error.cancellationtoolate`.
  final String? code;

  @override
  String toString() => 'ApiException($kind, status: $status, code: $code)';
}

/// Stateless HTTP wrapper: base URL, bearer token, JSON in and out, and the mapping of
/// error responses to [ApiException]. It knows nothing about appointments.
class ApiClient {
  ApiClient({required this.baseUrl, required this.tokens, http.Client? httpClient, this.timeout = const Duration(seconds: 15)})
    : _http = httpClient ?? http.Client();

  /// How long to wait for a complete answer. Giving up does not undo a request the server already received.
  final Duration timeout;

  final Uri baseUrl;
  final TokenStore tokens;
  final http.Client _http;

  Future<Object?> get(String path, {Map<String, String>? query}) => _send('GET', path, query: query);

  Future<Object?> post(String path, Object? body) => _send('POST', path, body: body);

  Future<Object?> _send(String method, String path, {Map<String, String>? query, Object? body}) async {
    final uri = baseUrl.replace(path: path, queryParameters: query);
    final request = http.Request(method, uri)..headers['Accept'] = 'application/json';
    final token = await tokens.read();
    if (token != null) request.headers['Authorization'] = 'Bearer $token';
    if (body != null) {
      request.headers['Content-Type'] = 'application/json';
      request.body = jsonEncode(body);
    }

    final http.Response response;
    try {
      response = await _http.send(request).then(http.Response.fromStream).timeout(timeout);
    } on http.ClientException {
      throw const ApiException(ApiErrorKind.unreachable);
    } on TimeoutException {
      throw const ApiException(ApiErrorKind.unreachable);
    }

    if (response.statusCode >= 200 && response.statusCode < 300) {
      return response.bodyBytes.isEmpty ? null : jsonDecode(utf8.decode(response.bodyBytes));
    }
    throw await _failure(response);
  }

  Future<ApiException> _failure(http.Response response) async {
    final status = response.statusCode;
    final code = _messageOf(response);
    if (status == 401) {
      await tokens.clear();
      return ApiException(ApiErrorKind.unauthorized, status: status, code: code);
    }
    final kind = switch ((status, code)) {
      (409, _) => ApiErrorKind.slotTaken,
      (_, 'error.cancellationtoolate') => ApiErrorKind.cancellationTooLate,
      (_, 'error.slotnotavailable') => ApiErrorKind.slotNotAvailable,
      _ when status >= 500 => ApiErrorKind.server,
      _ => ApiErrorKind.rejected,
    };
    return ApiException(kind, status: status, code: code);
  }

  String? _messageOf(http.Response response) {
    try {
      final body = jsonDecode(utf8.decode(response.bodyBytes));
      return body is Map ? body['message'] as String? : null;
    } on FormatException {
      return null;
    }
  }
}
