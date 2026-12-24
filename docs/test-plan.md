# Test plan and strategy: Kakum Lodge booking API

## 1. Purpose

The front desk relies on this API every day, and a past release double-booked a cabin. This suite must fail when:

- a retried online booking request creates a second booking
- an overlapping booking can slip through, online or at the front desk
- an existing endpoint stops following its contract

Two of these are true of the API today, so **the suite fails today, on purpose**: findings F1 and F4 in section 13.

## 2. Test basis

- **The brief:** the manager's concerns and the required deliverables.
- **The contract:** `docs/openapi.json` from [kakum-lodge-api](https://github.com/emmanuel-tormeti/kakum-lodge-api) at commit `4ed2c80`, the version under test. This repository keeps a pinned copy in `src/test/resources/openapi.json`.
- **The API's design note:** `docs/api-design.md` at the same commit, for rules the contract cannot express, such as overlaps and retries.

Where these disagree with the running API, the difference is a known finding (section 13). The brief outranks the design note: the note accepts F1 as a known limit, but the brief does not.

## 3. Endpoints in scope

| # | Method | Path | Purpose |
|---|---|---|---|
| 1 | GET | `/api/cabins` | List cabins |
| 2 | POST | `/api/cabins` | Add a cabin |
| 3 | GET | `/api/cabins/{id}` | Fetch a cabin |
| 4 | PUT | `/api/cabins/{id}` | Change a cabin |
| 5 | DELETE | `/api/cabins/{id}` | Remove a cabin |
| 6 | GET | `/api/bookings` | List bookings, with an optional `cabinId` filter |
| 7 | POST | `/api/bookings` | Front desk: make a booking |
| 8 | GET | `/api/bookings/{id}` | Fetch a booking |
| 9 | PUT | `/api/bookings/{id}` | Front desk: change a booking |
| 10 | DELETE | `/api/bookings/{id}` | Cancel a booking |
| 11 | POST | `/api/cabins/{cabinId}/bookings` | Online: book a cabin, with an `Idempotency-Key` |
| 12 | GET | `/api/booking-history/{bookingId}` | Every change to a booking, and the price charged |
| 13 | GET | `/api/cabins/{cabinId}/availability` | Whether a cabin is free for given dates |

## 4. Test approach

**Level:** system tests through the public HTTP API. The suite sees only requests and responses, never the API's code or memory.

| Type | What it checks | Example |
|---|---|---|
| Functional | An operation does what it promises | CAB-TP-013 |
| Contract | The response follows `openapi.json` | CAB-TP-010 |
| Negative | Bad input is refused with the right status and body | FDB-TP-010 |
| Concurrency | Requests sent at the same moment stay safe | RTY-TP-005 |

| Technique | How it is used | Example |
|---|---|---|
| Equivalence partitioning | One value for each kind of invalid input: key missing, blank, not a UUID | ONB-TP-008 |
| Boundary values | Values on and just past a limit: 3 guests where 2 is the most allowed | ONB-TP-006 |
| State-based retry checks | The same request is repeated after the booking has changed state | RTY-TP-002 |

## 5. Tools and deliverables

| Tool | Used for |
|---|---|
| Java 21, Maven | Build and run the suite |
| JUnit Jupiter | Test runner |
| REST Assured | HTTP requests, status, header and JsonPath assertions |
| Atlassian OpenAPI request validator | Checks responses against the pinned contract |
| Allure | Records each test and its HTTP exchange, then builds the HTML report |
| Postman | Running the endpoints by hand |
| Docker | Runs the API and the suite |
| GitHub Actions | Runs the suite on every push |

Exact versions are pinned in `pom.xml` and `.mvn/wrapper/maven-wrapper.properties`.

| Deliverable | Location |
|---|---|
| Test plan | `docs/test-plan.md` |
| Maven project, smoke test and contract validator | `pom.xml`, `src/test` |
| Scenario tests | `src/test` |
| Suite Docker image | `Dockerfile` |
| CI workflow | `.github/workflows/api-tests.yml` |
| Allure HTML report | GitHub Pages for the latest run on `main`, and an artifact of each CI run |
| Sample Allure report | `docs/sample-report/index.html` |
| Postman collection | `postman/kakum-lodge.postman_collection.json` |
| Known findings | `docs/known-findings.md` |
| Test note and rationale | `docs/test-note.md` |
| README | `README.md` |

## 6. Assumptions and constraints

**Assumptions**

- The expected results are what a local API at `4ed2c80` returned, except:
  - RTY-TP-005 and OVL-TP-005, which come from its code and design note
  - F1, which comes from the brief, and F4, which comes from the contract
- One instance of the API is running. Its booking lock does not protect several.
- A price is nights × nightly rate. Seasonal pricing will change that, so ONB-TP-001 will need a review.
- Past and future dates are treated alike, so fixed dates are safe in tests.

**Constraints**

- The application must not be changed to make a test pass.
- The API keeps its data in memory. A restart loses everything and returns it to the seeded data.
- The API has no way to delete history or keys, so each run leaves some behind until a restart.
- The deployed API depends on a free Railway trial. It may be asleep, restart at any time, or stop when the trial ends.
- Behind a proxy, the host in a `Location` header can differ from `BASE_URL`.

## 7. Entry and exit criteria

Run the commands from the root of this repository. The two checks marked *local API only* also need `kakum-lodge-api` cloned beside it. They look at that clone, so they say nothing about the deployed API. For the deployed API, add `-DBASE_URL` to the `./mvnw clean test` commands (section 9.3).

| Entry criterion | Check |
|---|---|
| Java 21 or later is in use | `./mvnw -version` shows `Java version: 21` or higher |
| The API is the version under test (*local API only*) | `git -C ../kakum-lodge-api rev-parse --short HEAD` prints `4ed2c80` |
| The pinned contract is unchanged (*local API only*) | `cmp ../kakum-lodge-api/docs/openapi.json src/test/resources/openapi.json` prints nothing |
| The API answers and follows the contract | `./mvnw clean test -Dtest=SmokeTest` ends in `BUILD SUCCESS` |

| Exit criterion | Check |
|---|---|
| No test fails except F1 and F4 | After `./mvnw clean test`, `grep -lE '<(failure\|error) ' target/surefire-reports/TEST-*.xml` prints only the file of `KnownFindingsTest`, and the last `Tests run` line shows `Failures: 2, Errors: 1` |
| No test was skipped | After that run, `grep -L 'skipped="0"' target/surefire-reports/TEST-*.xml` prints nothing |
| The two main promises are proved | `./mvnw clean test -Dtest='BookingRetryTest,BookingOverlapTest'` ends in `BUILD SUCCESS` |
| Every scenario in sections 11 and 12 has a passing test | Yes or no |
| Every failure is fixed, or listed in section 13 | Yes or no |
| The CI summary for the latest commit says "Nothing else failed", and the report is attached | Yes or no |
| The manager has been told about F1 and F4 | Yes or no |

These criteria say when testing is finished, not that the API is ready to release. **While F1 or F4 fails, the CI run is red and the API does not meet the brief.** `./mvnw clean test` ends in `BUILD SUCCESS` only once both are fixed.

## 8. Risks

Highest priority first. Likelihood and impact are the author's judgement.

| Risk | Kind | Likelihood | Impact | Scenarios or mitigation |
|---|---|---|---|---|
| The front desk double-books a cabin | Product | High | High | F1 fails the run until the API refuses the overlap. F3 is a documented limit |
| The run is always red, so a new failure goes unnoticed | Project | High | High | The CI summary lists the expected failures and any other failure separately. An expected failure must also show its known symptom |
| A failure is hidden by disabling its test | Project | Medium | High | No test is skipped or allowed to fail; the summary shows the skipped count |
| A retry creates a second online booking | Product | Medium | High | RTY-TP-001 to RTY-TP-006 |
| An existing endpoint stops following its contract | Product | Medium | High | All CAB-TP and FDB-TP scenarios; F4 for the history |
| The deployed API is not the version under test | Project | Medium | High | Clear the `BASE_URL` repository variable, so CI builds the tag `lab-baseline` itself |
| An overlapping online booking is accepted | Product | Low | High | OVL-TP-001 to OVL-TP-005 |
| The deployed API is asleep, restarts during a run, or stops when the Railway trial ends | Project | High | Medium | CI waits up to about 5 minutes for it to answer; run again after a restart; clear `BASE_URL` if it is gone |
| A wrong price is charged or recorded | Product | Medium | Medium | ONB-TP-001, HIS-TP-001, HIS-TP-002 |
| A cabin is booked for more guests than it sleeps | Product | Medium | Medium | ONB-TP-006; F2 for the front desk |
| RTY-TP-005 or OVL-TP-005 passes without the requests truly colliding | Project | Medium | Medium | RTY-TP-001, RTY-TP-002 and OVL-TP-001 prove the rules without relying on timing |
| Availability is wrong, or shows guest details | Product | Low | Medium | AVL-TP-001 to AVL-TP-003 |

## 9. Setup and running

### 9.1 Prerequisites

- JDK 21 or later, with `JAVA_HOME` set
- Docker
- Git, curl and `uuidgen` (Ubuntu package `uuid-runtime`)
- Port 8080 free

Maven does not need to be installed: `./mvnw` downloads the pinned version. On Windows, use `mvnw.cmd` instead.

### 9.2 Start the API

```bash
git clone https://github.com/emmanuel-tormeti/kakum-lodge-api.git
cd kakum-lodge-api
git checkout 4ed2c80
docker build -t kakum-lodge-api .
docker run --rm -d --name kakum-lodge-api -p 8080:8080 kakum-lodge-api
curl http://localhost:8080/api/cabins
```

The API is ready when the last command returns a JSON list of cabins. Repeat it if the connection is refused while the API starts. To reset the data, run `docker stop kakum-lodge-api`, then the same `docker run` command.

### 9.3 Run the suite

From the root of this repository:

```bash
./mvnw clean test
```

Any failed test gives `BUILD FAILURE` and a non-zero exit code. **Today that is the expected result**, with this last count:

```text
Tests run: 137, Failures: 2, Errors: 1, Skipped: 0
```

The two failures are F1 and the error is F4 (section 13). Any other failure is new.

To run one class, or to use another address:

```bash
./mvnw clean test -Dtest=SmokeTest
./mvnw clean test -DBASE_URL=http://localhost:9090
BASE_URL=http://localhost:9090 ./mvnw clean test
```

The address is taken from the `BASE_URL` system property, then the `BASE_URL` environment variable, then `http://localhost:8080`. A blank value counts as not set.

Results are written to `target/allure-results` and `target/surefire-reports`.

The suite also runs from its own Docker image, which is how GitHub Actions runs it. CI currently tests the deployed API, because the repository variable `BASE_URL` is set to its address. Clearing that variable makes CI build and start the API itself from the tag `lab-baseline`, which is on commit `4ed2c80`.

The [README](../README.md#run-it) gives the deployed address and the command to run against it.

### 9.4 Run a scenario by hand

Use these requests as the starting point for every scenario, changing only what the scenario names.

**1. Create a cabin** and note the `id` in the response:

```bash
curl -i -X POST http://localhost:8080/api/cabins \
  -H 'Content-Type: application/json' \
  -d '{"name":"QA cabin","sleeps":2,"nightlyRate":100.00}'
```

**2. Book it online.** Replace `CABIN_ID`, and use a new UUID for each booking attempt:

```bash
KEY=$(uuidgen)
curl -i -X POST http://localhost:8080/api/cabins/CABIN_ID/bookings \
  -H 'Content-Type: application/json' \
  -H "Idempotency-Key: $KEY" \
  -d '{"checkIn":"2030-03-10","checkOut":"2030-03-13","guests":2,"guestName":"QA Guest","phone":"0240000000"}'
```

**3. Or book it as the front desk:**

```bash
curl -i -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -d '{"cabinId":CABIN_ID,"checkIn":"2030-03-10","checkOut":"2030-03-13","guests":2,"guestName":"QA Guest","phone":"0240000000"}'
```

**4. Clean up.** Delete the bookings first, then the cabin:

```bash
curl -i -X DELETE http://localhost:8080/api/bookings/BOOKING_ID
curl -i -X DELETE http://localhost:8080/api/cabins/CABIN_ID
```

### 9.5 Test data rules

- Each test creates its own cabin and uses a new `Idempotency-Key`. No test depends on another or on their order.
- Never change or delete the seeded cabins 1 to 3 or bookings 1 and 2.
- Count bookings only inside a cabin the test created: `GET /api/bookings?cabinId=CABIN_ID`.
- An *unknown* cabin or booking is one the test created and then deleted. The history endpoint is the exception, because history outlives deletion: use id `9223372036854775807`.

## 10. What every test checks

**Success responses**

- The status code.
- `Content-Type: application/json` when there is a body. The contract lists success bodies as `*/*`, and the validator does not check a body that is not JSON.
- The body against the pinned contract. A new field that the contract does not declare is accepted, so seasonal pricing fields will not break the suite.
- The promised values, with JsonPath. The contract marks no response field as required, so the validator alone would accept an empty object.
- On every create, a `Location` header whose path is `/api/cabins/{id}` or `/api/bookings/{id}`, and which returns the new resource. Compare the path only (section 6).

**Error responses**

There are two body shapes. Error scenarios check which one is returned. The contract check covers the response only, because the request is wrong on purpose.

| Shape | Fields | Returned for |
|---|---|---|
| **A** (`ApiError`) | `timestamp`, `status`, `error`, `message`, `fields` | Broken validation or business rules, unknown ids, conflicts |
| **S** (Spring default) | `timestamp`, `status`, `error`, `path`; no `message` or `fields` | A path or query id that is not a number, malformed JSON, an unreadable date in a body, a missing `guests` or `sleeps` |

Where a scenario lists a field after **A**, `fields` must contain that key. "Empty" means `fields` is `{}`. Do not assert the wording of messages: the contract does not promise it, and it differs between the old and new endpoints.

## 11. Scenarios

In every table, *valid body* means the matching body from section 9.4. *Malformed JSON* means the body `{`. *Bad id* means `abc`.

### 11.1 Cabins

Tests: `CabinTest` and `CabinErrorTest`, except CAB-TP-001, which is `SmokeTest`.

| ID | Request | Scenario | Status | Expected body |
|---|---|---|---|---|
| CAB-TP-001 | GET `/api/cabins` | List | 200 | Every cabin has an `id` and a `name` |
| CAB-TP-002 | GET `/api/cabins` | List after creating a cabin | 200 | Contains the new cabin |
| CAB-TP-003 | POST `/api/cabins` | Valid body | 201 | The cabin sent, with an `id`; `Location` |
| CAB-TP-004 | POST `/api/cabins` | `nightlyRate` 0 (lowest allowed) | 201 | `nightlyRate` 0; `Location` |
| CAB-TP-005 | POST `/api/cabins` | `name` missing, empty or a single space | 400 | A: `name` |
| CAB-TP-006 | POST `/api/cabins` | `sleeps` 0 | 400 | A: `sleeps` |
| CAB-TP-007 | POST `/api/cabins` | `sleeps` missing | 400 | S |
| CAB-TP-008 | POST `/api/cabins` | `nightlyRate` missing or -1 | 400 | A: `nightlyRate` |
| CAB-TP-009 | POST `/api/cabins` | Malformed JSON | 400 | S |
| CAB-TP-010 | GET `/api/cabins/{id}` | Own cabin | 200 | The cabin created |
| CAB-TP-011 | GET `/api/cabins/{id}` | Unknown cabin | 404 | A: empty |
| CAB-TP-012 | GET `/api/cabins/{id}` | Bad id | 400 | S |
| CAB-TP-013 | PUT `/api/cabins/{id}` | New name, `sleeps` and rate | 200 | The new values; a GET returns them too |
| CAB-TP-014 | PUT `/api/cabins/{id}` | Empty `name` | 400 | A: `name` |
| CAB-TP-015 | PUT `/api/cabins/{id}` | Malformed JSON | 400 | S |
| CAB-TP-016 | PUT `/api/cabins/{id}` | Bad id, valid body | 400 | S |
| CAB-TP-017 | PUT `/api/cabins/{id}` | Unknown cabin, valid body | 404 | A: empty |
| CAB-TP-018 | DELETE `/api/cabins/{id}` | Own cabin | 204 | No body; a GET then returns 404 |
| CAB-TP-019 | DELETE `/api/cabins/{id}` | Unknown cabin | 404 | A: empty |
| CAB-TP-020 | DELETE `/api/cabins/{id}` | Bad id | 400 | S |

### 11.2 Front desk bookings

Tests: `FrontDeskBookingTest` and `FrontDeskBookingErrorTest`.

| ID | Request | Scenario | Status | Expected body |
|---|---|---|---|---|
| FDB-TP-001 | GET `/api/bookings` | No filter, after creating a booking | 200 | Contains the new booking; do not count |
| FDB-TP-002 | GET `/api/bookings?cabinId=` | Own cabin | 200 | Only that cabin's bookings |
| FDB-TP-003 | GET `/api/bookings?cabinId=` | Unknown cabin | 200 | `[]` |
| FDB-TP-004 | GET `/api/bookings?cabinId=` | Bad id | 400 | S |
| FDB-TP-005 | POST `/api/bookings` | Valid body | 201 | The booking sent, with an `id`; `Location` |
| FDB-TP-006 | POST `/api/bookings` | `cabinId`, `checkIn` or `checkOut` missing, one at a time | 400 | A: that field |
| FDB-TP-007 | POST `/api/bookings` | `guestName` or `phone` empty, one at a time | 400 | A: that field |
| FDB-TP-008 | POST `/api/bookings` | `guests` 0 | 400 | A: `guests` |
| FDB-TP-009 | POST `/api/bookings` | `guests` missing | 400 | S |
| FDB-TP-010 | POST `/api/bookings` | `checkOut` equal to, or before, `checkIn` | 400 | A: empty |
| FDB-TP-011 | POST `/api/bookings` | `checkIn` is `10-03-2030` | 400 | S |
| FDB-TP-012 | POST `/api/bookings` | Malformed JSON | 400 | S |
| FDB-TP-013 | POST `/api/bookings` | Unknown cabin | 404 | A: empty |
| FDB-TP-014 | GET `/api/bookings/{id}` | Own booking | 200 | The booking created |
| FDB-TP-015 | GET `/api/bookings/{id}` | Unknown booking | 404 | A: empty |
| FDB-TP-016 | GET `/api/bookings/{id}` | Bad id | 400 | S |
| FDB-TP-017 | PUT `/api/bookings/{id}` | New dates on own booking | 200 | The new values; a GET returns them too |
| FDB-TP-018 | PUT `/api/bookings/{id}` | Each invalid field from FDB-TP-006, FDB-TP-007 and FDB-TP-008 | 400 | A: that field |
| FDB-TP-019 | PUT `/api/bookings/{id}` | `guests` missing | 400 | S |
| FDB-TP-020 | PUT `/api/bookings/{id}` | `checkOut` equal to, or before, `checkIn` | 400 | A: empty |
| FDB-TP-021 | PUT `/api/bookings/{id}` | Bad id, malformed JSON, or `checkIn` is `10-03-2030` | 400 | S |
| FDB-TP-022 | PUT `/api/bookings/{id}` | Unknown booking | 404 | A: empty |
| FDB-TP-023 | PUT `/api/bookings/{id}` | Own booking, unknown cabin in the body | 404 | A: empty |
| FDB-TP-024 | DELETE `/api/bookings/{id}` | Own booking | 204 | No body; a GET then returns 404 |
| FDB-TP-025 | DELETE `/api/bookings/{id}` | Unknown booking | 404 | A: empty |
| FDB-TP-026 | DELETE `/api/bookings/{id}` | Bad id | 400 | S |

### 11.3 Online booking

`POST /api/cabins/{cabinId}/bookings`. Tests: `CabinBookingTest` and `CabinBookingErrorTest`. Retry and overlap scenarios are in section 12.

| ID | Scenario | Status | Expected body |
|---|---|---|---|
| ONB-TP-001 | Valid body, new key, as many guests as the cabin sleeps | 201 | The booking sent, with an `id`; `totalPrice` 300 (3 nights at 100); `Location`; no `Idempotent-Replayed` header |
| ONB-TP-002 | `checkIn` or `checkOut` missing, one at a time | 400 | A: that field |
| ONB-TP-003 | `guestName` or `phone` empty, one at a time | 400 | A: that field |
| ONB-TP-004 | `guests` 0 | 400 | A: `guests` |
| ONB-TP-005 | `guests` missing | 400 | S |
| ONB-TP-006 | `guests` 3 in a cabin that sleeps 2 | 400 | A: `guests` |
| ONB-TP-007 | `checkOut` equal to, or before, `checkIn` | 400 | A: `checkOut` |
| ONB-TP-008 | `Idempotency-Key` missing, blank, or `abc` | 400 | A: `Idempotency-Key` |
| ONB-TP-009 | `checkIn` is `10-03-2030` | 400 | S |
| ONB-TP-010 | Malformed JSON | 400 | S |
| ONB-TP-011 | Bad cabin id | 400 | S |
| ONB-TP-012 | Unknown cabin | 404 | A: empty |

### 11.4 Booking history

`GET /api/booking-history/{bookingId}`. Test: `BookingHistoryTest`.

| ID | Scenario | Status | Expected body |
|---|---|---|---|
| HIS-TP-001 | After an online booking | 200 | `status` ACTIVE; `chargedPrice` equal to the booking's `totalPrice`; one CREATED entry |
| HIS-TP-002 | After a front desk PUT with new dates | 200 | Entries CREATED, UPDATED in that order; `chargedPrice` unchanged |
| HIS-TP-003 | After the booking is deleted | 200 | `status` REMOVED; the last entry is REMOVED |
| HIS-TP-004 | Unknown booking, id `9223372036854775807` | 404 | A: empty |
| HIS-TP-005 | Bad id | 400 | S |

### 11.5 Availability

`GET /api/cabins/{cabinId}/availability?checkIn=&checkOut=`. Test: `AvailabilityTest`. The cabin has one booking, 2030-03-10 to 2030-03-13.

| ID | Scenario | Status | Expected body |
|---|---|---|---|
| AVL-TP-001 | 2030-04-01 to 2030-04-03 | 200 | `available` true; `bookedRanges` empty |
| AVL-TP-002 | 2030-03-10 to 2030-03-13 | 200 | `available` false; the booked range listed; no `guestName` or `phone` anywhere |
| AVL-TP-003 | 2030-03-13 to 2030-03-15 (starts on the check-out day) | 200 | `available` true |
| AVL-TP-004 | Both dates missing | 400 | A: `checkIn` and `checkOut` |
| AVL-TP-005 | One date missing | 400 | A: that field |
| AVL-TP-006 | `checkIn` is `xx` | 400 | A: `checkIn` |
| AVL-TP-007 | `checkOut` equal to `checkIn` | 400 | A: `checkOut` |
| AVL-TP-008 | Unknown cabin | 404 | A: empty |
| AVL-TP-009 | Bad cabin id | 400 | S |

### 11.6 The suite itself

These need no running API.

| Test class | Proves |
|---|---|
| `BaseUrlTest` | The order in which the API address is chosen |
| `ConfigFileTest` | A missing or blank setting stops the run with a clear message |
| `ContractValidatorTest` | An undeclared response field is accepted; a wrong type or an undeclared status is rejected |
| `ResponseContractFilterTest` | For a request that is wrong on purpose, only the response is checked |
| `RequestBodiesTest` | The valid bodies in `src/test/resources/testdata` follow the contract |
| `ErrorBodiesTest` | The checks for error bodies A and S do not accept each other's body |

## 12. The two main promises

Each scenario starts with a new cabin that sleeps 2.

### 12.1 Retry safety: `BookingRetryTest`

**RTY-TP-001 and RTY-TP-002 are the proof.** RTY-TP-001 shows a retry adds nothing. RTY-TP-002 removes the booking first, so the nights are free and the overlap check cannot be what stops a duplicate.

| ID | Test | Steps | Expected |
|---|---|---|---|
| RTY-TP-001 | `retryWithTheSameKeyReturnsTheOriginalAndCreatesNoSecondBooking` | Book online, then send the same request with the same key | Both 201 with the same body and `Location`. `Idempotent-Replayed` is absent, then `true`. The cabin has exactly one booking |
| RTY-TP-002 | `retryAfterTheBookingWasDeletedStillCreatesNothing` | Book online, delete the booking, then send the same request with the same key | 201 with the original body and `Idempotent-Replayed: true`. The cabin has no bookings |
| RTY-TP-003 | `retryAfterAFrontDeskChangeReturnsTheOriginalAnswer` | Book online, change the dates with PUT, then retry | 201 with the original dates. The cabin has one booking, with the changed dates |
| RTY-TP-004 | `sameKeyWithADifferentRequestIsRefusedWith422` | Book online, then send a different `guestName` with the same key | 422, A: empty. The cabin still has one booking, unchanged |
| RTY-TP-005 | `simultaneousCopiesOfOneRequestCreateOneBooking` | Send two identical requests with the same key at the same moment | Both 201 with the same `id`; one has `Idempotent-Replayed: true`. The cabin has one booking |
| RTY-TP-006 | `keyOfARequestRefusedWith409CanBeUsedAgain` | Book 10 to 13 March with one key. Send 11 to 12 March with a second key, then 13 to 15 March with that same second key | 201, then 409, then 201 without `Idempotent-Replayed`. The cabin has two bookings, because a refused request stores no key |

### 12.2 Overlap rejection: `BookingOverlapTest`

The first booking is 2030-03-10 to 2030-03-13. Each later request uses a **new** key.

| ID | Test | Second request | Expected |
|---|---|---|---|
| OVL-TP-001 | `overlappingDatesAreRefusedWith409AndNothingIsStored` | Same dates (10 to 13); inside (11 to 12); around (09 to 14); over the start (09 to 11); over the end (12 to 15) | 409, A: empty, each time. The cabin still has one booking |
| OVL-TP-002 | `onlineBookingOverAFrontDeskBookingIsRefusedWith409` | Same dates, where the front desk made the first booking | 409, A: empty. The cabin still has one booking |
| OVL-TP-003 | `checkInOnAnotherGuestsCheckOutDayIsAllowed` | 13 to 15 | 201. The cabin has two bookings |
| OVL-TP-004 | `checkOutOnAnotherGuestsCheckInDayIsAllowed` | 08 to 10 | 201. The cabin has two bookings |
| OVL-TP-005 | `simultaneousOverlappingRequestsLetOnlyOneThrough` | No first booking: two requests for the same dates at the same moment, with different keys | One 201 and one 409. The cabin has one booking |

**OVL-TP-001 is the proof** that an overlap is refused. OVL-TP-003 and OVL-TP-004 show the rule is not too strict.

## 13. Known findings

`KnownFindingsTest` covers all four. They are of two kinds.

**Defects.** The brief or the contract forbids them, so the test asserts the correct behaviour and **fails until the API is fixed**.

| ID | Finding | How to see it | Expected | Today's result |
|---|---|---|---|---|
| F1 | **The front desk can double-book a cabin.** The old POST and PUT do not check for overlaps | POST `/api/bookings` for dates already booked, or PUT a booking onto them | 409, and nothing is stored or changed | 201 for POST, 200 for PUT |
| F4 | The history breaks the contract for front desk bookings | GET the history of a booking made with POST `/api/bookings` | A body that follows the contract, where `chargedPrice` is a `number` | `chargedPrice` is `null` |

**Documented limits.** The API's design note accepts them, so the test asserts today's result. It passes while the limit exists and fails if the limit changes.

| ID | Finding | How to see it | Today's result |
|---|---|---|---|
| F2 | The front desk can book more guests than the cabin sleeps | POST or PUT with `guests` 9 in a cabin that sleeps 2 | 201 for POST, 200 for PUT |
| F3 | Repeating a front desk POST creates a second booking | Send the same POST `/api/bookings` twice | 201 twice; the cabin has two bookings |

F3 is a duplicate booking, which the brief also names. It stays a limit because the front desk request carries no key, so the API cannot tell a retry from a second booking made on purpose. An exact repeat is also an overlap, so the F1 failure already covers it, and fixing F1 will stop it.

F1 to F3 come from `BookingService`, which only checks that the cabin exists and that check-out is after check-in. F4 is a difference between the code and `openapi.json`.

**When F1 is fixed:**

- The contract must list 409 for the old POST and PUT, and the pinned copy must be updated. Until then F1 fails with `Response status 409 not defined`.
- F3 will fail, because a repeated booking is also an overlap. Review it and change its expected result.

## 14. Not covered

| Not covered | Reason |
|---|---|
| Expiry of an `Idempotency-Key` after 24 hours | It needs a day's wait or a changed clock. The API's own unit tests cover it |
| Restarts, or more than one running instance | See section 6 |
| Load and performance | Outside the brief |
| 405, 415 and unknown paths | Not in the contract |
| Wording of error messages | Not promised by the contract |
| Seasonal pricing rules | Not in the API yet |

## 15. Stakeholders and reporting

| Reader | What they read | Where |
|---|---|---|
| Lodge manager | The expected failures, whether anything else failed, the HTML report | CI job summary and the report on GitHub Pages |
| Front desk | Known findings that affect daily bookings | Section 13, passed on by the manager |
| API developers | The failed test with its recorded request and response | Report artifact |
| QA engineers | This plan, the full results | This repository and the results artifact |

**How a failure reaches them:**

1. A failed test turns the CI run red. The results and report are still attached, and the report is still published. Because of F1 and F4 the run is red today, so read the job summary: it lists the expected failures and says separately whether anything else failed.
2. GitHub notifies the person whose push started the run, depending on their notification settings.
3. If anything else failed, that person follows section 16 and raises a defect with the API developers.
4. That person tells the manager if a booking can be duplicated or overlapped. The manager gets no automatic message, but can read the report on GitHub Pages without a GitHub login.

## 16. When a test fails

1. Read "Other failures" in the CI job summary. If it says "Nothing else failed", only F1 and F4 failed, as expected. For a local run, compare the failed tests with section 13.
2. If many tests fail, check that the API answers at `BASE_URL` and did not restart during the run.
3. Open each other failed test in the Allure report or in `target/surefire-reports`, and compare the recorded request and response with the scenario in this plan.
4. If the response differs from this plan, report it as a defect in the API. Do not weaken, skip or disable the test.
5. If F1 or F4 passes, or fails with a different message, the API may have been fixed. The summary lists it under "Known findings that did not fail as expected". Review section 13, then update it together with `docs/known-findings.md` and the list in `scripts/write-summary.sh`.
6. If F2 or F3 fails, a documented limit has changed. Review section 13, then update it together with `docs/known-findings.md` and the test.
