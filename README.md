# Kakum Lodge API tests

[![API tests](https://github.com/emmanuel-tormeti/kakum-lodge-api-tests/actions/workflows/api-tests.yml/badge.svg?branch=main)](https://github.com/emmanuel-tormeti/kakum-lodge-api-tests/actions/workflows/api-tests.yml?query=branch%3Amain)

The badge shows failing on purpose while the API has two [known findings](docs/known-findings.md): the front desk can double-book a cabin (F1), and the history of a front desk booking breaks the contract (F4).

Automated tests for the [Kakum Lodge booking API](https://github.com/emmanuel-tormeti/kakum-lodge-api), covering all 13 operations. Built with JUnit, REST Assured, an OpenAPI validator and Allure.

## Run it

You need:

- JDK 21 or later, with `JAVA_HOME` set
- Docker, Git and curl
- port 8080 free

Maven is downloaded for you. On Windows, use `mvnw.cmd` instead of `./mvnw`.

**1. Start the API** from the folder that contains this repository. The tag `lab-baseline` is on commit `4ed2c80`, the version under test:

```bash
git clone --branch lab-baseline https://github.com/emmanuel-tormeti/kakum-lodge-api.git
docker build -t kakum-lodge-api kakum-lodge-api
docker run --rm -d --name kakum-lodge-api -p 8080:8080 kakum-lodge-api
curl http://localhost:8080/api/cabins
```

The API is ready when the last command returns a list of cabins. Repeat it if the connection is refused. To reset the data, run `docker stop kakum-lodge-api`, then the same `docker run` command.

**2. Run the suite** from the root of this repository:

```bash
./mvnw clean test
```

**3. Check the result.** Until F1 and F4 are fixed, expect `BUILD FAILURE` with this count:

```text
Tests run: 137, Failures: 2, Errors: 1, Skipped: 0
```

The two failures are F1 and the error is F4. Any other failure is new: follow [When a test fails](docs/test-plan.md#16-when-a-test-fails).

Results are written to `target/allure-results` and `target/surefire-reports`.

### Run one test class

```bash
./mvnw clean test -Dtest=SmokeTest
```

### Test another API

Set `BASE_URL` as a system property or an environment variable:

```bash
./mvnw clean test -DBASE_URL=http://localhost:9090
BASE_URL=http://localhost:9090 ./mvnw clean test
```

The system property is used first, then the environment variable, then `http://localhost:8080`. A blank value counts as not set.

To test the deployed API, which needs no Docker or local API:

```bash
./mvnw clean test -DBASE_URL=https://kakum-lodge-api-production.up.railway.app
```

Expect the same count. The deployed API runs on a free Railway trial, so it may be asleep, restart during a run, or stop when the trial ends. If many tests fail, open `/api/cabins` at that address, wait for the list of cabins, then run the suite again.

### Run the suite in Docker

On Linux:

```bash
docker build -t kakum-lodge-api-tests .
docker run --rm --network host -e BASE_URL=http://localhost:8080 kakum-lodge-api-tests
```

## Try the endpoints in Postman

Import `postman/kakum-lodge.postman_collection.json` and run the whole collection from top to bottom, because later requests use the cabin made by the first. It deletes what it creates. For another address, change the collection variable `baseUrl`.

With Node installed, it also runs without Postman:

```bash
npx newman@6.2.3 run postman/kakum-lodge.postman_collection.json
```

Three checks fail until F1 and F4 are fixed.

## Results in GitHub Actions

The suite runs on every push, from its Docker image. A failed test fails the run, and the results are published either way:

- **Job summary:** the expected failures, and whether anything else failed.
- **HTML report:** an artifact of every run. The latest run on `main` is also on [GitHub Pages](https://emmanuel-tormeti.github.io/kakum-lodge-api-tests/).

A [sample report](docs/sample-report/index.html) from one run is kept here. Download it and open it in a browser.

CI currently tests the deployed API, because the repository variable `BASE_URL` holds its address. CI waits up to about 5 minutes for the API to answer. Clear the variable to make CI build and start the API itself from the tag `lab-baseline`, for example if the deployed API is no longer available.

## Documents

- [Test plan](docs/test-plan.md): scope, risks and every scenario
- [Known findings](docs/known-findings.md): what is wrong in the API, and how to fix it
- [Test note](docs/test-note.md): what the suite proves, and its limits

## Where things are

| Path | Contents |
|---|---|
| `src/test/java/.../apitests` | Tests by feature: `cabins`, `frontdesk`, `onlinebooking`, `history`, `availability` |
| `src/test/java/.../apitests/{client,contract,support,config}` | Shared code |
| `src/test/resources` | Settings, request bodies and the pinned contract |
| `postman` | The Postman collection |
| `scripts/write-summary.sh` | The CI job summary, with the list of expected failures |
