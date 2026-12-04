import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, ElementRef, afterNextRender, computed, inject, signal, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { Api } from '../api/api';
import { getAllProducts } from '../api/fn/product-resource/get-all-products';
import { checkout } from '../api/fn/stock-operations-resource/checkout';
import { ProductDto } from '../api/models';
import { AuthService } from '../core/auth.service';
import { CartLine, PaymentMethod, addProduct, formatMoney, removeLine, setQuantity, shortages, toCheckoutRequest, totalCents } from '../core/cart';

const PAYMENT_METHODS: ReadonlyArray<{ value: PaymentMethod; label: string }> = [
  { value: 'CASH', label: 'Efectivo' },
  { value: 'DEBIT_CARD', label: 'Tarjeta de débito' },
  { value: 'CREDIT_CARD', label: 'Tarjeta de crédito' },
  { value: 'TRANSFER', label: 'Transferencia' },
];

/** What the server's 409 code means for the person at the counter. */
const CONFLICT_MESSAGES: Record<string, string> = {
  'error.insufficientstock': 'La venta no se registró: no alcanza el stock de algún producto. Revisá las cantidades.',
  'error.productinactive': 'La venta no se registró: hay un producto que ya no está a la venta.',
  'error.concurrencyFailure': 'La venta no se registró: otro mostrador vendió el mismo producto al mismo tiempo. Probá de nuevo.',
};

