# MiniStock web — the counter

Angular 22 (zoneless, signals, OnPush), Tailwind 4 and Vitest. One screen, `/mostrador`, built for a barcode reader: the search box always has the cursor.

## Run it

```bash
cd ministock/web
npm ci
npm test -- --watch=false
npm start               # http://localhost:4200, /api is proxied to the backend on :8080 (proxy.conf.json)
```

The backend needs the `dev` profile for the `admin` / `admin` account.

## How the counter works

| Action | What happens |
|--------|--------------|
| Scan or type a barcode or SKU + Enter | One exact match with stock goes straight to the cart and the box empties. |
| Type a name + Enter | A list appears; "Agregar" puts a product in the cart (again = one more unit). |
| Product with no stock | Listed as "Sin stock", cannot be added. Low stock (below its minimum) shows an icon and words, never colour alone. |
| Change a quantity | The total is recomputed in integer cents. A line above the stock the counter saw blocks the charge. |
| `F9` or "Cobrar" | `POST /api/sales/checkout` with ids and quantities only: the server prices the sale (RF7). |
| `F2` | Cursor back to the search box. |
| Server answers 409 | The cart stays; the message says why (not enough stock, product inactive, concurrent sale). |

## Files

- `src/app/core/cart.ts` — pure functions: cents, lines, total, shortages, request. All the money rules live here.
- `src/app/counter/counter.page.ts` — the screen. `login/` — the login. `core/auth*.ts` — token in `sessionStorage` (key `ms.token`).
- `src/app/api/` — **generated** by `npm run api:generate` from `api-spec/ministock-api-docs.json`. Do not edit it by hand.
- `src/styles.css` — the "mostrador" tokens: white, `#111418` ink, `#0B6E4F` accent, `#C2410C` warning, IBM Plex Sans/Mono, 4 px radius.

## Regenerate the API client

Start the backend with the profiles `dev,api-docs`, save `GET /v3/api-docs` (admin token) to `api-spec/ministock-api-docs.json` and run `npm run api:generate`.
`springdoc.default-produces-media-type` must stay `application/json` in the backend, or the client types every response as `blob`.

## Not done

- No reports screen, no stock adjustment or purchase screens: only the counter.
- The search box does not debounce on purpose: a scanner sends the whole code and Enter.
- Prices have no currency symbol beyond `$`; the currency is not in the model.
