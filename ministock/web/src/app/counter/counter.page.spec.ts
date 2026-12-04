import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { provideApiConfiguration } from '../api/api-configuration';
import { ProductDto } from '../api/models';
import { CounterPage } from './counter.page';

const product = (overrides: Partial<ProductDto> = {}): ProductDto => ({
  id: 1,
  sku: 'PEN-1',
  barcode: '7791234567890',
  name: 'Blue pen',
  salePrice: 2.5,
  costPrice: 1,
  stock: 10,
  minStock: 5,
  active: true,
  category: { id: 1, name: 'Stationery' },
  ...overrides,
});

describe('CounterPage', () => {
  let fixture: ComponentFixture<CounterPage>;
  let http: HttpTestingController;

  const el = () => fixture.nativeElement as HTMLElement;
  const q = <T extends Element>(selector: string) => el().querySelector<T>(selector);
  const settle = async () => {
    await new Promise(resolve => setTimeout(resolve, 0));
    fixture.detectChanges();
  };
  const searchBox = () => q<HTMLInputElement>('input[name=search]')!;

  async function search(term: string) {
    searchBox().value = term;
    searchBox().dispatchEvent(new Event('input'));
    q<HTMLFormElement>('form[data-testid=search-form]')!.dispatchEvent(new Event('submit'));
    await settle();
  }

  /** Answers the three product queries a search sends: exact barcode, exact SKU, and name contains. */
  async function answerSearch(found: { barcode?: ProductDto[]; sku?: ProductDto[]; name?: ProductDto[] }) {
    const requests: TestRequest[] = http.match(r => r.url === '/api/products');
    expect(requests).toHaveLength(3);
    for (const request of requests) {
      const params = request.request.params;
      if (params.has('barcode.equals')) request.flush(found.barcode ?? []);
      else if (params.has('sku.equals')) request.flush(found.sku ?? []);
      else if (params.has('name.contains')) request.flush(found.name ?? []);
      else throw new Error('Unexpected product query: ' + request.request.urlWithParams);
    }
    await settle();
  }

  const cartRows = () => Array.from(el().querySelectorAll<HTMLElement>('[data-testid=cart] [data-line]'));
  const total = () => q('[data-testid=total]')!.textContent!.replace(/\s/g, ' ');
  const chargeButton = () => q<HTMLButtonElement>('button[data-testid=charge]')!;

  async function addByText(found: ProductDto[]) {
    await search('pen');
    await answerSearch({ name: found });
    q<HTMLButtonElement>('[data-testid=results] button[data-add]')!.click();
    await settle();
  }

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideApiConfiguration(''), provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(CounterPage);
    document.body.appendChild(fixture.nativeElement); // focus only works on elements that are in the document
    fixture.detectChanges();
    await settle();
  });

  afterEach(() => fixture.nativeElement.remove());

  it('puts the cursor in the search box as soon as it opens, ready for a barcode reader', () => {
    expect(document.activeElement).toBe(searchBox());
  });

  it('has a labelled search box and a labelled payment method', () => {
    expect(searchBox().getAttribute('aria-label') ?? q('label[for=search]')?.textContent).toBeTruthy();
    expect(q('label[for=payment]')).not.toBeNull();
  });

  it('adds a scanned product straight to the cart, empties the box and keeps the cursor there', async () => {
    await search('7791234567890');
    await answerSearch({ barcode: [product()] });

    expect(cartRows()).toHaveLength(1);
    expect(cartRows()[0].textContent).toContain('Blue pen');
    expect(searchBox().value).toBe('');
    expect(document.activeElement).toBe(searchBox());
  });

  it('adds a scanned SKU the same way', async () => {
    await search('PEN-1');
    await answerSearch({ sku: [product()] });

    expect(cartRows()).toHaveLength(1);
  });

  it('lists the products that match a name instead of adding any of them', async () => {
    await search('pen');
    await answerSearch({ name: [product(), product({ id: 2, sku: 'PEN-2', barcode: undefined, name: 'Red pen' })] });

    expect(cartRows()).toHaveLength(0);
    expect(el().querySelectorAll('[data-testid=results] li')).toHaveLength(2);
  });

  it('says so when nothing matches', async () => {
    await search('zzz');
    await answerSearch({});

    expect(q('[data-testid=no-results]')?.textContent).toContain('zzz');
  });

  it('puts a listed product in the cart, and a second tap raises its quantity', async () => {
    await addByText([product()]);
    q<HTMLButtonElement>('[data-testid=results] button[data-add]')!.click();
    await settle();

    expect(cartRows()).toHaveLength(1);
    expect(cartRows()[0].querySelector<HTMLInputElement>('input[name=quantity]')!.value).toBe('2');
    expect(total()).toContain('5,00');
  });

  it('does not offer to add a product with no stock, and says it is sold out', async () => {
    await search('pen');
    await answerSearch({ name: [product({ stock: 0 })] });

    expect(q<HTMLButtonElement>('[data-testid=results] button[data-add]')!.disabled).toBe(true);
    expect(q('[data-testid=results]')!.textContent).toContain('Sin stock');
  });

  it('warns about low stock with words, not only colour', async () => {
    await search('pen');
    await answerSearch({ name: [product({ stock: 3, minStock: 5 })] });

    expect(q('[data-testid=results]')!.textContent).toContain('Stock bajo');
  });

  it('shows the total and updates it when the quantity changes', async () => {
    await addByText([product()]);
    const quantity = cartRows()[0].querySelector<HTMLInputElement>('input[name=quantity]')!;
    quantity.value = '4';
    quantity.dispatchEvent(new Event('input'));
    await settle();

    expect(total()).toContain('10,00');
  });

  it('removes a line', async () => {
    await addByText([product()]);
    cartRows()[0].querySelector<HTMLButtonElement>('button[data-remove]')!.click();
    await settle();

    expect(cartRows()).toHaveLength(0);
  });

  it('cannot charge an empty cart', () => {
    expect(chargeButton().disabled).toBe(true);
  });

  it('blocks the charge and says how much there is when a line asks for more than the stock', async () => {
    await addByText([product({ stock: 2 })]);
    const quantity = cartRows()[0].querySelector<HTMLInputElement>('input[name=quantity]')!;
    quantity.value = '3';
    quantity.dispatchEvent(new Event('input'));
    await settle();

    expect(chargeButton().disabled).toBe(true);
    expect(cartRows()[0].textContent).toContain('Solo hay 2');
  });

  it('charges with the chosen payment method, confirms the total, empties the cart and returns the cursor', async () => {
    await addByText([product()]);
    const payment = q<HTMLSelectElement>('select[name=payment]')!;
    payment.value = 'DEBIT_CARD';
    payment.dispatchEvent(new Event('change'));
    await settle();
    chargeButton().click();
    await settle();

    const request = http.expectOne('/api/sales/checkout');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ paymentMethod: 'DEBIT_CARD', items: [{ productId: 1, quantity: 1 }] });
    request.flush({ id: 77, total: 2.5, status: 'COMPLETED' }, { status: 201, statusText: 'Created' });
    await settle();

    expect(q('[role=status]')?.textContent?.replace(/\s/g, ' ')).toContain('2,50');
    expect(cartRows()).toHaveLength(0);
    expect(searchBox().value).toBe('');
    expect(document.activeElement).toBe(searchBox());
  });

  it('selects what is left in the search box after adding from the list, so the next scan replaces it', async () => {
    await addByText([product()]);

    expect(searchBox().value).toBe('pen');
    expect(document.activeElement).toBe(searchBox());
    expect([searchBox().selectionStart, searchBox().selectionEnd]).toEqual([0, 3]);
  });

  it('keeps the cart and shows the reason when the server refuses the sale for lack of stock', async () => {
    await addByText([product()]);
    chargeButton().click();
    await settle();

    http
      .expectOne('/api/sales/checkout')
      .flush(
        { title: 'Not enough stock of PEN-1: 1 available, 1 requested.', status: 409, message: 'error.insufficientstock' },
        { status: 409, statusText: 'Conflict' },
      );
    await settle();

    expect(q('[role=alert]')?.textContent).toContain('no alcanza el stock');
    expect(cartRows()).toHaveLength(1);
    expect(chargeButton().disabled).toBe(false);
  });

  it('shows a generic message and keeps the cart when the server fails', async () => {
    await addByText([product()]);
    chargeButton().click();
    await settle();

    http.expectOne('/api/sales/checkout').flush({}, { status: 500, statusText: 'Server Error' });
    await settle();

    expect(q('[role=alert]')?.textContent).toContain('No pudimos registrar la venta');
    expect(cartRows()).toHaveLength(1);
  });

  it('does not send a second sale while the first is in flight', async () => {
    await addByText([product()]);
    chargeButton().click();
    chargeButton().click();
    await settle();

    expect(http.match('/api/sales/checkout')).toHaveLength(1);
  });
});