@Component({
  selector: 'ms-counter-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: { '(document:keydown)': 'onKey($event)' },
  template: `
    <header class="flex h-12 items-center justify-between border-b border-line px-4">
      <h1 class="text-base font-semibold">MiniStock · Mostrador</h1>
      <button type="button" (click)="logout()" class="h-8 rounded-card border border-line px-3 text-sm hover:bg-paper-dim focus-visible:outline-2 focus-visible:outline-accent">Salir</button>
    </header>

    <main class="grid gap-6 p-4 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)]">
      <section aria-label="Buscar producto">
        <form data-testid="search-form" (submit)="search($event)" novalidate>
          <label for="search" class="block text-sm font-semibold">Código de barras, SKU o nombre</label>
          <input
            #searchBox
            id="search"
            name="search"
            autocomplete="off"
            spellcheck="false"
            [value]="term()"
            (input)="term.set($any($event.target).value)"
            class="mt-1 h-10 w-full rounded-card border border-ink px-3 font-mono text-lg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
          />
          <p class="mt-1 text-xs text-ink-soft">Escaneá o escribí y apretá Enter. F2 vuelve acá.</p>
        </form>

        @if (searching()) {
          <p class="mt-4 text-sm text-ink-soft">Buscando…</p>
        }

        @if (results(); as found) {
          @if (found.length === 0) {
            <p data-testid="no-results" class="mt-4 text-sm">No encontramos productos para «{{ searched() }}».</p>
          } @else {
            <ul data-testid="results" class="mt-4 divide-y divide-line border-y border-line">
              @for (product of found; track product.id) {
                <li class="flex min-h-8 items-center gap-3 py-1">
                  <span class="min-w-0 flex-1">
                    <span class="block truncate">{{ product.name }}</span>
                    <span class="block font-mono text-xs text-ink-soft">{{ product.sku }}</span>
                  </span>
                  @if (product.stock === 0) {
                    <span class="flex items-center gap-1 text-sm font-semibold text-warn">
                      <svg aria-hidden="true" viewBox="0 0 16 16" class="size-4" fill="none" stroke="currentColor" stroke-width="2"><circle cx="8" cy="8" r="6.5" /><path d="M4 12 12 4" /></svg>
                      Sin stock
                    </span>
                  } @else if (product.stock < product.minStock) {
                    <span class="flex items-center gap-1 text-sm font-semibold text-warn">
                      <svg aria-hidden="true" viewBox="0 0 16 16" class="size-4" fill="none" stroke="currentColor" stroke-width="2"><path d="M8 1.5 15 14H1z" /><path d="M8 6v4M8 12v.5" /></svg>
                      Stock bajo · quedan {{ product.stock }}
                    </span>
                  } @else {
                    <span class="font-mono text-sm tabular-nums text-ink-soft">{{ product.stock }} u.</span>
                  }
                  <span class="w-24 text-right font-mono tabular-nums">{{ money(product.salePrice) }}</span>
                  <button type="button" data-add [disabled]="product.stock === 0" (click)="add(product)" class="h-8 rounded-card bg-accent px-3 text-sm font-semibold text-white hover:bg-accent/90 disabled:bg-line disabled:text-ink-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent">
                    Agregar
                  </button>
                </li>
              }
            </ul>
          }
        }
      </section>

      <section aria-label="Venta">
        <table data-testid="cart" class="w-full text-left">
          <caption class="sr-only">Productos de la venta</caption>
          <thead class="border-b border-ink text-xs uppercase tracking-wide text-ink-soft">
            <tr>
              <th scope="col" class="py-1 font-semibold">Producto</th>
              <th scope="col" class="w-20 py-1 text-right font-semibold">Cant.</th>
              <th scope="col" class="w-24 py-1 text-right font-semibold">Precio</th>
              <th scope="col" class="w-28 py-1 text-right font-semibold">Importe</th>
              <th scope="col" class="w-10 py-1"><span class="sr-only">Quitar</span></th>
            </tr>
          </thead>
          <tbody class="divide-y divide-line">
            @for (line of lines(); track line.productId) {
              <tr data-line class="h-8">
                <td class="py-1">
                  <span class="block">{{ line.name }}</span>
                  @if (line.quantity > line.available) {
                    <span class="flex items-center gap-1 text-sm font-semibold text-warn">
                      <svg aria-hidden="true" viewBox="0 0 16 16" class="size-4" fill="none" stroke="currentColor" stroke-width="2"><path d="M8 1.5 15 14H1z" /><path d="M8 6v4M8 12v.5" /></svg>
                      Solo hay {{ line.available }}
                    </span>
                  }
                </td>
                <td class="py-1 text-right">
                  <input
                    name="quantity"
                    type="number"
                    min="1"
                    inputmode="numeric"
                    [attr.aria-label]="'Cantidad de ' + line.name"
                    [value]="line.quantity"
                    (input)="changeQuantity(line, $any($event.target).value)"
                    class="h-8 w-16 rounded-card border border-line px-1 text-right font-mono tabular-nums focus-visible:outline-2 focus-visible:outline-accent"
                  />
                </td>
                <td class="py-1 text-right font-mono tabular-nums">{{ cents(line.unitPriceCents) }}</td>
                <td class="py-1 text-right font-mono tabular-nums">{{ cents(line.unitPriceCents * line.quantity) }}</td>
                <td class="py-1 text-right">
                  <button type="button" data-remove [attr.aria-label]="'Quitar ' + line.name" (click)="remove(line)" class="size-8 rounded-card text-lg leading-none hover:bg-paper-dim focus-visible:outline-2 focus-visible:outline-accent">×</button>
                </td>
              </tr>
            } @empty {
              <tr><td colspan="5" class="py-6 text-center text-sm text-ink-soft">Todavía no hay productos en la venta.</td></tr>
            }
          </tbody>
        </table>

        <div class="mt-4 flex items-baseline justify-between border-t border-ink pt-3">
          <span class="text-sm font-semibold uppercase tracking-wide">Total</span>
          <output data-testid="total" class="font-mono text-4xl font-medium tabular-nums">{{ cents(total()) }}</output>
        </div>

        <div class="mt-4 flex items-end gap-3">
          <div class="flex-1">
            <label for="payment" class="block text-sm font-semibold">Medio de pago</label>
            <select id="payment" name="payment" [value]="payment()" (change)="payment.set($any($event.target).value)" class="mt-1 h-10 w-full rounded-card border border-line bg-white px-2 focus-visible:outline-2 focus-visible:outline-accent">
              @for (method of methods; track method.value) {
                <option [value]="method.value">{{ method.label }}</option>
              }
            </select>
          </div>
          <button type="button" data-testid="charge" [disabled]="!canCharge()" (click)="charge()" class="h-10 min-w-40 rounded-card bg-accent px-4 text-lg font-semibold text-white hover:bg-accent/90 disabled:bg-line disabled:text-ink-soft focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent">
            {{ busy() ? 'Cobrando…' : 'Cobrar (F9)' }}
          </button>
        </div>

        @if (error(); as message) {
          <p role="alert" class="mt-4 rounded-card border border-warn px-3 py-2 text-warn">{{ message }}</p>
        }
        @if (confirmation(); as message) {
          <p role="status" class="mt-4 rounded-card border border-accent px-3 py-2 font-semibold text-accent">{{ message }}</p>
        }
      </section>
    </main>
  `,
})
export class CounterPage {
  private readonly api = inject(Api);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly searchBox = viewChild.required<ElementRef<HTMLInputElement>>('searchBox');

