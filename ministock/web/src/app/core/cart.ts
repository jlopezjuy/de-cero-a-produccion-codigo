import { CheckoutRequest, ProductDto } from '../api/models';

export type PaymentMethod = CheckoutRequest['paymentMethod'];

/** One line of the sale in progress. Money is kept in integer cents so that sums are exact. */
export interface CartLine {
  readonly productId: number;
  readonly sku: string;
  readonly name: string;
  readonly unitPriceCents: number;
  readonly quantity: number;
  /** The stock the counter saw when the product was added. The server has the final word. */
  readonly available: number;
}

/** 1.005 is stored as 1.00499999…, so the exponent trick rounds what the cashier sees, not what the float holds. */
export const toCents = (price: number): number => Math.round(Number(`${price}e2`));

export const addProduct = (lines: readonly CartLine[], product: ProductDto): CartLine[] => {
  const id = product.id!;
  if (lines.some(line => line.productId === id)) {
    return lines.map(line => (line.productId === id ? { ...line, quantity: line.quantity + 1 } : line));
  }
  return [
    ...lines,
    { productId: id, sku: product.sku, name: product.name, unitPriceCents: toCents(product.salePrice), quantity: 1, available: product.stock },
  ];
};

/** A quantity below 1 (or not a number) removes the line; a fraction is rounded down. */
export const setQuantity = (lines: readonly CartLine[], productId: number, quantity: number): CartLine[] => {
  const whole = Math.floor(quantity);
  if (!(whole >= 1)) return removeLine(lines, productId);
  return lines.map(line => (line.productId === productId ? { ...line, quantity: whole } : line));
};

export const removeLine = (lines: readonly CartLine[], productId: number): CartLine[] => lines.filter(line => line.productId !== productId);

export const totalCents = (lines: readonly CartLine[]): number => lines.reduce((sum, line) => sum + line.unitPriceCents * line.quantity, 0);

export const shortages = (lines: readonly CartLine[]): CartLine[] => lines.filter(line => line.quantity > line.available);

/** The server prices the sale from its own catalogue (RF7): the request carries ids and quantities, never prices. */
export const toCheckoutRequest = (lines: readonly CartLine[], paymentMethod: PaymentMethod): CheckoutRequest => ({
  paymentMethod,
  items: lines.map(line => ({ productId: line.productId, quantity: line.quantity })),
});

const money = new Intl.NumberFormat('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

export const formatMoney = (cents: number): string => `$ ${money.format(cents / 100)}`;
