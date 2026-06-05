#!/bin/bash
BASE="http://localhost:8080"
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'

echo -e "${YELLOW}=== SCENARIO 4: Weekly Recurring Ride ===${NC}"

echo -e "\n${GREEN}>> [1/5] Registering driver and 2 passengers...${NC}"
DRIVER=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Weekly Driver","username":"wkly_drv","email":"wdrv@test.com","password":"pass123"}')
DRIVER_ID=$(echo $DRIVER | jq -r '.userId')

P1=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Passenger Alpha","username":"pax_alpha","email":"palpha@test.com","password":"pass123"}')
P1_ID=$(echo $P1 | jq -r '.userId')

P2=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Passenger Beta","username":"pax_beta","email":"pbeta@test.com","password":"pass123"}')
P2_ID=$(echo $P2 | jq -r '.userId')

echo "Driver: $DRIVER_ID | P1: $P1_ID | P2: $P2_ID"
curl -s -X PUT "$BASE/users/$P1_ID/balance" \
  -H "Content-Type: application/json" -d '{"amount":50.0}' > /dev/null
curl -s -X PUT "$BASE/users/$P2_ID/balance" \
  -H "Content-Type: application/json" -d '{"amount":50.0}' > /dev/null

echo -e "\n${GREEN}>> [2/5] Driver creates WEEKLY ride (capacity=2, cost=3.0)...${NC}"
RIDE=$(curl -s -X POST "$BASE/rides" \
  -H "Content-Type: application/json" \
  -d "{
    \"driverUserId\": \"$DRIVER_ID\",
    \"departureLat\": 38.7223, \"departureLng\": -9.1393,
    \"departureAddress\": \"Marques de Pombal\",
    \"arrivalLat\": 38.6971, \"arrivalLng\": -9.2067,
    \"arrivalAddress\": \"Belem\",
    \"departureTime\": \"09/06/2026 08:00\",
    \"estimatedArrivalTime\": \"09/06/2026 08:30\",
    \"cost\": 3.0, \"capacity\": 2,
    \"cancellationDeadlineHours\": 24,
    \"recurrence\": \"WEEKLY\",
    \"vehiclePlate\": \"WK-LY-04\",
    \"vehiclePhotosBase64\": [],
    \"isFavoriteDeparture\": false
  }")
RIDE_ID=$(echo $RIDE | jq -r '.id')
RECURRENCE=$(echo $RIDE | jq -r '.recurrence')
echo "Ride ID: $RIDE_ID | Recurrence: $RECURRENCE"
if [ "$RIDE_ID" = "null" ] || [ -z "$RIDE_ID" ]; then
  echo -e "${RED}FAIL: Could not create ride${NC}"; exit 1
fi
[ "$RECURRENCE" = "WEEKLY" ] \
  && echo -e "${GREEN}PASS: Recurrence set correctly${NC}" \
  || echo -e "${RED}FAIL: Expected WEEKLY${NC}"

echo -e "\n${GREEN}>> [3/5] P1 books 16/06/2026, P2 books 23/06/2026...${NC}"
RES1=$(curl -s -X POST "$BASE/rides/$RIDE_ID/reservations" \
  -H "Content-Type: application/json" \
  -d "{\"passengerId\":\"$P1_ID\",\"weatherCondition\":\"NONE\",\"occurrenceDate\":\"16/06/2026\"}")
RES1_ID=$(echo $RES1 | jq -r '.id')
RES1_DATE=$(echo $RES1 | jq -r '.occurrenceDate')
echo "P1 reservation ID: $RES1_ID | Date: $RES1_DATE"
[ "$RES1_DATE" = "16/06/2026" ] \
  && echo -e "${GREEN}PASS: P1 occurrence date correct${NC}" \
  || echo -e "${RED}FAIL: Expected 16/06/2026, got $RES1_DATE${NC}"

RES2=$(curl -s -X POST "$BASE/rides/$RIDE_ID/reservations" \
  -H "Content-Type: application/json" \
  -d "{\"passengerId\":\"$P2_ID\",\"weatherCondition\":\"NONE\",\"occurrenceDate\":\"23/06/2026\"}")
RES2_ID=$(echo $RES2 | jq -r '.id')
RES2_DATE=$(echo $RES2 | jq -r '.occurrenceDate')
echo "P2 reservation ID: $RES2_ID | Date: $RES2_DATE"
[ "$RES2_DATE" = "23/06/2026" ] \
  && echo -e "${GREEN}PASS: P2 occurrence date correct${NC}" \
  || echo -e "${RED}FAIL: Expected 23/06/2026, got $RES2_DATE${NC}"

echo -e "\n${GREEN}>> [4/5] Checking available seats per occurrence...${NC}"
SEATS_16=$(curl -s "$BASE/rides/$RIDE_ID?occurrenceDate=16/06/2026" \
  | jq -r '.availableSeats')
SEATS_23=$(curl -s "$BASE/rides/$RIDE_ID?occurrenceDate=23/06/2026" \
  | jq -r '.availableSeats')
echo "Seats on 16/06/2026: $SEATS_16 (expected 1)"
echo "Seats on 23/06/2026: $SEATS_23 (expected 1)"
[ "$SEATS_16" = "1" ] \
  && echo -e "${GREEN}PASS: 16/06 seats independent${NC}" \
  || echo -e "${RED}FAIL: 16/06 got $SEATS_16${NC}"
[ "$SEATS_23" = "1" ] \
  && echo -e "${GREEN}PASS: 23/06 seats independent${NC}" \
  || echo -e "${RED}FAIL: 23/06 got $SEATS_23${NC}"

echo -e "\n${GREEN}>> [5/5] Driver views occurrences map...${NC}"
OCCURRENCES=$(curl -s \
  "$BASE/rides/$RIDE_ID/occurrences?driverUserId=$DRIVER_ID")
echo "Occurrence keys: $(echo $OCCURRENCES | jq 'keys')"
COUNT_16=$(echo $OCCURRENCES | jq '.["16/06/2026"] | length')
COUNT_23=$(echo $OCCURRENCES | jq '.["23/06/2026"] | length')
echo "Passengers on 16/06/2026: $COUNT_16 (expected 1)"
echo "Passengers on 23/06/2026: $COUNT_23 (expected 1)"
[ "$COUNT_16" = "1" ] \
  && echo -e "${GREEN}PASS: 16/06 has 1 passenger${NC}" \
  || echo -e "${RED}FAIL: 16/06 got $COUNT_16${NC}"
[ "$COUNT_23" = "1" ] \
  && echo -e "${GREEN}PASS: 23/06 has 1 passenger${NC}" \
  || echo -e "${RED}FAIL: 23/06 got $COUNT_23${NC}"

echo -e "\n${YELLOW}=== SCENARIO 4 COMPLETE ===${NC}"