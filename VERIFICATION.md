# Verification results

Verified on 1 December 2026 using JDK 21 and Maven Wrapper 3.9.11.

`./mvnw verify`: **BUILD SUCCESS**. 20 tests passed, zero failures, zero errors, zero skipped.
The build environment used a temporary Maven proxy settings file and its trusted certificate store for dependency downloads; these machine-specific settings are not included or required on a normal internet connection.

| Test suite | Tests | Failures | Errors |
|---|---:|---:|---:|
| CatalogIntegrationTest | 3 | 0 | 0 |
| ApiWebMvcTest | 8 | 0 | 0 |
| LoanServiceTest | 9 | 0 | 0 |

The packaged executable JAR was also started with the `prod` profile, `LOAN_LIMIT_BASIC=1`, and `LOAN_DURATION_DAYS=7`. Live HTTP checks passed for:
- Actuator health: 200 and UP.
- Book/member creation: 201.
- Borrowing: copies decreased and due date was exactly seven days later.
- Second active BASIC loan: 409, confirming the environment variable changed behavior.
- Return: stock restored; duplicate return: 409.
- Invalid title and negative copies: 400 with field errors.
- Case-insensitive search and pagination.
- Book update: 200; book/member deletion: 204; missing book: 404.

The bundled JAR is the output of the verified build. Rebuild after editing source. No GitHub repository, public deployment, or demo video has been published by this ZIP creation.

## Cloud-ready package recheck (2026-12-03)

The included runnable JAR was started under Java 21 with the production profile and a non-default `PORT`. The smoke check fetched the home page and its assets, then used the page's JavaScript with a small DOM test harness to call the running API. It confirmed health UP, creation of a sample book and two members, successful borrow (201), rejection of a second borrower (409), a successful return and one copy available, plus a field-level validation error (400). Reproduce with `node scripts/smoke-test.mjs http://localhost:8080` (Node.js 20 or newer) against a running instance. The check creates synthetic records; use it only on your demo instance.

The Java code and bundled dependencies are unchanged from the original package. The new static files were added to the previously built JAR. A fresh Maven test run could not download dependencies in this workspace. The original test results above are not a fresh run. The Dockerfile builds from source and runs the Maven tests on the hosting service. No cloud deployment or public URL is asserted in this archive.
