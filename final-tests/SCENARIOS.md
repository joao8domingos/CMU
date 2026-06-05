# SharIST — Test Scenarios

## Prerequisites

### Backend
```bash
cd backend
./gradlew bootRun
# Wait for: "Started BackendApplication on port 8080"
```

### Dependencies
```bash
# macOS
brew install jq

# Ubuntu/Debian
sudo apt-get install jq curl
```

### Important
Restart the backend between each automated scenario to reset the H2 in-memory
database to a clean state:
1. `Ctrl+C` in the backend terminal
2. `./gradlew bootRun`
3. Wait for "Started BackendApplication"
4. Run the next script

---

## Automated Backend Scenarios

### Scenario 1 — Full Ride Lifecycle
**Script:** `scenario1_ride_lifecycle.sh`

This scenario exercises the complete happy-path flow of the platform. It
registers a driver and a passenger, sets the passenger wallet balance to €50,
and has the driver create a future ride costing €5 with capacity for 3
passengers. It then searches for rides near the departure coordinates and
verifies that the created ride appears in the results. The passenger books a
seat and the script asserts that the balance decreases to €45. The driver
confirms the passenger attendance by submitting the 6-digit PIN generated at
booking time. Finally, the passenger cancels within the cancellation deadline
and the script asserts that the full €5 refund is issued, restoring the balance
to €50.

**Expected output:**
- `PASS: Balance correctly deducted` — balance drops from 50.0 to 45.0 after booking
- `PASS: Attendance confirmed` — driver PIN entry accepted
- Reservation status returns `CANCELLED`
- `PASS: Full refund received` — balance restored to 50.0

---

### Scenario 2 — Rating System and Trust Score
**Script:** `scenario2_rating_and_trust.sh`

This scenario validates the anti-fraud rating mechanism. A driver receives five
honest 5-star ratings from five different reviewers, producing an average of
5.0. An attacker then submits a 1-star outlier rating, creating a deviation of
4 stars from the mean. Because the deviation exceeds 3.0 stars, the attacker's
trust score is penalised by -0.20, dropping from 1.0 to 0.80. Since 0.80 is
above the shadow-ban threshold of 0.30, the attacker is not shadow-banned and
their rating counts, bringing the driver's average to approximately 4.33 across
6 counted ratings. Reviewer 1 then overwrites their own rating from 5 to 4
stars and the script verifies the total count remains 6 (overwrite semantics,
not insert). A second overwrite to 3 stars confirms the total stays at 6.

**Expected output:**
- `PASS: Average correct` — driver average is 5.0 after 5 honest ratings
- `PASS: Attacker rating counted (trust score 0.80 > threshold 0.30)` — total becomes 6
- `PASS: Overwrite semantics correct — no duplicate created` — total stays 6 after overwrite
- `PASS: Second overwrite correct — total unchanged` — total still 6

---

### Scenario 3 — Report Pipeline and Retaliation Detection
**Script:** `scenario3_reports_and_retaliation.sh`

This scenario validates the weighted report pipeline and retaliation detection.
A target user acts as driver of a past ride (departure January 2025). Three
reporter users each book a seat on that ride, establishing the shared-ride
history required by `haveSharedPastRide()`. Each reporter files a `NO_SHOW`
report against the target. The three reports accumulate a combined weight of
3.0 (each reporter has trust score 1.0), triggering the first penalty batch and
decrementing the target trust score by 0.20. The script verifies via
`GET /api/reports/status` that reporter 1 already reported `NO_SHOW` and cannot
file the same reason again. The target then retaliates by filing a
counter-report against reporter 1 within the same session (within 7 days). The
script confirms that reporter 1's `hasPendingWarning` flag remains false,
demonstrating the retaliation report was silently marked `IGNORED`.

**Expected output:**
- All three report submissions return HTTP 200
- `reportedReasons` for reporter 1 contains `"NO_SHOW"`
- `canReport` is `false` for the same reason (duplicate prevention)
- `hasPendingWarning` for reporter 1 is `false` after retaliation attempt

---

### Scenario 4 — Weekly Recurring Ride
**Script:** `scenario4_recurring_ride.sh`

This scenario validates that recurring rides maintain independent seat counts
and passenger lists per occurrence date. A driver creates a weekly ride starting
9 June 2026 with capacity 2. Passenger A books the occurrence on 16 June 2026
and Passenger B books the occurrence on 23 June 2026. The script queries
available seats for each date independently via
`GET /rides/{rideId}?occurrenceDate=...` and verifies each date shows 1
available seat out of 2 capacity. It also calls
`GET /rides/{rideId}/occurrences` and confirms each date key in the returned
map contains exactly 1 passenger entry, demonstrating the two bookings are
fully isolated from each other.

**Expected output:**
- `PASS: Recurrence set correctly` — ride created with `WEEKLY`
- `PASS: P1 occurrence date correct` — `16/06/2026` stored
- `PASS: P2 occurrence date correct` — `23/06/2026` stored
- `PASS: 16/06 seats independent` — 1 available seat on 16/06
- `PASS: 23/06 seats independent` — 1 available seat on 23/06
- `PASS: 16/06 has 1 passenger` and `PASS: 23/06 has 1 passenger`

---

### Scenario 5 — Passive Sync: Driver Cancellation Detection
**Script:** `scenario5_passive_sync.sh`

This scenario validates the version-based passive synchronisation protocol. A
driver creates a future ride (initial version 1) and a passenger books a seat,
incrementing the server-side version counter to 2 and deducting €5 from the
balance. The driver cancels the ride, triggering an automatic refund and
incrementing the version to 3. The script simulates the Android `SyncWorker`
by calling `POST /rides/sync/{passengerId}` with the passenger's last known
version (1). The server returns the cancelled ride because its current version
(3) exceeds the client's stored version (1). The script asserts the returned
ride has `status: CANCELLED` and the balance was restored to €50. A second sync
with the updated version (3) returns an empty list, confirming the client is
fully up to date.

