# SharIST — Final Tests

All scenarios are performed manually using the Android app against a locally
running Spring Boot server. No persistent database is used; the server stores
all data in memory, so it must remain running throughout each scenario.

## Setup

1. Start the backend server:
```bash
   cd backend
   ./gradlew bootRun
```

2. Open the android project in Android Studio, ensure your device/emulator is connected, and run the application.
Physical Device: Ensure it is connected to the same Wi-Fi network as your machine.

The server runs on `0.0.0.0:8080`. The app connects to `192.168.1.133:8080`
by default — if your machine has a different IP and you are using an emulator
instead of a physical device, change `RetrofitClient.kt` accordingly or use
`10.0.2.2:8080`.

---

## Scenario 1 — Full Ride Lifecycle

**Goal:** Verify the complete flow from ride creation to attendance confirmation.

**Steps:**
1. Register two accounts: **driver** and **passenger**.
2. Log in as **driver**. Navigate to *Create Ride*.
   - Set departure and arrival using the map picker.
   - Set departure time to 10 minutes from now.
   - Set cost to €3.00 and capacity to 2.
   - Submit.
3. Log out. Log in as **passenger**.
   - Go to the profile screen and set the wallet balance to €10.
   - Navigate to *Search Ride* and search near the departure area.
   - Tap the ride card and reserve it (no weather condition).
4. Log out. Log in as **driver**.
   - Open *My Rides → Driver* tab.
   - Tap *Confirm Attendances*.
   - Enter the PIN shown on the passenger's reservation card.

**Expected behaviour:**
- After step 3: passenger balance decreases by €3.00; an active reservation
  appears in *My Rides → Passenger*.
- After step 4: the passenger row turns green with a checkmark icon.

---

## Scenario 2 — Ride Cancellation and Refund

**Goal:** Verify that the cancellation deadline and refund logic are enforced correctly.

**Steps:**
1. Create a ride with a **24-hour cancellation deadline** and departure time
   **more than 24 hours away**.
2. Reserve as passenger.
3. Cancel as **driver** from *My Rides → Driver*.
4. Repeat: create and reserve a new ride. Cancel as **passenger within the deadline**.
5. Repeat: create and reserve a new ride. Cancel as **passenger outside the deadline**
   (set departure time to 1 hour from now with a 24-hour deadline).

**Expected behaviour:**
- Step 3: all passengers are fully refunded; reservation status changes to *Cancelled*.
- Step 4: passenger receives a full refund.
- Step 5: no refund is issued; balance remains unchanged.

---

## Scenario 3 — Offline Ride Creation and Sync

**Goal:** Verify that rides created without a server connection are stored locally
and synced automatically when connectivity is restored.

**Steps:**
1. **Stop the backend server.**
2. Log in as driver. Navigate to *Create Ride* and fill in all required fields.
   Submit.
3. Open *Pending Operations* from the main menu.
4. **Restart the backend server.**
5. Wait up to 15 minutes for the `SyncWorker` to trigger automatically.

**Expected behaviour:**
- Step 2: the app navigates back without crashing; no error is shown to the user.
- Step 3: the ride appears with a *Pending* badge and a creation timestamp.
- Step 5: the ride disappears from *Pending Operations*, appears in the driver's
  ride list, and a sync notification is posted.

---

## Scenario 4 — Weather Condition Notification

**Goal:** Verify that a push notification is sent when a reserved ride's weather
forecast violates the passenger's chosen condition.

**Steps:**
1. Create a ride for a date with a forecast of **rain** (check
   [open-meteo.com](https://open-meteo.com) for the departure coordinates).
2. Log in as passenger. Reserve the ride and select **"Only if no rain"**
   as the weather condition.
3. Wait up to 30 minutes for `WeatherCheckWorker` to run.
4. Open the ride detail screen.

**Expected behaviour:**
- Step 3: a push notification warns that rain is forecast and that the
  reservation can be cancelled for free.
- Step 4: a red warning card is visible; the cancel button offers a free cancellation.

---

## Scenario 5 — Ride Request Matching Notification

**Goal:** Verify that a passenger is notified when an existing ride matches
their open ride request.

**Steps:**
1. Log in as **driver** and create an active ride.
2. Log out. Log in as **passenger** and create a ride request that matches
   the ride created in step 1 (overlapping area, date, and time window).
3. Wait up to 30 minutes for `RideRequestMatchWorker` to run.
4. Navigate to *Search Ride*.

**Expected behaviour:**
- Step 3: a push notification informs the passenger that a matching ride was found.
- Step 4: the matching ride is visible on the map with an azure marker.

---

## Scenario 6 — Rating Eligibility Guard

**Goal:** Verify that a user can only rate another after sharing a completed ride.

**Steps:**
1. Register two accounts that have **not** shared any ride.
2. Log in as one of them and navigate to the other's profile.
3. Complete a shared ride between the two accounts (create ride, reserve, confirm attendance).
4. Navigate again to the other user's profile.

**Expected behaviour:**
- Step 2: no rating button is visible.
- Step 4: the *Rate as driver* or *Rate as passenger* button appears depending on role.

---

## Scenario 7 — Report and Retaliation Detection

**Goal:** Verify that a counter-report filed within 7 days of the original is ignored.

**Steps:**
1. Complete a shared ride between **user A** and **user B**.
2. Log in as **user A**. Navigate to user B's profile and report for *No Show*.
3. Log in as **user B**. Navigate to user A's profile and report for *No Show*.

**Expected behaviour:**
- Step 2: the report reason is disabled in user B's profile on subsequent visits
  (cannot report the same reason twice).
- Step 3: the report is accepted by the UI but stored as `IGNORED` on the server;
  user A's trust score remains unaffected.