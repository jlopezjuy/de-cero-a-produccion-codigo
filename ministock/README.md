# MiniStock — inventory and sales (guided challenge)

A neighbourhood shop controls stock and sells at the counter. Sellers sell and look things up; the owner buys, adjusts stock and reads two reports.
This folder holds the **reference solution of the backend** (`backend/`) the **Angular counter** (`web/`) and the **Flutter product lookup** (`mobile/`).

## Run the tests

```bash
cd ministock/backend
./mvnw verify          # needs Docker (Testcontainers starts PostgreSQL)
```

The repo path must have no spaces, or the Maven modernizer plugin fails.

## What the generator gave and what was written by hand

| Requirement | Where it lives | Test |
|---|---|---|
| RF1 Stock never negative | `StockLedger.move` | `CheckoutIT`, `StockOperationsIT` |
| RF2 Every stock change leaves a movement | `StockLedger` is the only place that changes stock | `CheckoutIT`, `StockOperationsIT` |
| RF3 A sale is one transaction | `SaleCheckoutService` | `CheckoutIT.notEnoughStockRejectsTheWholeSaleAndLeavesNothingBehind` |
| RF4 Two sellers, one last item: 201 and 409 | `@Version` on `Product` (new changeset `20261203120000_stock_rules.xml`) | `CheckoutIT.whenManySellersCompeteForTheLastItem…` (8 threads, 5 rounds) |
| RF5 Cancelling gives the stock back, admin only | `SaleCancellationService`, `SecurityConfiguration` | `StockOperationsIT`, `AccessRulesIT` |
| RF6 Receiving adds stock; a received purchase is frozen | `PurchaseReceptionService`, `PurchaseService`, `PurchaseItemService` | `StockOperationsIT` |
| RF7 The item keeps the price of the sale | `SaleCheckoutService` copies `unitPrice` | `CheckoutIT.theItemKeepsThePrice…` |
| RNF1 Generic PUT/PATCH/POST of `Product` ignore `stock` | `ProductService` | `CheckoutIT.thePutOfAProductCannotChangeItsStock` |
| The seller comes from the token | `SaleCheckoutService` | `CheckoutIT.theSellerComesFromTheToken…` |
| Roles `ROLE_SELLER` and `ROLE_ADMIN` | `SecurityConfiguration`, Liquibase | `AccessRulesIT` (40 cases) |
| Generic writes that bypass the domain (`/api/sales`, `/api/sale-items`, `/api/stock-movements`) | Closed for everyone in `SecurityConfiguration` | `AccessRulesIT` |

## Endpoints added by hand

| Method and path | Who | What |
|---|---|---|
| `POST /api/sales/checkout` | seller, admin | `{paymentMethod, customerId?, items:[{productId, quantity}]}` → 201 with the sale, 409 when stock is not enough |
| `POST /api/sales/{id}/cancel` | admin | 200; 409 if the sale is not completed |
| `POST /api/purchases/{id}/receive` | admin | 200; 409 if the purchase is not a draft |
| `POST /api/stock-adjustments` | admin | `{productId, quantity (change, not zero), reason}` → 201; 409 if it would go below zero |
| `GET /api/reports/low-stock` | admin | Active products with stock strictly below `minStock` |
| `GET /api/reports/sales?from=&to=` | admin | Completed sales in [from, to), in total, by payment method and by seller |

## Decisions worth knowing

- **Optimistic lock, not `SELECT … FOR UPDATE`.** Two sales that read the same stock cannot both write it: the loser gets 409 and the client retries. `FOR UPDATE` would make the loser wait and then fail on stock instead; both give one winner. The test fails without `@Version` (checked by removing it).
- **`version` is not in the JDL or the DTO.** It was added by a new changeset. Never regenerate over this tree with `--force`.
- **A new product starts with stock 0.** The client's `stock` on create is ignored; stock comes in through purchases or adjustments.
- **Purchase totals are not recomputed** when items change. The total is what the client sent.

## Not done

- Camera barcode scanning in the Flutter app (typed or keyboard-wedge input only).
- MiniStock on a real server (HTTPS, firewall, backups). The Docker stack exists and is checked locally and in CI: see `deploy/README.md`.
- No UI for reports. Demo data exists only in the Docker stack (`DEMO_DATA=true`), not in the dev profile.
