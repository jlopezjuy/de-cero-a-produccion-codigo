import { describe, expect, it } from 'vitest';
import { ProductDto } from '../api/models';
import { CartLine, addProduct, formatMoney, removeLine, setQuantity, shortages, toCents, toCheckoutRequest, totalCents } from './cart';

const product = (overrides: Partial<ProductDto> = {}): ProductDto => ({
  id: 1,
  sku: 'PEN-1',
  name: 'Pen',
  salePrice: 2.5,
  costPrice: 1,
  stock: 10,
  minStock: 5,
  active: true,
  category: { id: 1, name: 'Stationery' },
  ...overrides,
});

describe('cart', () => {
  it('starts a line at quantity 1 with the price in cents', () => {
    const lines = addProduct([], product());

    expect(lines).toEqual([{ productId: 1, sku: 'PEN-1', name: 'Pen', unitPriceCents: 250, quantity: 1, available: 10 }]);
  });

  it('adding the same product again raises its quantity instead of adding a second line', () => {
    const lines = addProduct(addProduct([], product()), product());

    expect(lines).toHaveLength(1);
    expect(lines[0].quantity).toBe(2);
  });

  it('never changes the lines it receives', () => {
    const before: readonly CartLine[] = addProduct([], product());
    const frozen = JSON.stringify(before);

    addProduct(before, product());
    setQuantity(before, 1, 5);
    removeLine(before, 1);

    expect(JSON.stringify(before)).toBe(frozen);
  });

  it('converts prices to cents without floating point drift', () => {
    expect(toCents(0.1)).toBe(10);
    expect(toCents(19.99)).toBe(1999);
    expect(toCents(1.005)).toBe(101);
  });

  it('adds the total in cents: 3 × 0.10 + 1 × 0.20 is exactly 0.50', () => {
    let lines = addProduct([], product({ id: 1, salePrice: 0.1 }));
    lines = setQuantity(lines, 1, 3);
    lines = addProduct(lines, product({ id: 2, sku: 'B', salePrice: 0.2 }));

    expect(totalCents(lines)).toBe(50);
  });

  it('a quantity below 1 removes the line', () => {
    const lines = setQuantity(addProduct([], product()), 1, 0);

    expect(lines).toEqual([]);
  });

  it('a quantity that is not a whole number is rounded down, and never below the line removal rule', () => {
    expect(setQuantity(addProduct([], product()), 1, 2.9)[0].quantity).toBe(2);
    expect(setQuantity(addProduct([], product()), 1, Number.NaN)).toEqual([]);
  });

  it('removes only the line asked for', () => {
    const lines = removeLine(addProduct(addProduct([], product({ id: 1 })), product({ id: 2, sku: 'B' })), 1);

    expect(lines.map(l => l.productId)).toEqual([2]);
  });

  it('flags the lines that ask for more than the stock the counter saw', () => {
    let lines = addProduct([], product({ id: 1, stock: 2 }));
    lines = setQuantity(lines, 1, 3);
    lines = addProduct(lines, product({ id: 2, sku: 'B', stock: 5 }));

    expect(shortages(lines).map(l => l.productId)).toEqual([1]);
  });

  it('builds the checkout request: only product ids and quantities, plus the payment method', () => {
    const lines = setQuantity(addProduct(addProduct([], product({ id: 1 })), product({ id: 2, sku: 'B' })), 2, 4);

    expect(toCheckoutRequest(lines, 'DEBIT_CARD')).toEqual({
      paymentMethod: 'DEBIT_CARD',
      items: [
        { productId: 1, quantity: 1 },
        { productId: 2, quantity: 4 },
      ],
    });
  });

  it('formats money with two decimals and the local convention', () => {
    expect(formatMoney(1750).replace(/\s/g, ' ')).toContain('17,50');
    expect(formatMoney(0).replace(/\s/g, ' ')).toContain('0,00');
  });
});
