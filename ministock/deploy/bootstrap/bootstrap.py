"""One-shot setup that runs after the API is healthy. Standard library only. Safe to run again.

1. Replaces the well-known default admin password (admin/admin) with ADMIN_PASSWORD and deactivates the default
   "user" account.
2. When DEMO_DATA=true and the shop is empty, loads believable demo data through the real API (so every rule of the
   API applies to it: a new product starts with stock 0, stock comes in through adjustments, sales go through checkout)
   and creates a demo seller account.

Nothing here prints a password.
"""
import json
import os
import sys
import time
import urllib.error
import urllib.request

API = os.environ.get("API_URL", "http://api:8080").rstrip("/")
ADMIN_PASSWORD = os.environ["ADMIN_PASSWORD"]
DEMO_DATA = os.environ.get("DEMO_DATA", "false").lower() == "true"
SELLER_LOGIN = os.environ.get("SELLER_LOGIN", "vendedordemo")
SELLER_PASSWORD = os.environ.get("SELLER_PASSWORD", "")


class ApiError(Exception):
    def __init__(self, method, path, status, body):
        super().__init__(f"{method} {path} -> {status} {body[:200]}")
        self.status = status


def call(method, path, body=None, token=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    data = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(API + path, method=method, data=data, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            raw = response.read()
            return json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        raise ApiError(method, path, error.code, error.read().decode(errors="replace"))


def login(username, password):
    try:
        return call("POST", "/api/authenticate", {"username": username, "password": password})["id_token"]
    except ApiError as error:
        if error.status == 401:
            return None
        raise


def wait_for_api():
    for _ in range(60):
        try:
            call("GET", "/management/health")
            return
        except (ApiError, urllib.error.URLError, ConnectionError):
            time.sleep(2)
    sys.exit("The API did not become healthy.")


def secure_default_accounts():
    token = login("admin", ADMIN_PASSWORD)
    if token:
        print("admin: password already set")
    else:
        token = login("admin", "admin")
        if not token:
            sys.exit("admin cannot log in with ADMIN_PASSWORD nor with the default password.")
        call("POST", "/api/account/change-password", {"currentPassword": "admin", "newPassword": ADMIN_PASSWORD}, token)
        token = login("admin", ADMIN_PASSWORD)
        print("admin: default password replaced")
    try:
        user = call("GET", "/api/admin/users/user", token=token)
        if user.get("activated"):
            user["activated"] = False
            call("PUT", "/api/admin/users", user, token)
            print("user: default account deactivated")
    except ApiError as error:
        if error.status != 404:
            raise
    return token


# sku, barcode, name, sale price, cost price, initial stock, minimum stock
PRODUCTS = [
    ("LAP-1", "7791234567890", "Lápiz negro", 2.50, 1.20, 120, 20),
    ("CUA-1", "7790000000035", "Cuaderno A4 rayado", 8.90, 5.00, 500, 20),
    ("REG-1", "7790000000011", "Regla 30 cm", 10.00, 4.50, 3, 5),  # below its minimum: shows in the low-stock report
    ("GOM-1", "7790000000028", "Goma de borrar", 1.50, 0.60, 0, 10),  # sold out
]


def seed_demo(token):
    if call("GET", "/api/categories", token=token):
        print("demo data: the shop already has data, nothing loaded")
        return
    if len(SELLER_PASSWORD) < 4:
        sys.exit("DEMO_DATA=true needs SELLER_PASSWORD (at least 4 characters).")

    post = lambda path, body, who=token: call("POST", path, body, who)
    category = post("/api/categories", {"name": "Papelería"})
    ids = {}
    for sku, barcode, name, price, cost, stock, minimum in PRODUCTS:
        product = post(
            "/api/products",
            {"sku": sku, "barcode": barcode, "name": name, "salePrice": price, "costPrice": cost, "stock": 0, "minStock": minimum, "active": True, "category": {"id": category["id"]}},
        )
        ids[sku] = product["id"]
        if stock > 0:  # the API ignores `stock` on create: it comes in through an adjustment, which leaves a movement
            post("/api/stock-adjustments", {"productId": product["id"], "quantity": stock, "reason": "Initial stock"})

    # The demo seller: an account with ROLE_SELLER.
    call("POST", "/api/register", {"login": SELLER_LOGIN, "email": f"{SELLER_LOGIN}@example.com", "password": SELLER_PASSWORD, "langKey": "es"})
    account = call("GET", f"/api/admin/users/{SELLER_LOGIN}", token=token)
    account["activated"] = True
    account["authorities"] = ["ROLE_USER", "ROLE_SELLER"]
    call("PUT", "/api/admin/users", account, token)

    seller_token = login(SELLER_LOGIN, SELLER_PASSWORD)
    sell = lambda method, lines: post("/api/sales/checkout", {"paymentMethod": method, "items": [{"productId": ids[s], "quantity": q} for s, q in lines]}, seller_token)
    sell("CASH", [("LAP-1", 3)])
    sell("DEBIT_CARD", [("CUA-1", 1), ("LAP-1", 2)])
    print(f"demo data: {len(PRODUCTS)} products, seller '{SELLER_LOGIN}', 2 sales")


def main():
    wait_for_api()
    token = secure_default_accounts()
    if DEMO_DATA:
        seed_demo(token)
    else:
        print("demo data: disabled")


if __name__ == "__main__":
    main()
