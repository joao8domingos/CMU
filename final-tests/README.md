# SharIST — Final Tests

## Prerequisites

```bash
# macOS
brew install jq

# Ubuntu/Debian
sudo apt-get install jq bc curl
```

## Setup

Terminal 1 — start backend:
```bash
cd backend
./gradlew bootRun
# Wait for: "Started BackendApplication"
```

Terminal 2 — run scripts:
```bash
chmod +x final-tests/*.sh
```

**Restart the backend between scenarios** (H2 resets on restart).

## Scenarios

| Script | What it tests |
|--------|--------------|
| `scenario1_ride_lifecycle.sh` | Register, create ride, search, book, PIN confirm, cancel+refund |
| `scenario2_rating_and_trust.sh` | Ratings, overwrite semantics, outlier detection |
| `scenario3_reports_and_retaliation.sh` | Report pipeline, batch penalty, retaliation IGNORED |
| `scenario4_recurring_ride.sh` | Weekly ride, independent per-occurrence seat counts |
| `scenario5_passive_sync.sh` | Driver cancels, client detects via version-based sync |

## Run

```bash
./final-tests/scenario1_ride_lifecycle.sh
# restart backend between each
./final-tests/scenario2_rating_and_trust.sh
./final-tests/scenario3_reports_and_retaliation.sh
./final-tests/scenario4_recurring_ride.sh
./final-tests/scenario5_passive_sync.sh
```