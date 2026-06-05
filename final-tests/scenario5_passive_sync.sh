#!/bin/bash
BASE="http://localhost:8080"
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'

echo -e "${YELLOW}=== SCENARIO 5: Passive Sync — Ride Cancellation Detection ===${NC}"

echo -e "\n${GREEN}>> [1/6] Registering driver and passenger...${NC}"
DRIVER=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Sync Driver","username":"sync_drv","email":"sdrv@test.com","password":"pass123"}')
DRIVER_ID=$(echo $DRIVER | jq -r '.userId')

PASSENGER=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Sync Passenger","username":"sync_pax","email":"spax@test.com","password":"pass123"}')
PASSENGER_ID=$(echo $PASSENGER | jq -r '.userId')
echo "Driver: $DRIVER_ID | Passenger: $PASSENGER_ID"

curl -s -X PUT "$BASE/users/$PASSENGER_ID/balance" \
  -H "Content-Type: application/json" -d '{"amount":50.0}' > /dev/null

echo -e "\n${GREEN}>> [2/6] Driver creates ride...${NC}"
RIDE=$(curl -s -X POST "$BASE/rides" \
  -H "Content-Type: application/json" \
  -d "{
    \"driverUserId\": \"$DRIVER_ID\",
    \"departureLat\": 38.7223, \"departureLng\": -9.1393,
    \"departureAddress\": \"Lisbon Centre\",
    \"arrivalLat\": 38.6971, \"arrivalLng\": -9.2067,
    \"arrivalAddress\": \"Belem\",
    \"departureTime\": \"31/12/2026 10:00\",
    \"estimatedArrivalTime\": \"31/12/2026 10:30\",
    \"cost\": 5.0, \"capacity\": 2,
    \"cancellationDeadlineHours\": 24,
    \"recurrence\": \"NONE\",
    \"vehiclePlate\": \"SY-NC-05\",
    \"vehiclePhotosBase64\": [],
    \"isFavoriteDeparture\": false
  }")
RIDE_ID=$(echo $RIDE | jq -r '.id')
VERSION_INITIAL=$(echo $RIDE | jq -r '.version')
echo "Ride ID: $RIDE_ID | Initial version: $VERSION_INITIAL"
if [ "$RIDE_ID" = "null" ] || [ -z "$RIDE_ID" ]; then
  echo -e "${RED}FAIL: Could not create ride${NC}"; exit 1
fi

echo -e "\n${GREEN}>> [3/6] Passenger books seat...${NC}"
curl -s -X POST "$BASE/rides/$RIDE_ID/reservations" \
  -H "Content-Type: application/json" \
  -d "{\"passengerId\":\"$PASSENGER_ID\",\"weatherCondition\":\"NONE\",\"occurrenceDate\":\"\"}" \
  > /dev/null

VERSION_AFTER=$(curl -s "$BASE/rides/$RIDE_ID" | jq -r '.version')
BALANCE_AFTER=$(curl -s "$BASE/users/$PASSENGER_ID/balance" | jq -r '.balance')
echo "Version after booking: $VERSION_AFTER (expected > $VERSION_INITIAL)"
echo "Balance after booking: $BALANCE_AFTER (expected 45.0)"
[ "$BALANCE_AFTER" = "45.0" ] \
  && echo -e "${GREEN}PASS: Balance deducted${NC}" \
  || echo -e "${RED}FAIL: Expected 45.0, got $BALANCE_AFTER${NC}"

echo -e "\n${GREEN}>> [4/6] Driver cancels ride...${NC}"
HTTP_CANCEL=$(curl -s -o /dev/null -w "%{http_code}" \
  -X DELETE "$BASE/rides/$RIDE_ID?driverUserId=$DRIVER_ID")
echo "Cancel HTTP: $HTTP_CANCEL (expected 200)"
[ "$HTTP_CANCEL" = "200" ] \
  && echo -e "${GREEN}PASS: Ride cancelled${NC}" \
  || echo -e "${RED}FAIL: Cancel failed with HTTP $HTTP_CANCEL${NC}"

BALANCE_REFUND=$(curl -s "$BASE/users/$PASSENGER_ID/balance" | jq -r '.balance')
echo "Balance after cancellation: $BALANCE_REFUND (expected 50.0)"
[ "$BALANCE_REFUND" = "50.0" ] \
  && echo -e "${GREEN}PASS: Passenger auto-refunded${NC}" \
  || echo -e "${RED}FAIL: Expected 50.0, got $BALANCE_REFUND${NC}"

echo -e "\n${GREEN}>> [5/6] Client syncs with old version $VERSION_INITIAL...${NC}"
SYNC=$(curl -s -X POST "$BASE/rides/sync/$PASSENGER_ID" \
  -H "Content-Type: application/json" \
  -d "{\"clientVersions\":{\"$RIDE_ID\":$VERSION_INITIAL}}")

SYNC_COUNT=$(echo $SYNC | jq '. | length')
SYNC_STATUS=$(echo $SYNC | jq -r '.[0].status')
SYNC_VERSION=$(echo $SYNC | jq -r '.[0].version')
echo "Rides returned: $SYNC_COUNT (expected 1)"
echo "Status: $SYNC_STATUS (expected CANCELLED)"
echo "Version: $SYNC_VERSION"
[ "$SYNC_STATUS" = "CANCELLED" ] \
  && echo -e "${GREEN}PASS: Client detected cancellation${NC}" \
  || echo -e "${RED}FAIL: Expected CANCELLED, got $SYNC_STATUS${NC}"

echo -e "\n${GREEN}>> [6/6] Second sync with updated version (expected empty)...${NC}"
SYNC2=$(curl -s -X POST "$BASE/rides/sync/$PASSENGER_ID" \
  -H "Content-Type: application/json" \
  -d "{\"clientVersions\":{\"$RIDE_ID\":$SYNC_VERSION}}")
COUNT2=$(echo $SYNC2 | jq '. | length')
echo "Rides returned on second sync: $COUNT2 (expected 0)"
[ "$COUNT2" = "0" ] \
  && echo -e "${GREEN}PASS: Client is up to date${NC}" \
  || echo -e "${RED}FAIL: Expected 0, got $COUNT2${NC}"

echo -e "\n${YELLOW}=== SCENARIO 5 COMPLETE ===${NC}"