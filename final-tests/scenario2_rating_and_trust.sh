#!/bin/bash
BASE="http://localhost:8080"
RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; NC='\033[0m'

echo -e "${YELLOW}=== SCENARIO 2: Rating System and Trust Score ===${NC}"
echo -e "${YELLOW}NOTE: Run against a fresh backend (H2 resets on restart)${NC}"

echo -e "\n${GREEN}>> [1/5] Registering driver (rating target)...${NC}"
DRIVER=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Rated Driver","username":"rated_drv","email":"rd@test.com","password":"pass123"}')
DRIVER_ID=$(echo $DRIVER | jq -r '.userId')
echo "Driver ID: $DRIVER_ID"
if [ "$DRIVER_ID" = "null" ] || [ -z "$DRIVER_ID" ]; then
  echo -e "${RED}FAIL: Could not register driver${NC}"; exit 1
fi

echo -e "\n${GREEN}>> [2/5] 5 honest reviewers submit 5-star ratings...${NC}"
for i in 1 2 3 4 5; do
  REV=$(curl -s -X POST "$BASE/auth/register" \
    -H "Content-Type: application/json" \
    -d "{\"name\":\"Reviewer $i\",\"username\":\"rev_s2_$i\",\"email\":\"rev_s2_$i@test.com\",\"password\":\"pass123\"}")
  REV_ID=$(echo $REV | jq -r '.userId')
  curl -s -X POST "$BASE/users/$DRIVER_ID/ratings" \
    -H "Content-Type: application/json" \
    -d "{\"authorUserId\":\"$REV_ID\",\"stars\":5,\"comment\":\"Excellent!\",\"role\":\"DRIVER\"}" \
    > /dev/null
  echo "  Reviewer $i (ID: $REV_ID) submitted 5 stars"
done

DRIVER_PROFILE=$(curl -s "$BASE/users/$DRIVER_ID")
AVG=$(echo $DRIVER_PROFILE | jq -r '.averageRating')
TOTAL=$(echo $DRIVER_PROFILE | jq -r '.totalRatings')
echo "Driver average: $AVG (expected 5.0)"
echo "Total ratings: $TOTAL (expected 5)"
[ "$AVG" = "5.0" ] \
  && echo -e "${GREEN}PASS: Average correct${NC}" \
  || echo -e "${RED}FAIL: Expected 5.0, got $AVG${NC}"
[ "$TOTAL" = "5" ] \
  && echo -e "${GREEN}PASS: Total correct${NC}" \
  || echo -e "${RED}FAIL: Expected 5, got $TOTAL${NC}"

echo -e "\n${GREEN}>> [3/5] Attacker submits 1-star outlier (deviation=4 from mean=5)...${NC}"
echo "    Expected: attacker trustScore drops from 1.0 to 0.80 (penalty -0.20)"
echo "    Expected: attacker NOT shadow-banned (threshold is 0.30)"
echo "    Expected: attacker rating COUNTS (trustScore > 0.30)"
ATTACKER=$(curl -s -X POST "$BASE/auth/register" \
  -H "Content-Type: application/json" \
  -d '{"name":"Attacker","username":"attacker_s2","email":"atk@test.com","password":"pass123"}')
ATTACKER_ID=$(echo $ATTACKER | jq -r '.userId')
echo "Attacker ID: $ATTACKER_ID"

curl -s -X POST "$BASE/users/$DRIVER_ID/ratings" \
  -H "Content-Type: application/json" \
  -d "{\"authorUserId\":\"$ATTACKER_ID\",\"stars\":1,\"comment\":\"Terrible!\",\"role\":\"DRIVER\"}" \
  > /dev/null

