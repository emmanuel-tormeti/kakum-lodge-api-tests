# Test note

What the suite proves, why it is built this way, and what it leaves out. The scenarios are in the [test plan](test-plan.md).

## The run is red today, on purpose

The manager asked for a suite that fails loudly when a booking can be duplicated, an overlap can slip through, or an endpoint breaks its contract. The API does two of these today, so the tests for F1 and F4 fail. See the [known findings](known-findings.md).

No test is skipped or allowed to fail. So that a new problem is not lost in a red run, the [CI job summary](../README.md#results-in-github-actions) lists it separately.

## What proves the main promises

| Promise | Strongest test | Why |
|---|---|---|
| An online retry never books twice | RTY-TP-002 | The first booking is deleted before the retry, so the nights are free. Only the key can stop a duplicate |
| An online overlap is refused | OVL-TP-001 | Five kinds of overlap, each answered with 409 and nothing stored |
| The overlap rule is not too strict | OVL-TP-003, OVL-TP-004 | Back-to-back stays are allowed |
| The front desk cannot double-book | F1 | **Fails: the API does not keep this promise** |

Every retry and overlap test was shown to fail, first with a wrong input and then with a real duplicate booking added. F1 was shown to pass against a stand-in for a fixed API whose contract lists 409, and F4 against one that returns a price.

## Choices

- **Contract and values are both checked.** The contract marks no response field as required, so the validator alone would accept an empty object. Tests also assert the values.
- **New response fields are accepted.** Seasonal pricing may add some, and that should not fail the suite.
- **Each test makes its own cabin and removes it.** Seeded data is never touched. If the cleanup fails, the test fails.
- **CI tests the deployed API.** It stands in for a company staging environment, and should stay up until about mid-January 2027. Clearing the repository variable `BASE_URL` makes CI build the tag `lab-baseline` instead.
- **F2 and F3 assert today's behaviour.** The API documents them as limits. F3 is a duplicate booking, so the known findings explain [why it is not a defect](known-findings.md#f3-a-repeated-front-desk-request-creates-a-second-booking).

## Limits of the suite

- **Timing:** the two simultaneous tests send one pair of requests per run, so a rare timing fault could be missed.
- **The API version is pinned by a tag.** When CI builds the API itself, it uses the tag `lab-baseline`, because the secret scan mistook the full commit id for a key. A tag can be moved, so this is weaker than a commit id.
- **The report contacts Google Analytics when it is opened.** Allure 3.34.1 does this and has no working setting to stop it. It sends the Allure version, a report id and the report type.
- **Not tested:** see section 14 of the [test plan](test-plan.md).
