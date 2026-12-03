# Design note

Controllers own HTTP routes, status codes and Jakarta validation on request DTO records. Responses are immutable domain records or a paged response record; no persistence implementation is exposed. CatalogService owns inventory, identity uniqueness, tier limits, delete guards, borrowing and returns. CatalogRepository is an interface; InMemoryCatalogRepository uses three ConcurrentHashMaps. A database implementation can replace it later.

A single synchronized service monitor protects compound operations across maps. ConcurrentHashMap alone cannot make checking a member limit, decrementing a book and inserting a loan atomic. Every service read/write uses the same monitor, ensuring consistent snapshots and preventing overselling and double-return increments within one process. This deliberately favors correctness over throughput for a small in-memory assignment. A database version should use transactions and appropriate row locking instead.

LoanProperties is a validated ConfigurationProperties record. Limits and duration come from environment-backed YAML values. An injected UTC Clock makes due dates deterministic in tests. Existing due dates do not change when configuration changes. Each restart clears all state by design.

One RestControllerAdvice maps domain exceptions to 404/409 Problem Details. Spring request validation, malformed payload and parameter failures become safe 400 Problem Details, including an errors object. Request validation associates messages with fields without echoing submitted values. Unexpected errors are logged server-side and receive a generic 500; no implementation details are returned. Framework HTTP errors retain their status codes and headers.

ISBN checksum validation is stricter than a 13-digit regex alone. Email uniqueness is case-insensitive. Zero copies is valid because a catalog can contain an out-of-stock book; borrowing requires positive availability. PUT copiesAvailable refers to shelf stock, and active loans are tracked separately. Deleting resources with active loans or downgrading below the current active count is rejected. Returned loans retain historical IDs after catalog deletion.

The service is production-shaped, not production-ready: there is intentionally no database, authentication, distributed lock, or durability. Deployment with multiple independent instances is not supported.
