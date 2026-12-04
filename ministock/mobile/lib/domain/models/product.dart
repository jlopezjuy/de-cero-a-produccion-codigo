import 'package:intl/intl.dart';

enum StockStatus { ok, low, soldOut }

/// What the seller needs to answer a customer: what it is, what it costs, how many are left.
class Product {
  const Product({required this.id, required this.sku, required this.name, required this.salePrice, required this.stock, required this.minStock, this.barcode});

  factory Product.fromJson(Map<String, Object?> json) => Product(
    id: json['id'] as int,
    sku: json['sku'] as String,
    barcode: json['barcode'] as String?,
    name: json['name'] as String,
    salePrice: (json['salePrice'] as num).toDouble(),
    stock: json['stock'] as int,
    minStock: json['minStock'] as int,
  );

  final int id;
  final String sku;
  final String? barcode;
  final String name;
  final double salePrice;
  final int stock;
  final int minStock;

  /// Low means strictly below the minimum, as in the backend's low-stock report. Zero is sold out, not "low".
  StockStatus get status => stock <= 0 ? StockStatus.soldOut : (stock < minStock ? StockStatus.low : StockStatus.ok);

  static final _money = NumberFormat('#,##0.00', 'es_AR');

  /// 1.005 is stored as 1.00499999…: the exponent trick rounds what the cashier sees, not what the float holds.
  String get priceLabel => '\$ ${_money.format(double.parse('${salePrice}e2').round() / 100)}';
}
