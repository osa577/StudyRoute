# Live academic workspace — stage 1

- New live Subjects & Topics page; mock pages are untouched.
- Shared shell adds only live Subjects & Topics navigation. Learning Route remains pending on live sidebar until the interactive route integration.
- Existing REST endpoints perform all subject/topic CRUD operations. No mock fallback.
- A fresh Spring Security CSRF token is obtained for each write. RouteSessionGuard takes the student identity from the shared authenticated security context; the shared filter chain validates CSRF. Do not remove that filter chain.
- RouteGeneratorApiTest now runs the real shared security filter and uses separate CSRF tokens per test session. Existing business/ownership tests are retained.

Verification on local development database only: run `./mvnw.cmd -Dtest=RouteGeneratorApiTest test` from backend, then start the server and use the dashboard's Subjects & Topics link. Create a disposable subject and topic, edit them, then delete the topic before deleting its subject. Existing Progress Testing records should remain intact. Do not run against a shared or production database.

Interactive graph, prerequisite editing, route generation and shared progress writes are next-stage work. No database migration is included.
