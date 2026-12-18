#!/usr/bin/env bash
# Runs the lab's verification checklist against a running app and prints HTTP status + body.
# Usage: start the app (mvn spring-boot:run), then in another terminal: bash verify.sh
BASE="${BASE:-http://localhost:8080}"
STAMP=$(date +%s)
EMAIL="river-team-$STAMP@example.test"

call() { # call METHOD PATH [JSON] [EXPECTED_STATUS]
  local method="$1" path="$2" data="$3" expect="$4" out status
  if [ -n "$data" ]; then
    out=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE$path" -H 'Content-Type: application/json' -d "$data")
  else
    out=$(curl -s -w '\n%{http_code}' -X "$method" "$BASE$path")
  fi
  status=$(echo "$out" | tail -n1)
  BODY=$(echo "$out" | sed '$d')
  local mark=""
  if [ -n "$expect" ]; then
    if [ "$status" = "$expect" ]; then mark="PASS"; else mark="FAIL (expected $expect)"; fi
  fi
  echo "== $method $path -> $status $mark"
  echo "$BODY" | head -c 600; echo; echo
}
first_id() { echo "$BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2; }

echo "##### Profiles"
call POST /api/profiles "{\"organizationName\":\"River Cleanup Collective\",\"contactEmail\":\"$EMAIL\",\"mission\":\"Organizes riverside cleanups\",\"causes\":[\"environment\"]}" 201
PID=$(first_id)
call GET /api/profiles "" 200
call GET /api/profiles/$PID "" 200
call PUT /api/profiles/$PID "{\"organizationName\":\"River Cleanup Collective\",\"contactEmail\":\"$EMAIL\",\"mission\":\"Replaced mission\",\"causes\":[\"environment\",\"community\"]}" 200
call PATCH /api/profiles/$PID '{"mission":"Patched mission"}' 200
echo "(above: only mission changed, name/email/causes preserved)"
call PATCH /api/profiles/$PID '{"mission":null,"causes":null}' 200
echo "(above: explicit null ignored, nothing changed)"
call GET "/api/profiles/search?tag=ENVIRONMENT" "" 200
call GET "/api/profiles/search?tag=nothing-here" "" 200

echo "##### Listings"
call POST /api/listings "{\"title\":\"Riverside sorting shift\",\"description\":\"Saturday 09:00 at the east entrance\",\"tags\":[\"cleanup\"],\"ownerId\":$PID}" 201
LID=$(first_id)
call GET /api/listings "" 200
call GET /api/listings/$LID "" 200
call PUT /api/listings/$LID "{\"title\":\"Riverside sorting (updated)\",\"description\":\"Saturday 09:30 at the east entrance\",\"tags\":[\"cleanup\",\"outdoors\"],\"ownerId\":$PID}" 200
call PATCH /api/listings/$LID '{"title":"Patched title"}' 200
echo "(above: only title changed, description/tags/owner preserved)"
call GET "/api/listings/search?tag=CleanUp" "" 200
call GET "/api/listings/search?tag=nothing-here" "" 200
call GET /api/listings/by-owner/$PID "" 200

echo "##### Errors"
call POST /api/profiles '{"organizationName":"","contactEmail":"bad","mission":"","causes":[]}' 400
call GET "/api/profiles/search?tag=%20" "" 400
call GET /api/profiles/999999 "" 404
call GET /api/listings/999999 "" 404
call POST /api/listings '{"title":"x","description":"y","tags":["z"],"ownerId":999999}' 404
call GET /api/listings/by-owner/999999 "" 404
call POST /api/profiles "{\"organizationName\":\"Copy\",\"contactEmail\":\"$(echo $EMAIL | tr a-z A-Z)\",\"mission\":\"m\",\"causes\":[\"x\"]}" 409
echo "Restart check: stop the app, start it again, then run: curl $BASE/api/profiles/$PID"
