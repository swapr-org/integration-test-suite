# integration-test-suite

HTTP-level end-to-end tests for swapr, run against the deployed QA services. Java 25, JUnit 5 (Jupiter), RestAssured.

## Layout

| Module | Role |
|---|---|
| `shared` | Configuration, the list of known services, warm-up, Supabase test users, cleanup and request helpers. Main code only. |
| `user-service-tests` | End-to-end tests for user-service. |
| `listing-service-tests` | End-to-end tests for listing-service. |
| `trade-service-tests` | End-to-end tests for trade-service. Empty for now. |
| `chat-service-tests` | End-to-end tests for chat-service. |
| `feed-service-tests` | End-to-end tests for feed-service. |

A test lives in the module of the service whose endpoint triggers the behaviour. It may call other services' endpoints for setup and assertions.

## Settings

Every setting is read from an environment variable first, then from a `.env` file in the suite's root folder.

| Setting | Required | Meaning |
|---|---|---|
| `USER_SERVICE_URL` | yes | QA base URL of user-service. |
| `LISTING_SERVICE_URL` | yes | QA base URL of listing-service. |
| `TRADE_SERVICE_URL` | yes | QA base URL of trade-service. |
| `CHAT_SERVICE_URL` | yes | QA base URL of chat-service. |
| `FEED_SERVICE_URL` | yes | QA base URL of feed-service. |
| `SUPABASE_URL` | yes | QA Supabase project URL. |
| `SUPABASE_PUBLISHABLE_KEY` | yes | Supabase publishable key, used for password sign-in. |
| `SUPABASE_SECRET_KEY` | yes | Supabase secret key, used for the admin API. Secret. |
| `INTERNAL_TOKEN` | no | QA internal token, sent as `X-Internal-Token` by internal endpoint requests and internal user data deletions. Secret. Without it a run that needs an internal deletion fails in cleanup. Not needed for the deletions of a service on `localhost`, which are skipped. |
| `WARMUP_TIMEOUT_SECONDS` | no | How long warm-up waits for every service to report healthy. Default 180. |
| `RUN_ID` | no | Tags test user emails. CI sets it to `<run id>-<run attempt>`; locally it is `local`. |

A required setting that is missing fails the run with a message naming it.

## Running locally

1. Copy `.env.example` to `.env` and fill in the values from the QA Supabase project and the QA Render service. `.env` is gitignored; never commit it.
2. Set `JAVA_HOME` to a JDK 25.
3. From the suite's root folder:
   - all modules: `./mvnw verify`
   - some modules: `./mvnw verify -pl <module>[,<module>] -am`, for example `./mvnw verify -pl user-service-tests -am`

Always run from the root folder, so `shared` is built first and `.env` is found.

The console shows every test by name with its result. Reports are written to `<module>/target/surefire-reports/`.

## What happens in a run

- **Warm-up:** before the first test class in each module, the suite polls every known service's `/actuator/health` in parallel until each returns 200 with status `UP`. If any service doesn't within `WARMUP_TIMEOUT_SECONDS`, every test in that module fails with a message naming each failing service and its last status or error.
- **Test users:** `TestUsers.create()` creates a confirmed Supabase user with email `e2e+<runId>-<random>@example.com`, signs it in and returns its ID, email and access token. `Requests.spec(Service.USER_SERVICE, user)` returns a RestAssured request specification acting as that user; `Requests.spec(Service.USER_SERVICE)` returns an anonymous one.
- **Cleanup:** when every test in a module has finished, whatever the results, each user the module created is cleaned up in two steps:
  1. **User data:** for every `Service` with a user data deletion, the suite calls `DELETE` on its path, removing what the user owns in that service. A public deletion is called as the user; an internal one is called with `X-Internal-Token` and the user's ID in the path, without the user's token. Internal deletions exist only under the `qa` profile.
  2. **Supabase user:** the user is then deleted from Supabase, even if a data deletion failed. A 404 counts as deleted.

  A deletion gets up to 3 attempts, 2 seconds apart, after a connection error, a timeout or a 5xx response. Any other unexpected status fails at once.

  Two kinds of data deletion are skipped without failing the run:
  - **Local services:** internal deletions for a service whose base URL has the host `localhost`, decided per service and logged once per module. Photo files of a local listing-service may remain in the QA bucket.
  - **Users that never signed in:** they own no data, so only the Supabase user is deleted.

  Every deletion is attempted whatever fails on the way. If any failed, or `INTERNAL_TOKEN` is missing for an internal deletion, the run fails, even when every test passed, and the console lists each failure with the service or Supabase, the user's ID and the cause. A summary line counts the data deletions, the skipped ones and the user deletions.

## GitHub Actions

The workflow `.github/workflows/e2e.yml` has three triggers:

- **Manual dispatch:** choose `all` (the default), or untick it and choose single modules. Choosing nothing fails the run with a clear message.
- **Reusable workflow call:** another repo's pipeline runs every module and gets the suite's result as its job's result. The suite always runs its own `main` branch.

  ```yaml
  jobs:
    e2e:
      uses: <org>/integration-test-suite/.github/workflows/e2e.yml@main
      secrets: inherit
  ```

- **Schedule:** every Monday at 06:00 UTC, running every module.

Surefire reports are uploaded as a run artifact named `surefire-reports-<run id>-<run attempt>` on every run, pass or fail.

### One-off setup

Create these at the GitHub org level from the QA Supabase project and the QA Render service:

- org secret `SUPABASE_SECRET_KEY`;
- org variables `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, `USER_SERVICE_URL`, `LISTING_SERVICE_URL` and `TRADE_SERVICE_URL`.
- org variables `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, `USER_SERVICE_URL`, `LISTING_SERVICE_URL` and `CHAT_SERVICE_URL`.
- org variables `SUPABASE_URL`, `SUPABASE_PUBLISHABLE_KEY`, `USER_SERVICE_URL`, `LISTING_SERVICE_URL` and `FEED_SERVICE_URL`.

The suite repo stays public, so any org repo can call its workflow.

## Adding a service

1. Add an entry to `Service` in `shared`, with the service's name and its URL setting, `<SERVICE>_SERVICE_URL`.
2. Add a `<service>-tests` module with the same `pom.xml` shape as `user-service-tests`, and list it in the root `pom.xml`.
3. Add the URL setting to `.env.example`, this README, the org variables and the `Run` step's `env` in the workflow.
4. Add a boolean dispatch input for the module and map it in the workflow's `Build arguments` step.
5. If the service stores user data, set its user data deletion path on its `Service` entry: a public one, or an internal one that the service enables only under the `qa` profile. Without it the suite leaves that service's test data behind.
