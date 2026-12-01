# Live progress controls (Stage 3)

Requires Stage 1 and Stage 2. Uses the existing authenticated PATCH /api/v1/topics/{topicId}/progress endpoint. Sends only completionStatus so existing confidence is preserved. Start studying, Mark complete, Reopen and Reset progress are provided in the Topic overview table. Java remains the source of eligibility and ordering. The UI only offers completion for ready topics; the shared backend intentionally permits historical progress corrections, including inconsistent records. Reopening does not cascade changes.

Verify: complete Java Arrays, expect Introduction to Data Structures to become ready, 2 completed of 3 and 30 minutes remaining. Refresh and check dashboard. Reopening is optional. No schema/backend changes.
