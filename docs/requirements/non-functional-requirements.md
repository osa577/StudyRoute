# Non-Functional Requirements

> Version: 0.1 | Status: Draft for team review | Baseline: approved StudyRoute proposal and NIBM PDSA coursework brief.

These are proposed engineering targets aligned with the assessment brief's usability, reliability, testing and code-quality expectations. They are not measured results or numerical thresholds imposed by NIBM.

| ID | Category | Requirement | Verification method |
|---|---|---|---|
| NFR-001 | Performance | Typical local operations should respond within 2 seconds under a defined workload. | Record hardware, dataset, warm-up and response times; proposed target: 95% of 30 sequential requests for 100 topics, 300 edges and 100 tasks. |
| NFR-002 | Efficiency | Use adjacency lists for graph processing; storage O(V + E). | Inspect implementation and analyze traversal. |
| NFR-003 | Efficiency | Min-heap insertion and extraction O(log n), peek O(1). | Analyze algorithm and test heap invariant; insertion bound excludes occasional array resizing. |
| NFR-004 | Usability | Consistent navigation, labels and actionable errors. | Complete representative student workflows. |
| NFR-005 | Responsiveness | Support desktop, laptop and mobile widths. | Test layouts at 360, 768 and 1440 CSS pixels. |
| NFR-006 | Security | Hash passwords using a suitable password-hashing algorithm. | Verify stored hashes and successful authentication; no plaintext passwords. |
| NFR-007 | Security | Parameterize SQL queries. | Review JDBC calls and test injection-like input. |
| NFR-008 | Security | Enforce student-level authorization on the backend. | Cross-account access tests. |
| NFR-009 | Security | Exclude private credentials from version control. | Inspect Git ignore rules and tracked files; never record actual secrets. |
| NFR-010 | Reliability | Maintain data integrity across related writes. | Constraint and transaction rollback tests. |
| NFR-011 | Reliability | Prevent invalid or circular prerequisite relationships. | Reject invalid edge and cycle tests. |
| NFR-012 | Reliability | Keep original plan unchanged during simulation. | Compare saved records before preview and after discard. |
| NFR-013 | Maintainability | Follow modular feature-based Java architecture. | Review packages and boundaries. |
| NFR-014 | Maintainability | Keep readable, documented source code. | Peer review naming, comments and README. |
| NFR-015 | Compatibility | Support modern browsers. | Test current Chrome, Edge and Firefox. |
| NFR-016 | Portability | Run on the agreed compatible JDK with Maven Wrapper and documented local configuration. | Rebuild on each team member's machine. |
| NFR-017 | Scalability | Support multiple students, subjects, topics and tasks without mixing data. | Seed multiple accounts and inspect results. |
| NFR-018 | Testability | Algorithms and services can be tested independently. | Java unit and integration tests. |
| NFR-019 | Accessibility | Readable text, sufficient contrast, labeled controls and keyboard navigation. | Keyboard checks and contrast inspection. |
| NFR-020 | Data validation | Validate input ranges, required fields, dates and relationships on the backend. | Boundary and malformed-input tests. |

All three developers are responsible for applicable NFRs. The workload for NFR-001 is a proposed initial benchmark, to be confirmed in Phase 3; do not present it as a measured result. The chosen academic scope does not require cloud deployment, commercial-grade uptime or certification.
