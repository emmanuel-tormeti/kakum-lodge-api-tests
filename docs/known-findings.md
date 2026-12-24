# Known findings

Found in kakum-lodge-api at commit `4ed2c80`. All four are tested by `KnownFindingsTest`.

| ID | Finding | Kind | Test today |
|---|---|---|---|
| F1 | The front desk can double-book a cabin | Defect | **Fails** (2 tests) |
| F2 | The front desk can book more guests than a cabin sleeps | Documented limit | Passes |
| F3 | A repeated front desk request creates a second booking | Documented limit | Passes |
| F4 | The history of a front desk booking breaks the contract | Defect | **Fails** (1 test) |

- **Defect:** the brief or the contract forbids it. The test asserts the correct behaviour, so it fails, and the whole run with it, until the API is fixed.
- **Documented limit:** the API's [design note](https://github.com/emmanuel-tormeti/kakum-lodge-api/blob/main/docs/api-design.md#known-limits) accepts it. The test asserts today's behaviour, so it fails if that changes.

The design note lists F1 as a limit too. It is a defect here because the brief says the suite must fail if an overlap can slip through.

## F1: the front desk can double-book a cabin

**Effect:** two guests can hold the same cabin on the same nights.

| Request | Expected | Actual |
|---|---|---|
| `POST /api/bookings` for dates already booked | 409, nothing stored | 201, a second booking is stored |
| `PUT /api/bookings/{id}` onto dates already booked | 409, booking unchanged | 200, both bookings hold the same dates |

**Cause:** `BookingService` checks that the cabin exists and that check-out is after check-in. It does not look for overlaps. The online endpoint does.

**To fix:**

1. Add the overlap check to both operations in the API.
2. List 409 for both in the API's `openapi.json`, then copy that file to `src/test/resources/openapi.json`. Without this step, F1 still fails with `Response status 409 not defined`.
3. Review F3 and change its expected result. Its test will fail, because a repeated booking is also an overlap.

## F2: the front desk can book more guests than a cabin sleeps

**Effect:** a cabin that sleeps 2 can be booked for 9 guests, with POST (201) or PUT (200). The online endpoint refuses this with 400.

**Cause:** `BookingService` does not compare the guests with what the cabin sleeps.

## F3: a repeated front desk request creates a second booking

**Effect:** sending the same `POST /api/bookings` twice, for example after a lost connection, answers 201 both times and stores two bookings. The online endpoint never books twice on a retry.

**Cause:** the front desk endpoint has no `Idempotency-Key`, and `BookingService` does not look for overlaps.

**Why it is not listed as a defect:** F3 is a duplicate booking, which the brief also names. It stays a limit because the front desk request carries no key, so the API cannot tell a retry from a second booking made on purpose. An exact repeat is also an overlap, so the F1 failure already covers it, and fixing F1 will stop it.

## F4: the history of a front desk booking breaks the contract

**Effect:** a client that trusts the contract can fail when it reads the price.

| Request | Expected | Actual |
|---|---|---|
| `GET /api/booking-history/{bookingId}` for a front desk booking | `chargedPrice` is a `number`, or is left out | `chargedPrice` is `null` |

**Cause:** the API records no price for front desk bookings, but `openapi.json` does not allow `null`.

**To fix:** leave the field out, record a price, or allow `null` in the contract. For the last one, copy the changed `openapi.json` to `src/test/resources/openapi.json`.

## After a fix

Update this file, section 13 of the [test plan](test-plan.md), and the list of expected failures in `scripts/write-summary.sh`.
