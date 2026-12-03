# Library Catalog REST Service

Java 21 · Spring Boot 3.5.8 · Maven Wrapper · In-memory storage

## Quick run from the downloadable ZIP
The downloadable ZIP includes the compiled JAR in `dist/`. It is not checked into this source repository; if you cloned GitHub, use the build steps below first.

Install Java 21, extract the whole ZIP, and double-click `start.cmd` on Windows.
On Linux/macOS run `sh start.sh`. Alternatively:
```bash
java -jar dist/library-catalog-1.0.0.jar
```
Then open http://localhost:8080/ for the interactive demo or http://localhost:8080/actuator/health for the health check. The prebuilt JAR needs no Maven downloads. To change Java source, use the build steps below and run the newly built JAR in `target/`.

## Build from source (Windows)
1. Install a **JDK 21** and ensure `java -version` shows 21. Set `JAVA_HOME` to the JDK folder if needed.
2. Extract this ZIP and open a terminal inside `library-catalog` (the folder containing `pom.xml`).
3. In PowerShell run:
```powershell
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
```
4. Open http://localhost:8080/actuator/health — it should show `{"status":"UP"}`.

The first build needs internet access to download Maven and dependencies. No separate Maven installation or database is required. The service starts empty. All data resets on restart. The home page is a small live API walkthrough; Postman and curl can still call the backend directly.

## Linux / macOS
```bash
chmod +x mvnw
./mvnw verify
./mvnw spring-boot:run
```
Run the packaged service after building:
```bash
java -jar target/library-catalog-1.0.0.jar --spring.profiles.active=prod
```

## Endpoints
| Method | Path | Success |
|---|---|---|
| POST | /api/v1/books | 201 + Location |
| GET | /api/v1/books?page=0&size=20&search=clean | 200 |
| GET | /api/v1/books/{id} | 200 |
| PUT | /api/v1/books/{id} | 200 |
| DELETE | /api/v1/books/{id} | 204 |
| POST | /api/v1/members | 201 + Location |
| GET | /api/v1/members?page=0&size=20&search=sample | 200 |
| GET | /api/v1/members/{id} | 200 |
| PUT | /api/v1/members/{id} | 200 |
| DELETE | /api/v1/members/{id} | 204 |
| POST | /api/v1/loans | 201 + Location |
| GET | /api/v1/loans/{id} | 200 |
| POST | /api/v1/loans/{id}/return | 200 |
| GET | /actuator/health | 200 |

IDs are UUIDs. PUT replaces all editable fields. Lists use zero-based pages, size 1–100, and a case-insensitive `search` substring (maximum 200 characters). Books search title/author/ISBN; members search name/email/tier. Results are sorted by name/title and then ID. Page responses contain `content`, `page`, `size`, `totalElements`, and `totalPages`.

## Example curl walkthrough
The commands below use Bash syntax. On Windows use Git Bash, or import `postman/Library-Catalog.postman_collection.json` into Postman. Postman automatically saves IDs from successful create responses.

Create a book:
```bash
curl -i -X POST http://localhost:8080/api/v1/books  -H 'Content-Type: application/json'  -d '{"title":"Clean Code","author":"Robert Martin","isbn":"9780132350884","publicationYear":2008,"copiesAvailable":3}'
```
Create a member:
```bash
curl -i -X POST http://localhost:8080/api/v1/members  -H 'Content-Type: application/json'  -d '{"name":"Sample Reader","email":"sample@example.com","tier":"BASIC"}'
```
Copy the IDs returned above into these variables:
```bash
BOOK_ID='replace-with-book-id'
MEMBER_ID='replace-with-member-id'
curl -i -X POST http://localhost:8080/api/v1/loans  -H 'Content-Type: application/json'  -d "{\"bookId\":\"$BOOK_ID\",\"memberId\":\"$MEMBER_ID\"}"
LOAN_ID='replace-with-loan-id'
curl -i -X POST "http://localhost:8080/api/v1/loans/$LOAN_ID/return"
curl -i "http://localhost:8080/api/v1/books?search=clean&page=0&size=10"
curl -i "http://localhost:8080/api/v1/members?search=sample"
curl -i "http://localhost:8080/api/v1/books/$BOOK_ID"
curl -i "http://localhost:8080/api/v1/members/$MEMBER_ID"
curl -i "http://localhost:8080/api/v1/loans/$LOAN_ID"
```
Update and delete:
```bash
curl -i -X PUT "http://localhost:8080/api/v1/books/$BOOK_ID"  -H 'Content-Type: application/json'  -d '{"title":"Clean Code","author":"Robert Martin","isbn":"9780132350884","publicationYear":2008,"copiesAvailable":4}'
curl -i -X PUT "http://localhost:8080/api/v1/members/$MEMBER_ID"  -H 'Content-Type: application/json'  -d '{"name":"Sample Reader","email":"sample@example.com","tier":"PREMIUM"}'
curl -i -X DELETE "http://localhost:8080/api/v1/books/$BOOK_ID"
curl -i -X DELETE "http://localhost:8080/api/v1/members/$MEMBER_ID"
```