  protected readonly methods = PAYMENT_METHODS;
  protected readonly money = (price: number) => formatMoney(Math.round(Number(`${price}e2`)));
  protected readonly cents = formatMoney;

  protected readonly term = signal('');
  protected readonly searched = signal('');
  protected readonly searching = signal(false);
  protected readonly results = signal<ProductDto[] | null>(null);
  protected readonly lines = signal<CartLine[]>([]);
  protected readonly payment = signal<PaymentMethod>('CASH');
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly confirmation = signal<string | null>(null);

  protected readonly total = computed(() => totalCents(this.lines()));
  protected readonly canCharge = computed(() => this.lines().length > 0 && shortages(this.lines()).length === 0 && !this.busy());

  constructor() {
    afterNextRender(() => this.focusSearch());
  }

  protected focusSearch(): void {
    const box = this.searchBox().nativeElement;
    box.focus();
    box.select(); // whatever is left in the box is replaced by the next scan, never appended to
  }

  protected onKey(event: KeyboardEvent): void {
    if (event.key === 'F2') {
      event.preventDefault();
      this.focusSearch();
    } else if (event.key === 'F9') {
      event.preventDefault();
      void this.charge();
    }
  }

  /** A reader types the code and presses Enter. One exact barcode or SKU match goes straight to the cart. */
  protected async search(event: Event): Promise<void> {
    event.preventDefault();
    const term = this.term().trim();
    if (!term || this.searching()) return;
    this.searching.set(true);
    this.error.set(null);
    this.confirmation.set(null);
    try {
      const query = (extra: object) => this.api.invoke(getAllProducts, { 'active.equals': true, size: 20, ...extra });
      const [byBarcode, bySku, byName] = await Promise.all([query({ 'barcode.equals': term }), query({ 'sku.equals': term }), query({ 'name.contains': term })]);
      const exact = byBarcode.length === 1 ? byBarcode[0] : bySku.length === 1 ? bySku[0] : null;
      if (exact && exact.stock > 0) {
        this.add(exact);
        this.term.set('');
        this.results.set(null);
        return;
      }
      const seen = new Set<number | undefined>();
      this.results.set([...byBarcode, ...bySku, ...byName].filter(p => !seen.has(p.id) && seen.add(p.id)));
      this.searched.set(term);
    } catch {
      this.error.set('No pudimos buscar productos. Revisá la conexión y probá de nuevo.');
    } finally {
      this.searching.set(false);
    }
  }

  protected add(product: ProductDto): void {
    // The list stays: tapping "Agregar" again on the same row raises the quantity.
    this.lines.update(lines => addProduct(lines, product));
    this.confirmation.set(null);
    this.focusSearch();
  }

  protected changeQuantity(line: CartLine, raw: string): void {
    if (raw.trim() === '') return; // the cashier is retyping the number: keep the line until they finish
    this.lines.update(lines => setQuantity(lines, line.productId, Number(raw)));
  }

  protected remove(line: CartLine): void {
    this.lines.update(lines => removeLine(lines, line.productId));
    this.focusSearch();
  }

  protected async charge(): Promise<void> {
    if (!this.canCharge()) return;
    this.busy.set(true);
    this.error.set(null);
    try {
      const sale = await this.api.invoke(checkout, { body: toCheckoutRequest(this.lines(), this.payment()) });
      this.confirmation.set(`Venta registrada · Total ${formatMoney(Math.round(Number(`${sale.total}e2`)))}`);
      this.lines.set([]);
      this.results.set(null);
      this.term.set('');
    } catch (e) {
      const code = e instanceof HttpErrorResponse && e.status === 409 ? (e.error?.message as string | undefined) : undefined;
      this.error.set((code && CONFLICT_MESSAGES[code]) || 'No pudimos registrar la venta. El carrito sigue intacto: probá de nuevo.');
    } finally {
      this.busy.set(false);
      this.focusSearch();
    }
  }

  protected logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
