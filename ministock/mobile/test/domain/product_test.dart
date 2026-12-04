import 'package:flutter_test/flutter_test.dart';
import 'package:ministock_mobile/domain/models/product.dart';

import '../testing/fakes.dart';

void main() {
  test('no stock is sold out, whatever the minimum is', () {
    expect(product(stock: 0, minStock: 5).status, StockStatus.soldOut);
    expect(product(stock: 0, minStock: 0).status, StockStatus.soldOut);
  });

  test('low stock is strictly below the minimum, as the backend report says', () {
    expect(product(stock: 4, minStock: 5).status, StockStatus.low);
    expect(product(stock: 5, minStock: 5).status, StockStatus.ok);
    expect(product(stock: 50, minStock: 5).status, StockStatus.ok);
  });

  test('is built from the API JSON, with the optional barcode', () {
    final p = Product.fromJson({'id': 7, 'sku': 'REG-1', 'name': 'Regla', 'salePrice': 10, 'stock': 3, 'minStock': 5, 'active': true});

    expect((p.id, p.sku, p.barcode, p.salePrice, p.stock), (7, 'REG-1', null, 10.0, 3));
  });

  test('prices are shown with two decimals and the local convention, rounding what the cashier would see', () {
    expect(product(price: 2.5).priceLabel, r'$ 2,50');
    expect(product(price: 1.005).priceLabel, r'$ 1,01');
    expect(product(price: 1234.5).priceLabel, r'$ 1.234,50');
  });
}