## Configuration and profiles
`application.yml` includes `dev` (default) and `prod` profiles.

| Environment variable | Default | Meaning |
|---|---|---|
| LOAN_LIMIT_BASIC | 2 | Active loans allowed for BASIC |
| LOAN_LIMIT_PREMIUM | 5 | Active loans allowed for PREMIUM |
| LOAN_DURATION_DAYS | 14 | Loan duration in 24-hour days |
| SPRING_PROFILES_ACTIVE | dev | Profile selection |
| PORT | 8080 | HTTP port |

Change limits **without rebuilding**, then restart the process. Configuration is read at startup, not hot-reloaded.
```bash
LOAN_LIMIT_BASIC=1 LOAN_DURATION_DAYS=7 ./mvnw spring-boot:run
```
PowerShell:
```powershell
$env:LOAN_LIMIT_BASIC="1"
$env:LOAN_DURATION_DAYS="7"
.\mvnw.cmd spring-boot:run
```
After creating a book with multiple copies and a BASIC member, the second concurrent active loan returns 409 with this configuration. Invalid limits (zero/negative) fail startup.

## Rules and errors
- ISBN must contain exactly 13 digits with a valid ISBN-13 checksum. ISBNs and normalized member emails must be unique.
- Names/titles/authors cannot be blank; email must be valid; tier is BASIC or PREMIUM.
- Publication year is 1–9999. Copies available is 0–1,000,000: **zero is allowed to represent an unavailable book**; negative values are rejected.
- Updating `copiesAvailable` sets current shelf inventory; outstanding loans remain unchanged and add one copy when returned.
- No stock, tier limit reached, duplicate ISBN/email, repeated return, active-loan deletion, and invalid tier downgrade return 409.
- Missing resources return 404; invalid fields, JSON, IDs or pagination return 400.
- Every loan has UTC borrow/due/return timestamps. A return releases the member's active-loan slot.
- Historical returned loans remain retrievable after a book/member is deleted.

Validation responses use `application/problem+json` (RFC 9457):
```json
{"type":"about:blank","title":"Bad Request","status":400,"detail":"Request validation failed","instance":"/api/v1/books","errors":{"title":["must not be blank"]}}
```
No rejected values, stack traces, or internal class names are returned. Malformed JSON/type errors have a safe `body` or parameter error. Unexpected failures return a generic 500.

## Tests
`./mvnw verify` runs service unit tests, MVC slice tests, and full-context integration tests. Coverage includes fixed-clock due dates, tier limits, no stock, returns, double return, protected deletes, tier downgrade, concurrent borrowing, validation, 201/204/400/404/409, configuration overrides, full borrow/return lifecycle, and actuator health.

## GitHub submission
Create an empty GitHub repository, then from this folder:
```bash
git init
git add .
git commit -m "Build library catalog REST service"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/library-catalog.git
git push -u origin main
```
Submit that actual repository URL and a demo video link. See `DEMO.md` for a recording checklist and `DESIGN.md` for the design note.

## Cloud deployment
See [CLOUD.md](CLOUD.md) for Docker setup, cloud deployment, and verification of the public link.

## Scope
This assignment has no authentication or database. Do not expose real member information on a public deployment. Only health/info actuator endpoints are exposed. Secrets are not needed or included. Single-instance operation only; persistence and distributed coordination belong to the next block.
