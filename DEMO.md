# Three-minute demo checklist

1. Show Java 21 (`java -version`) and run `mvnw.cmd verify` on Windows or `./mvnw verify` on Linux/macOS.
2. Start the application and show `/actuator/health` returning UP.
3. Import the included Postman collection. Run Create book and Create member; their IDs are saved automatically.
4. Run List books, Get book and Update book. Show the search/page query.
5. Run Borrow book. Show 201, Location, dueAt, and the reduced available copies in Get book.
6. Borrow up to the configured tier limit, then show the next request returning 409.
7. Return the loan and show copies increasing. Return the same loan again to show 409.
8. Send the Invalid book request and show 400 with field errors.
9. Show Missing book returning 404. Return every outstanding loan before deleting the book/member; successful deletes return 204.
10. Explain the controller/service/repository folders and environment variables. Optionally restart with LOAN_LIMIT_BASIC=1 and show the changed behavior.

Use fictional member data. Upload your recording to YouTube (unlisted is fine) or Loom and submit its actual URL.

Project title: Library Catalog REST Service
Description: Java 21 and Spring Boot 3 REST API for books, members and loans, with configurable tier limits, in-memory repositories, validated requests, RFC 9457 errors, fixed-clock tests and Actuator health monitoring.
