#!/bin/bash
BASE="http://localhost:8080"
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'

echo -e "${YELLOW}=== SCENARIO 1: Full Ride Lifecycle ===${NC}"

echo -e "\n${GREEN}>> [1/8] Registering driver...${NC}"
DRIVER=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Driver One","username":"driver_s1","email":"driver_s1@test.com","password":"pass123"}')
DRIVER_ID=$(echo $DRIVER | jq -r '.userId')
echo "Driver ID: $DRIVER_ID"
if [ "$DRIVER_ID" = "null" ] || [ -z "$DRIVER_ID" ]; then
  echo -e "${RED}FAIL: Could not register driver${NC}"; exit 1
fi

echo -e "\n${GREEN}>> [2/8] Registering passenger...${NC}"
PASSENGER=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Passenger One","username":"pass_s1","email":"pass_s1@test.com","password":"pass123"}')
PASSENGER_ID=$(echo $PASSENGER | jq -r '.userId')
echo "Passenger ID: $PASSENGER_ID"
if [ "$PASSENGER_ID" = "null" ] || [ -z "$PASSENGER_ID" ]; then
  echo -e "${RED}FAIL: Could not register passenger${NC}"; exit 1
fi

echo -e "\n${GREEN}>> [3/8] Setting passenger balance to 50.0...${NC}"
BALANCE=$(curl -s -X PUT "$BASE/users/$PASSENGER_ID/balance" \
  -H "Content-Type: application/json" \
  -d '{"amount":50.0}')
echo "Balance: $(echo $BALANCE | jq -r '.balance')"

echo -e "\n${GREEN}>> [4/8] Driver creates ride (cost=5.0, capacity=3)...${NC}"
RIDE=$(curl -s -X POST "$BASE/rides" \
  -H "Content-Type: application/json" \
  -d "{
    \"driverUserId\": \"$DRIVER_ID\",
    \"departureLat\": 38.7223,
    \"departureLng\": -9.1393,
    \"departureAddress\": \"Marques de Pombal, Lisbon\",
    \"arrivalLat\": 38.6971,
    \"arrivalLng\": -9.2067,
    \"arrivalAddress\": \"Belem, Lisbon\",
    \"departureTime\": \"31/12/2026 09:00\",
    \"estimatedArrivalTime\": \"31/12/2026 09:30\",
    \"cost\": 5.0,
    \"capacity\": 3,
    \"cancellationDeadlineHours\": 24,
    \"recurrence\": \"NONE\",
    \"vehiclePlate\": \"AA-00-BB\",
    \"vehiclePhotosBase64\": [],
    \"isFavoriteDeparture\": false
  }")
RIDE_ID=$(echo $RIDE | jq -r '.id')
echo "Ride ID: $RIDE_ID"
if [ "$RIDE_ID" = "null" ] || [ -z "$RIDE_ID" ]; then
  echo -e "${RED}FAIL: Could not create ride${NC}"; exit 1
fi

echo -e "\n${GREEN}>> [5/8] Searching for rides near departure...${NC}"
SEARCH=$(curl -s \
  "$BASE/rides/search?departureLat=38.7223&departureLng=-9.1393&departureRadiusKm=5&page=0&size=10")
COUNT=$(echo $SEARCH | jq '. | length')
echo "Rides found: $COUNT (expected >= 1)"
echo $SEARCH | jq '.[0] | {id, departureAddress, arrivalAddress, cost, availableSeats}'

echo -e "\n${GREEN}>> [6/8] Passenger books a seat...${NC}"
RESERVATION=$(curl -s -X POST "$BASE/rides/$RIDE_ID/reservations" \
  -H "Content-Type: application/json" \
  -d "{
    \"passengerId\": \"$PASSENGER_ID\",
    \"weatherCondition\": \"NONE\",
    \"occurrenceDate\": \"\"
  }")
RESERVATION_ID=$(echo $RESERVATION | jq -r '.id')
PIN=$(echo $RESERVATION | jq -r '.confirmationPin')
echo "Reservation ID: $RESERVATION_ID"
echo "PIN: $PIN"
if [ "$RESERVATION_ID" = "null" ] || [ -z "$RESERVATION_ID" ]; then
  echo -e "${RED}FAIL: Booking failed${NC}"; exit 1
fi

BALANCE_AFTER=$(curl -s "$BASE/users/$PASSENGER_ID/balance" | jq -r '.balance')
echo "Balance after booking: $BALANCE_AFTER (expected 45.0)"
[ "$BALANCE_AFTER" = "45.0" ] \
  && echo -e "${GREEN}PASS: Balance correctly deducted${NC}" \
  || echo -e "${RED}FAIL: Expected 45.0, got $BALANCE_AFTER${NC}"

echo -e "\n${GREEN}>> [7/8] Driver confirms attendance with PIN...${NC}"
CONFIRM=$(curl -s -X POST \
  "$BASE/rides/$RIDE_ID/reservations/$RESERVATION_ID/confirm" \
  -H "Content-Type: application/json" \
  -d "{\"driverUserId\": \"$DRIVER_ID\", \"pin\": \"$PIN\"}")
SUCCESS=$(echo $CONFIRM | jq -r '.success')
MESSAGE=$(echo $CONFIRM | jq -r '.message')
echo "Result: $MESSAGE"
[ "$SUCCESS" = "true" ] \
  && echo -e "${GREEN}PASS: Attendance confirmed${NC}" \
  || echo -e "${RED}FAIL: Confirmation failed${NC}"

echo -e "\n${GREEN}>> [8/8] Passenger cancels within deadline (refund expected)...${NC}"
CANCEL=$(curl -s -X DELETE \
  "$BASE/rides/$RIDE_ID/reservations/$RESERVATION_ID?passengerId=$PASSENGER_ID&weatherCancellation=false")
STATUS=$(echo $CANCEL | jq -r '.status')
echo "Reservation status: $STATUS (expected CANCELLED)"

BALANCE_REFUND=$(curl -s "$BASE/users/$PASSENGER_ID/balance" | jq -r '.balance')
echo "Balance after refund: $BALANCE_REFUND (expected 50.0)"
[ "$BALANCE_REFUND" = "50.0" ] \
  && echo -e "${GREEN}PASS: Full refund received${NC}" \
  || echo -e "${RED}FAIL: Expected 50.0, got $BALANCE_REFUND${NC}"

echo -e "\n${YELLOW}=== SCENARIO 1 COMPLETE ===${NC}"