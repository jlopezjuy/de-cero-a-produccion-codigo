# MiniStock mobile — product lookup

Flutter 3.50.0 (pinned in `.fvmrc`, run with `fvm flutter …`). One question, answered fast: *what is this, what does it cost, how many are left?*
Same layers as DentalTurnos' app: `data/` (API client, repository), `domain/` (model), `ui/` (view models and screens), `utils/` (`Result`, `Command`).

## Run it

```bash
cd ministock/mobile
fvm flutter pub get
fvm flutter analyze && fvm flutter test
fvm flutter run --dart-define=API_BASE_URL=http://localhost:8080      # iOS simulator
fvm flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080       # Android emulator
```

The backend needs the `dev` profile (`admin` / `admin`) or a user with `ROLE_SELLER`. Sellers may read products; the lookup never writes.

## How the lookup works

| Action | What happens |
|--------|--------------|
| Open the screen | The search box has the cursor (a Bluetooth barcode reader types into it). |
| Barcode, SKU or name + Enter | Three queries in parallel (exact barcode, exact SKU, name contains), active products only. Exact matches first, each product once. |
| Result | Name, SKU, price and stock. "Sin stock" and "Stock bajo · quedan N" always have an icon and words, never colour alone. |
| After a search | The text stays selected, so the next scan replaces it instead of being appended. |
| Failed search | The last good answer stays on screen and a message explains. A 401 returns to the login. |

## Not done

- **No camera scanning.** Input is typed or comes from a keyboard-wedge reader. A camera scanner (`mobile_scanner`) needs a real device and was not verified.
- Checked by hand only on the iOS simulator (iPhone 17 Pro) against a dev backend. Android was not run: `10.0.2.2` over HTTP needs cleartext allowed in a debug manifest, which is not set.
- The font is the system one (IBM Plex is only in the Angular counter); digits use the monospaced tabular style.
- No selling, no stock changes, no reports: lookup only.
