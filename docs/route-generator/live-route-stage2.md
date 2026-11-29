# Live route stage 2

Copy into the existing repository on feature/route-generator after stage 1. Uses the existing API and CSRF helper, shared authentication, and existing graph CSS. The Java generate endpoint supplies complete scoped order and eligibility; JavaScript positions nodes and optionally hides completed entries from the displayed route. No client-side graph algorithm decides eligibility or valid prerequisites. Prerequisite changes call the existing server endpoints. Topic progress is read-only in this stage. No schema or backend changes. Original mock and read-only pages remain unchanged.

Verify in the browser using a test account: open Learning Route, create a prerequisite between two test topics, verify direction and eligibility, then attempt the reverse and expect rejection. Refresh and confirm the edge persists. Remove a test edge when no longer needed.

Client syntax and package integrity checked; full browser and server regression tests are pending. Existing graph renderer is intended for normal coursework-sized graphs, not large benchmark graphs.