DRIVER_AFTER=$(curl -s "$BASE/users/$DRIVER_ID")
AVG_AFTER=$(echo $DRIVER_AFTER | jq -r '.averageRating')
TOTAL_AFTER=$(echo $DRIVER_AFTER | jq -r '.totalRatings')
echo "Driver average after outlier: $AVG_AFTER (expected ~4.33 = (5+5+5+5+5+1)/6)"
echo "Total counted ratings: $TOTAL_AFTER (expected 6 — attacker not shadowbanned)"
[ "$TOTAL_AFTER" = "6" ] \
  && echo -e "${GREEN}PASS: Attacker rating counted (trust score 0.80 > threshold 0.30)${NC}" \
  || echo -e "${RED}FAIL: Expected 6, got $TOTAL_AFTER${NC}"

echo -e "\n${GREEN}>> [4/5] Reviewer 1 overwrites their rating from 5 to 4 stars...${NC}"
echo "    Expected: total stays 6 (overwrite, not insert)"
echo "    Expected: average updates to ~4.17 = (4+5+5+5+5+1)/6"
REV1=$(curl -s -X POST "$BASE/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"rev_s2_1","password":"pass123"}')
REV1_ID=$(echo $REV1 | jq -r '.userId')

curl -s -X POST "$BASE/users/$DRIVER_ID/ratings" \
  -H "Content-Type: application/json" \
  -d "{\"authorUserId\":\"$REV1_ID\",\"stars\":4,\"comment\":\"Good but not perfect\",\"role\":\"DRIVER\"}" \
  > /dev/null

DRIVER_OVERWRITE=$(curl -s "$BASE/users/$DRIVER_ID")
TOTAL_OVERWRITE=$(echo $DRIVER_OVERWRITE | jq -r '.totalRatings')
AVG_OVERWRITE=$(echo $DRIVER_OVERWRITE | jq -r '.averageRating')
echo "Total after overwrite: $TOTAL_OVERWRITE (expected 6 — no duplicate)"
echo "Average after overwrite: $AVG_OVERWRITE (expected ~4.17)"
[ "$TOTAL_OVERWRITE" = "6" ] \
  && echo -e "${GREEN}PASS: Overwrite semantics correct — no duplicate created${NC}" \
  || echo -e "${RED}FAIL: Expected 6, got $TOTAL_OVERWRITE${NC}"

echo -e "\n${GREEN}>> [5/5] Reviewer 1 overwrites again to 3 stars (confirm no duplicate)...${NC}"
curl -s -X POST "$BASE/users/$DRIVER_ID/ratings" \
  -H "Content-Type: application/json" \
  -d "{\"authorUserId\":\"$REV1_ID\",\"stars\":3,\"comment\":\"Changed mind again\",\"role\":\"DRIVER\"}" \
  > /dev/null

DRIVER_FINAL=$(curl -s "$BASE/users/$DRIVER_ID")
TOTAL_FINAL=$(echo $DRIVER_FINAL | jq -r '.totalRatings')
AVG_FINAL=$(echo $DRIVER_FINAL | jq -r '.averageRating')
echo "Total after second overwrite: $TOTAL_FINAL (expected 6 — still no duplicate)"
echo "Average after second overwrite: $AVG_FINAL (expected ~4.0 = (3+5+5+5+5+1)/6)"
[ "$TOTAL_FINAL" = "6" ] \
  && echo -e "${GREEN}PASS: Second overwrite correct — total unchanged${NC}" \
  || echo -e "${RED}FAIL: Expected 6, got $TOTAL_FINAL${NC}"

echo -e "\n${YELLOW}=== SCENARIO 2 COMPLETE ===${NC}"
echo -e "${YELLOW}Summary of trust score behaviour:${NC}"
echo "  - Deviation >= 2.0 stars from mean → penalty -0.10 to reviewer"
echo "  - Deviation >= 3.0 stars from mean → penalty -0.20 to reviewer"
echo "  - trustScore < 0.30 → shadow-banned (ratings excluded)"
echo "  - trustScore < 0.10 → blocked (cannot create rides/reservations)"
echo "  - In this test: attacker deviation=4, penalty=-0.20, new score=0.80"
echo "  - 0.80 > 0.30 threshold → NOT shadow-banned → rating counts"