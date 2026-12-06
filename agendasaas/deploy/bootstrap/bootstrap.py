"""One-shot setup that runs after the API is healthy. Standard library only. Safe to run again.

1. Replaces the well-known default admin password (admin/admin) with ADMIN_PASSWORD and deactivates the default
   "user" account.
2. When DEMO_DATA=true, runs /seed/seed_demo.py (the same script used on a laptop), which loads two demo companies
   through the real API and does nothing when they already exist.

Nothing here prints a password.
"""
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

API = os.environ.get("API_URL", "http://api:8080").rstrip("/")
ADMIN_PASSWORD = os.environ["ADMIN_PASSWORD"]
DEMO_DATA = os.environ.get("DEMO_DATA", "false").lower() == "true"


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
        print("admin: default password replaced")
    token = login("admin", ADMIN_PASSWORD)
    try:
        user = call("GET", "/api/admin/users/user", token=token)
        if user.get("activated"):
            user["activated"] = False
            call("PUT", "/api/admin/users", user, token)
            print("user: default account deactivated")
    except ApiError as error:
        if error.status != 404:
            raise


def main():
    wait_for_api()
    secure_default_accounts()
    if DEMO_DATA:
        subprocess.run([sys.executable, "/seed/seed_demo.py"], check=True)


main()