**Expected output:**
- `PASS: Balance deducted` — balance drops to 45.0 after booking
- `PASS: Ride cancelled` — HTTP 200 on DELETE
- `PASS: Passenger auto-refunded` — balance restored to 50.0
- `PASS: Client detected cancellation` — sync returns ride with `CANCELLED`
- `PASS: Client is up to date` — second sync returns empty list

---

## Manual UI Scenarios

### T1 — User Registration, Login and Profile
**Requirements:** Android app installed, backend running.

Open the app. The Login screen appears with username and password fields and a
"Regista-te" link. Tap "Regista-te". The Register screen appears with fields
for name, email, username, and password. Fill in valid data (e.g. name "Test
User", email "testuser@test.com", username "testuser", password "pass123") and
tap "Criar". The app navigates back to the Login screen automatically with no
error.

Log in with the created credentials. The Main screen appears showing the
SharIST menu with buttons for all main features. Tap the person icon in the
top-right corner. The Profile screen appears showing a circular placeholder
photo, the user name, rating "⭐ 0.0 (0)", full email (own profile), empty
vehicles section, empty rating histograms, and wallet balance of €0.00.

Enter 100 in the balance field and tap "Definir". The balance updates to
€100.00 immediately. Tap the circular photo placeholder. A system file picker
opens. After selecting an image, the circular photo updates to show the
selected image and persists after navigating away and returning. Tap "Sair".
The app returns to the Login screen and the back button does not restore the
session.

---

### T2 — Create a Ride and Search for It
**Requirements:** Two accounts created (driver and passenger), both with €50
balance, driver logged in.

Tap "Criar Viagem". The Create Ride screen appears with sections for route,
schedule, vehicle, conditions, and notes. Tap the departure field. A map dialog
appears centred on Lisbon with a search bar. Search for "Marquês de Pombal,
Lisboa", confirm the marker, and tap "Confirmar". The field updates with the
address. Repeat for the arrival field with "Belém, Lisboa".

Select a future departure date and time (e.g. 31/12/2026 09:00) and estimated
arrival (31/12/2026 09:30). Fill in plate "AA-00-BB", cost 5, capacity 3. Tap
"Criar Viagem". The app navigates back to the main menu with no error.

Log out and log in as the passenger. Tap "Procurar Viagem". The Search screen
appears with a filter panel and a Google Map. Tap the departure field, search
for "Marquês de Pombal, Lisboa", and confirm. Tap "Pesquisar viagens". The
filter collapses and "1 viagens encontradas" appears below the map. A blue
marker appears on the map at the departure location. A ride card shows the
route, time, €5.00 cost badge, and capacity.

Tap the ride card. The Ride Detail screen appears with a static mini-map
showing green and red markers, the driver profile section, vehicle plate, cost
€5.00, 3 available seats, weather forecast, and a "Reservar e Pagar (€5.00)"
button. Tap the button. The balance drops to €45.00, a green "Reserva ativa"
card replaces the button, and the available seats counter updates to 2.

---

### T3 — Offline Mode: Creating a Ride Without Internet
**Requirements:** Account logged in, app on main screen.

Disable WiFi and mobile data on the device. Within 1–2 seconds a red WiFi-Off
icon appears in the top-right corner of the main screen and a new "Operações
Pendentes" button appears at the bottom of the menu. Tap the red icon. An alert
explains offline mode and lists available operations. Tap "Entendido".

Tap "Criar Viagem". In the route section, text fields appear instead of map
pickers. Type "Rua Augusta, Lisboa" and "Parque das Nações, Lisboa". Fill in
date (31/12/2026), times (10:00 / 10:30), plate "CC-11-DD", cost 8, capacity
2. Tap "Criar Viagem". The app returns to the main menu with no error.

Tap "Operações Pendentes". A card appears showing the pending ride with the
typed addresses, departure time, and the timestamp it was created offline.

Re-enable connectivity. Within the WorkManager scheduling window a system
notification appears: "Sincronização Concluída: Os teus pedidos offline foram
sincronizados com sucesso!". The red WiFi-Off icon and "Operações Pendentes"
button disappear. Searching for rides near "Rua Augusta, Lisboa" now returns
the ride that was created offline, with coordinates resolved via geocoding.

---

### T4 — Weather Condition Reservation and Cancellation
**Requirements:** Driver ride created for a near-future date (within the
Open-Meteo 16-day forecast window), passenger account with €50 balance.

Log in as the passenger and navigate to the ride detail screen. The Weather
section shows the forecast: a weather emoji, temperature range, precipitation
probability, and the forecast date. In the Reservation section, select "Só
viajo se não chover" and tap "Reservar e Pagar". The balance drops to €45.00.
The "Reserva ativa" card shows the selected weather condition and amount paid.

Navigate to "As minhas Viagens" → "🧍 Passageiro". The reservation card
appears. Tap "Ver PIN de confirmação". A dialog shows a 6-digit PIN in large
bold text with the instruction to show it to the driver. Tap "Fechar".

If the forecast shows rain and the condition is "Só viajo se não chover", a red
warning card appears on the ride detail screen: "⚠️ Está prevista chuva. A tua
reserva requer tempo seco para se manter." Tap "Cancelar Reserva". The
reservation disappears, the balance returns to €50.00, and a "Reserva
cancelada." message appears briefly. The cancellation is free regardless of the
deadline because the weather condition was violated.