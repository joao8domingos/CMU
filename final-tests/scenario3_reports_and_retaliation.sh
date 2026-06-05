#!/bin/bash
BASE="http://localhost:8080"
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'

echo -e "${YELLOW}=== SCENARIO 3: Report Pipeline and Retaliation ===${NC}"

echo -e "\n${GREEN}>> [1/6] Setting up target user and past ride...${NC}"
TARGET=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Bad Driver","username":"bad_drv_s3","email":"bd_s3@test.com","password":"pass123"}')
TARGET_ID=$(echo $TARGET | jq -r '.userId')
echo "Target ID: $TARGET_ID"

curl -s -X PUT "$BASE/users/$TARGET_ID/balance" \
  -H "Content-Type: application/json" -d '{"amount":100.0}' > /dev/null

RIDE=$(curl -s -X POST "$BASE/rides" \
  -H "Content-Type: application/json" \
  -d "{
    \"driverUserId\": \"$TARGET_ID\",
    \"departureLat\": 38.7223, \"departureLng\": -9.1393,
    \"departureAddress\": \"Lisbon\",
    \"arrivalLat\": 38.6971, \"arrivalLng\": -9.2067,
    \"arrivalAddress\": \"Belem\",
    \"departureTime\": \"01/01/2025 09:00\",
    \"estimatedArrivalTime\": \"01/01/2025 09:30\",
    \"cost\": 5.0, \"capacity\": 4,
    \"cancellationDeadlineHours\": 0,
    \"recurrence\": \"NONE\",
    \"vehiclePlate\": \"BD-S3-00\",
    \"vehiclePhotosBase64\": [],
    \"isFavoriteDeparture\": false
  }")
RIDE_ID=$(echo $RIDE | jq -r '.id')
echo "Past Ride ID: $RIDE_ID"
if [ "$RIDE_ID" = "null" ] || [ -z "$RIDE_ID" ]; then
  echo -e "${RED}FAIL: Could not create ride${NC}"; exit 1
fi

echo -e "\n${GREEN}>> [2/6] Registering 3 reporters, booking past ride...${NC}"
REP1_ID=""
REP2_ID=""
REP3_ID=""

for i in 1 2 3; do
  REP=$(curl -s -X POST "$BASE/auth/register" \
    -H "Content-Type: application/json" \
    -d "{\"name\":\"Reporter $i\",\"username\":\"rep_s3_$i\",\"email\":\"rep_s3_$i@test.com\",\"password\":\"pass123\"}")
  REP_ID=$(echo $REP | jq -r '.userId')
  echo "  Reporter $i ID: $REP_ID"

  curl -s -X PUT "$BASE/users/$REP_ID/balance" \
    -H "Content-Type: application/json" -d '{"amount":50.0}' > /dev/null

  curl -s -X POST "$BASE/rides/$RIDE_ID/reservations" \
    -H "Content-Type: application/json" \
    -d "{\"passengerId\":\"$REP_ID\",\"weatherCondition\":\"NONE\",\"occurrenceDate\":\"\"}" \
    > /dev/null
  echo "  Reporter $i booked past ride"

  if [ "$i" = "1" ]; then REP1_ID=$REP_ID; fi
  if [ "$i" = "2" ]; then REP2_ID=$REP_ID; fi
  if [ "$i" = "3" ]; then REP3_ID=$REP_ID; fi
done

echo -e "\n${GREEN}>> [3/6] All 3 reporters file NO_SHOW against target...${NC}"
for REP_ID in $REP1_ID $REP2_ID $REP3_ID; do
  HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" \
    -X POST "$BASE/api/reports" \
    -H "Content-Type: application/json" \
    -d "{\"reporterId\":\"$REP_ID\",\"targetId\":\"$TARGET_ID\",\"reason\":\"NO_SHOW\"}")
  echo "  Report from $REP_ID: HTTP $HTTP_CODE (expected 200)"
done

echo -e "\n${GREEN}>> [4/6] Target profile after 3 reports...${NC}"
TARGET_AFTER=$(curl -s "$BASE/users/$TARGET_ID")
echo "Target name: $(echo $TARGET_AFTER | jq -r '.name')"
echo "(Trust score decremented internally by 0.20)"

echo -e "\n${GREEN}>> [5/6] Report status from reporter 1...${NC}"
STATUS=$(curl -s \
  "$BASE/api/reports/status?requesterId=$REP1_ID&targetId=$TARGET_ID")
echo "Already reported reasons: $(echo $STATUS | jq -r '.reportedReasons')"
echo "Can report again: $(echo $STATUS | jq -r '.canReport')"
echo $STATUS | jq '.'

echo -e "\n${GREEN}>> [6/6] Target retaliates against reporter 1 (should be IGNORED)...${NC}"
curl -s -X POST "$BASE/api/reports" \
  -H "Content-Type: application/json" \
  -d "{\"reporterId\":\"$TARGET_ID\",\"targetId\":\"$REP1_ID\",\"reason\":\"NO_SHOW\"}" \
  > /dev/null
echo "Retaliation submitted"

REPORTER1_STATUS=$(curl -s \
  "$BASE/api/reports/status?requesterId=$REP1_ID&targetId=$TARGET_ID")
echo "Reporter 1 hasPendingWarning (expected false): \
$(echo $REPORTER1_STATUS | jq -r '.hasPendingWarning')"

echo -e "\n${YELLOW}=== SCENARIO 3 COMPLETE ===${NC}"