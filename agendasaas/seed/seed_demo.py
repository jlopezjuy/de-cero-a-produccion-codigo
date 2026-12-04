"""Loads two demo companies through the real API, so every rule of the API applies to the data. Standard library only.

Needs ADMIN_PASSWORD (the platform administrator) and DEMO_PASSWORD (given to the three demo accounts). Safe to run again:
when the company "barberia-norte" exists it does nothing. Nothing here prints a password.

  Barbería Norte (default brand): owner `dueno-norte`, staff `staff-norte`; 2 branches, 3 employees, 3 services, 4 customers, bookings today and tomorrow
  Estética Sur (green brand):     owner `dueno-sur`; 1 branch, 1 employee, 1 service, 1 customer, 1 booking: proves the two never mix
"""
import json
import os
import sys
import urllib.error
import urllib.request
from datetime import datetime, time, timedelta
from zoneinfo import ZoneInfo

API = os.environ.get("API_URL", "http://localhost:8080").rstrip("/")
ADMIN_PASSWORD = os.environ["ADMIN_PASSWORD"]
DEMO_PASSWORD = os.environ.get("DEMO_PASSWORD", "")
ZONE = "America/Argentina/Buenos_Aires"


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
    return call("POST", "/api/authenticate", {"username": username, "password": password})["id_token"]


def make_account(admin, login_name, role, company):
    """An account is created by registering (the admin API cannot set a password), activated by the administrator and given a membership."""
    call("POST", "/api/register", {"login": login_name, "email": f"{login_name}@example.com", "password": DEMO_PASSWORD, "langKey": "es"})
    account = call("GET", f"/api/admin/users/{login_name}", token=admin)
    account["activated"] = True
    call("PUT", "/api/admin/users", account, admin)
    call("POST", "/api/memberships", {"role": role, "active": True, "company": {"id": company["id"]}, "user": {"id": account["id"], "login": login_name}}, admin)


def at(day, hour, minute=0):
    return datetime.combine(day, time(hour, minute), tzinfo=ZoneInfo(ZONE)).astimezone(ZoneInfo("UTC")).strftime("%Y-%m-%dT%H:%M:%SZ")


def main():
    if len(DEMO_PASSWORD) < 4:
        sys.exit("DEMO_PASSWORD is needed (at least 4 characters).")
    admin = login("admin", ADMIN_PASSWORD)
    if any(c["slug"] == "barberia-norte" for c in call("GET", "/api/companies?size=100", token=admin)):
        print("demo data: already there, nothing loaded")
        return

    norte = call("POST", "/api/companies", {"name": "Barbería Norte", "slug": "barberia-norte", "timezone": ZONE, "active": True}, admin)
    sur = call("POST", "/api/companies", {"name": "Estética Sur", "slug": "estetica-sur", "timezone": ZONE, "active": True, "brandColor": "#0B6E4F", "radiusPx": 4}, admin)
    make_account(admin, "dueno-norte", "OWNER", norte)
    make_account(admin, "staff-norte", "STAFF", norte)
    make_account(admin, "dueno-sur", "OWNER", sur)

    owner = login("dueno-norte", DEMO_PASSWORD)
    post = lambda path, body, who=owner: call("POST", path, body, who)
    centro = post("/api/branches", {"name": "Centro", "address": "Av. Mitre 120", "active": True})
    palermo = post("/api/branches", {"name": "Palermo", "address": "Honduras 4800", "active": True})
    employees = {name: post("/api/employees", {"displayName": name, "active": True, "branch": {"id": branch["id"]}}) for name, branch in (("Lucía Paz", centro), ("Tomás Rey", centro), ("Ana Ruiz", palermo))}
    services = {
        name: post("/api/service-offerings", {"name": name, "durationMinutes": minutes, "price": price, "active": True})
        for name, minutes, price in (("Corte clásico", 30, 8000), ("Corte y barba", 45, 12000), ("Perfilado de barba", 20, 5000))
    }
    for employee in employees.values():
        for weekday in ("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"):
            post("/api/working-hours", {"weekday": weekday, "startTime": "09:00:00", "endTime": "18:00:00", "employee": {"id": employee["id"]}})
    customers = [post("/api/customers", {"fullName": name, "phone": phone}) for name, phone in (("Martín Gómez", "11 5555-0101"), ("Sofía Ledesma", "11 5555-0102"), ("Nicolás Vega", "11 5555-0103"), ("Camila Ortiz", "11 5555-0104"))]

    today = datetime.now(ZoneInfo(ZONE)).date()
    plan = [  # day offset, hour, minute, employee, service, customer, status
        (0, 10, 0, "Lucía Paz", "Corte clásico", 0, "CONFIRMED"),
        (0, 10, 30, "Lucía Paz", "Corte y barba", 1, "PENDING"),
        (0, 11, 0, "Tomás Rey", "Perfilado de barba", 2, "CONFIRMED"),
        (0, 15, 0, "Ana Ruiz", "Corte clásico", 3, "PENDING"),
        (1, 9, 0, "Lucía Paz", "Corte clásico", 3, "PENDING"),
        (1, 12, 0, "Tomás Rey", "Corte y barba", 0, "CONFIRMED"),
    ]
    for offset, hour, minute, employee, service, customer, status in plan:
        day = today + timedelta(days=offset)
        minutes = [m for n, m in (("Corte clásico", 30), ("Corte y barba", 45), ("Perfilado de barba", 20)) if n == service][0]
        start = datetime.combine(day, time(hour, minute))
        end = start + timedelta(minutes=minutes)
        post(
            "/api/bookings",
            {"startAt": at(day, hour, minute), "endAt": at(day, end.hour, end.minute), "status": status, "branch": {"id": employees[employee]["branch"]["id"]}, "employee": {"id": employees[employee]["id"]}, "service": {"id": services[service]["id"]}, "customer": {"id": customers[customer]["id"]}},
        )

    owner_sur = login("dueno-sur", DEMO_PASSWORD)
    branch = post("/api/branches", {"name": "Única", "active": True}, owner_sur)
    employee = post("/api/employees", {"displayName": "Valeria Cruz", "active": True, "branch": {"id": branch["id"]}}, owner_sur)
    service = post("/api/service-offerings", {"name": "Limpieza facial", "durationMinutes": 60, "price": 15000, "active": True}, owner_sur)
    customer = post("/api/customers", {"fullName": "Paula Funes"}, owner_sur)
    post("/api/bookings", {"startAt": at(today, 10), "endAt": at(today, 11), "status": "CONFIRMED", "branch": {"id": branch["id"]}, "employee": {"id": employee["id"]}, "service": {"id": service["id"]}, "customer": {"id": customer["id"]}}, owner_sur)
    # A customer of Barbería Norte, created the way the mobile app does it: public sign-up by slug, no token.
    call("POST", "/api/public/companies/barberia-norte/signup", {"login": "cliente-norte", "email": "cliente-norte@example.com", "password": DEMO_PASSWORD, "fullName": "Valentina Rojas", "phone": "11 5555-0199"})
    print("demo data: 2 companies, accounts dueno-norte, staff-norte, dueno-sur, customer cliente-norte, 7 bookings")


if __name__ == "__main__":
    main()
