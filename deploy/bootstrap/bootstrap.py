"""One-shot setup that runs after the API is healthy. Standard library only. Safe to run again.

1. Replaces the well-known default admin password (admin/admin) with ADMIN_PASSWORD and deactivates the default
   "user" account.
2. When DEMO_DATA=true and the clinic is empty, loads believable demo data through the real API (so every rule
   of the API applies to it) and creates a demo patient account.

Nothing here prints a password.
"""
import datetime as dt
import json
import os
import sys
import time
import urllib.error
import urllib.request

API = os.environ.get("API_URL", "http://api:8080").rstrip("/")
ADMIN_PASSWORD = os.environ["ADMIN_PASSWORD"]
DEMO_DATA = os.environ.get("DEMO_DATA", "false").lower() == "true"
DEMO_LOGIN = os.environ.get("DEMO_PATIENT_LOGIN", "pacientedemo")
DEMO_PASSWORD = os.environ.get("DEMO_PATIENT_PASSWORD", "")
CLINIC_UTC_OFFSET = -3  # the clinic is in UTC-3 all year; the API speaks UTC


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


def clinic_to_utc(day, hour, minute=0):
    local = dt.datetime(day.year, day.month, day.day, hour, minute)
    return (local - dt.timedelta(hours=CLINIC_UTC_OFFSET)).strftime("%Y-%m-%dT%H:%M:%SZ")


def seed_demo(token):
    if call("GET", "/api/specialties", token=token):
        print("demo data: the clinic already has data, nothing loaded")
        return
    if len(DEMO_PASSWORD) < 4:
        sys.exit("DEMO_DATA=true needs DEMO_PATIENT_PASSWORD (at least 4 characters).")

    post = lambda path, body: call("POST", path, body, token)
    specialties = {n: post("/api/specialties", {"name": n}) for n in ["Odontología general", "Ortodoncia", "Endodoncia", "Odontopediatría"]}
    offices = [post("/api/offices", {"name": n}) for n in ["Consultorio 1", "Consultorio 2"]]
    dentist_rows = [
        ("Lucía", "Fernández", "MP-48213", ["Odontología general"], offices[0]),
        ("Martín", "Gómez", "MP-51782", ["Ortodoncia", "Odontología general"], offices[1]),
        ("Carolina", "Benítez", "MP-39045", ["Endodoncia"], offices[0]),
        ("Santiago", "Ruiz", "MP-60317", ["Odontopediatría"], offices[1]),
    ]
    dentists = []
    for first, last, licence, names, office in dentist_rows:
        # "specialtieses" is the field name JHipster generated; the API silently ignores unknown fields.
        d = post(
            "/api/dentists",
            {"firstName": first, "lastName": last, "licenseNumber": licence, "active": True, "specialtieses": [{"id": specialties[n]["id"]} for n in names]},
        )
        dentists.append((d, office))

    weekdays = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"]
    for index, (dentist, office) in enumerate(dentists):
        morning = index % 2 == 0
        for day_index, weekday in enumerate(weekdays):
            start, end = ("09:00:00", "13:00:00") if (day_index % 2 == 0) == morning else ("14:00:00", "18:00:00")
            post("/api/availability-slots", {"dayOfWeek": weekday, "startTime": start, "endTime": end, "slotMinutes": 30, "dentist": {"id": dentist["id"]}, "office": {"id": office["id"]}})

    patient_rows = [
        ("Sofía", "Álvarez", "30112233"), ("Mateo", "Pereyra", "31445566"), ("Valentina", "Castro", "29887766"),
        ("Joaquín", "Navarro", "33221100"), ("Camila", "Ortega", "34556677"), ("Tomás", "Silva", "28990011"),
        ("Julieta", "Molina", "35667788"), ("Nicolás", "Acosta", "27334455"),
    ]
    patients = [
        post("/api/patients", {"firstName": f, "lastName": l, "documentNumber": dni, "email": f"{f.lower()}.{l.lower()}@example.com".replace("á", "a").replace("í", "i").replace("é", "e").replace("ó", "o")})
        for f, l, dni in patient_rows
    ]

    # The demo patient: an account with ROLE_PATIENT linked to a patient record.
    call("POST", "/api/register", {"login": DEMO_LOGIN, "email": f"{DEMO_LOGIN}@example.com", "password": DEMO_PASSWORD, "langKey": "es"})
    account = call("GET", f"/api/admin/users/{DEMO_LOGIN}", token=token)
    account["activated"] = True
    account["authorities"] = ["ROLE_USER", "ROLE_PATIENT"]
    account = call("PUT", "/api/admin/users", account, token)
    demo_patient = post("/api/patients", {"firstName": "Paciente", "lastName": "Demo", "documentNumber": "99000111", "email": f"{DEMO_LOGIN}@example.com", "user": {"id": account["id"]}})

    today = dt.datetime.now(dt.timezone.utc).date()
    first_weekday = today + dt.timedelta(days=1)
    while first_weekday.weekday() > 4:
        first_weekday += dt.timedelta(days=1)

    def workday(offset):
        day = first_weekday
        for _ in range(offset):
            day += dt.timedelta(days=1)
            while day.weekday() > 4:
                day += dt.timedelta(days=1)
        return day

    def appointment(patient, di, day, hour, status, reason, minute=0, cancel_reason=None):
        dentist, office = dentists[di]
        body = {"startAt": clinic_to_utc(day, hour, minute), "endAt": clinic_to_utc(day, hour, minute + 30), "status": status, "reason": reason,
                "patient": {"id": patient["id"]}, "dentist": {"id": dentist["id"]}, "office": {"id": office["id"]}}
        if cancel_reason:
            body["cancelReason"] = cancel_reason
        post("/api/appointments", body)

    # Slots of the first dentist (morning on days 0, 2, 4) and the second (afternoon on days 0, 2, 4), within their schedules.
    appointment(patients[0], 0, workday(0), 9, "CONFIRMED", "Limpieza")
    appointment(patients[1], 0, workday(0), 10, "BOOKED", "Control")
    appointment(patients[2], 2, workday(0), 14, "BOOKED", "Dolor en una muela")
    appointment(patients[3], 1, workday(1), 14, "CONFIRMED", "Ajuste de ortodoncia")
    appointment(patients[4], 3, workday(1), 9, "BOOKED", "Primera consulta")
    appointment(patients[5], 0, workday(2), 11, "BOOKED", "Blanqueamiento")
    appointment(demo_patient, 0, workday(2), 9, "BOOKED", "Control anual")  # more than 24 h ahead: the patient can cancel it
    appointment(demo_patient, 2, workday(4), 14, "CONFIRMED", "Tratamiento de conducto")
    past = today - dt.timedelta(days=7)
    while past.weekday() > 4:
        past -= dt.timedelta(days=1)
    appointment(demo_patient, 0, past, 9, "COMPLETED", "Limpieza")
    appointment(patients[6], 0, past, 10, "CANCELLED", "Control", cancel_reason="El paciente avisó que no podía asistir")
    print(f"demo data: {len(dentists)} dentists, {len(patients) + 1} patients, 10 appointments, demo patient '{DEMO_LOGIN}'")


def main():
    wait_for_api()
    token = secure_default_accounts()
    if DEMO_DATA:
        seed_demo(token)
    else:
        print("demo data: disabled")


if __name__ == "__main__":
    main()
