# StudyRoute — Common UI/UX Design

> An Intelligent Study Planning and Learning Path Tool

## 1. Document Information

| Item                  | Details                                         |
| --------------------- | ----------------------------------------------- |
| Project               | StudyRoute                                      |
| Institution           | National Institute of Business Management       |
| Programme             | Higher National Diploma in Software Engineering |
| Module                | Programming, Data Structures and Algorithms     |
| Development Phase     | Phase 3 — Shared System Design                  |
| Document Version      | 1.0                                             |
| Document Status       | Draft for Team Review                           |
| Application Type      | Responsive Web Application                      |
| Frontend Technologies | HTML5, CSS3, JavaScript                         |
| Design Style          | Modern Academic Productivity Dashboard          |

---

## 2. Introduction

This document defines the proposed common user interface
and user experience standards for StudyRoute.

The design supports independent frontend development
while maintaining a consistent visual identity across
all three innovative features.

All developers must follow the agreed design system,
navigation structure, component standards and frontend
integration conventions.

The interface must prioritize usability, accessibility,
clarity and effective presentation of algorithm results.

---

## 3. Design Objectives

- Maintain a professional and consistent appearance.
- Provide intuitive navigation.
- Support efficient academic planning.
- Clearly visualize prerequisite relationships.
- Explain learning debt and recovery recommendations.
- Clearly compare original and alternative schedules.
- Provide meaningful feedback for user operations.
- Support desktop, laptop and mobile screen sizes.
- Maintain reusable frontend components.
- Prevent conflicting frontend implementations.
- Support independent feature development.
- Provide accessible and readable interfaces.

---

## 4. Brand Identity

### Application Name

StudyRoute

### Application Description

An Intelligent Study Planning and Learning Path Tool

### Proposed Brand Slogan

Better Plans. Clearer Paths. Smarter Learning.

### Visual Style

- Modern dashboard-based interface.
- Clean and minimal presentation.
- Dark navy sidebar.
- Light application background.
- White content cards.
- Rounded components.
- Subtle borders and shadows.
- Consistent typography.
- Feature-specific accent colours.
- Clear data visualizations.

---

## 5. Colour Palette

### 5.1 Primary Colours

| Colour         | HEX     | Purpose                          |
| -------------- | ------- | -------------------------------- |
| Primary Blue   | #2563EB | Primary actions and branding     |
| Dark Navy      | #0F172A | Sidebar and primary text         |
| Background     | #F8FAFC | Application background           |
| White          | #FFFFFF | Cards and content surfaces       |
| Secondary Text | #475569 | Supporting text                  |
| Muted Text     | #64748B | Labels and secondary information |
| Border         | #E2E8F0 | Component separation             |

### 5.2 Feature Colours

| Feature                  | Accent Colour |
| ------------------------ | ------------- |
| Learning Route Generator | #2563EB       |
| Learning Debt Detector   | #16A34A       |
| What-If Simulator        | #9333EA       |

Feature colours identify modules but must not replace
semantic warning, error or success indicators.

### 5.3 Semantic Colours

| Status      | HEX     | Purpose                          |
| ----------- | ------- | -------------------------------- |
| Success     | #16A34A | Successful operations            |
| Warning     | #D97706 | Deadline and scheduling warnings |
| Error       | #DC2626 | Validation failures              |
| Information | #2563EB | Informational messages           |
| Neutral     | #64748B | Inactive or secondary states     |

Colour must not be the only method used to communicate
important states. Text labels and icons must also
be provided.

All actual foreground and background combinations
must be checked for sufficient contrast.

---

## 6. Typography Standards

### Proposed Font

Inter, with system sans-serif fallback fonts.

The application must remain usable if the preferred
font is unavailable.

### Font Hierarchy

| Element           | Proposed Size | Weight |
| ----------------- | ------------- | ------ |
| Application title | 28px          | 700    |
| Page heading      | 26px          | 700    |
| Section heading   | 20px          | 600    |
| Card heading      | 16px          | 600    |
| Body text         | 14px to 16px  | 400    |
| Button text       | 14px          | 600    |
| Supporting text   | 13px          | 400    |
| Form label        | 14px          | 500    |

Body text should use a comfortable line height,
approximately 1.5.

Font sizes may be adjusted for smaller screens.

---

## 7. Shared CSS Design Tokens

All developers will use the same CSS custom properties.

The following represents the proposed shared design
token specification.

```css
:root {
  --color-primary: #2563eb;
  --color-primary-hover: #1d4ed8;

  --color-sidebar: #0f172a;
  --color-background: #f8fafc;
  --color-surface: #ffffff;

  --color-text: #0f172a;
  --color-text-secondary: #475569;
  --color-text-muted: #64748b;
  --color-border: #e2e8f0;

  --color-success: #16a34a;
  --color-warning: #d97706;
  --color-error: #dc2626;
  --color-info: #2563eb;

  --color-route: #2563eb;
  --color-debt: #16a34a;
  --color-simulator: #9333ea;

  --font-family: Inter, system-ui, sans-serif;

  --space-xs: 4px;
  --space-sm: 8px;
  --space-md: 16px;
  --space-lg: 24px;
  --space-xl: 32px;

  --radius-sm: 6px;
  --radius-md: 10px;
  --radius-lg: 16px;

  --sidebar-width: 250px;
  --header-height: 64px;

  --shadow-sm: 0 1px 3px rgba(15, 23, 42, 0.08);

  --transition-fast: 150ms ease;
  --transition-normal: 250ms ease;
}
```

These values are design specifications.

The shared stylesheet will be implemented during Phase 4.

---

## 8. Application Navigation Structure

```mermaid
flowchart TD
    LOGIN[Login and Registration]
    DASH[Academic Dashboard]

    LOGIN --> DASH

    DASH --> SUBJECTS[Subjects and Topics]
    DASH --> TASKS[Academic Tasks]
    DASH --> SCHEDULE[Study Schedule]
    DASH --> PROGRESS[Learning Progress]

    DASH --> ROUTE[Learning Route Generator]
    DASH --> DEBT[Learning Debt Detector]
    DASH --> SIM[What-If Simulator]

    SUBJECTS --> TOPICS[Topic Management]
    TOPICS --> PREREQ[Prerequisite Management]

    DEBT --> RECOVERY[Recovery Plans]

    SCHEDULE --> AVAILABILITY[Study Availability]

    SIM --> COMPARE[Scenario Comparison]

    DASH --> PROFILE[Student Profile and Settings]
```

---

## 9. Common Application Layout

The authenticated application will use a consistent
dashboard layout.

```text
+--------------------------------------------------+
| Sidebar       | Top Navigation                    |
|               +----------------------------------+
| StudyRoute    | Page Heading                     |
|               |                                  |
| Dashboard     | Summary Cards                    |
| Subjects      |                                  |
| Tasks         | Main Page Content                |
| Schedule      |                                  |
| Progress      | Tables / Graphs / Forms           |
|               |                                  |
| Learning Route|                                  |
| Learning Debt |                                  |
| What-If       |                                  |
|               |                                  |
| Settings      |                                  |
| Logout        |                                  |
+--------------------------------------------------+
```

### 9.1 Sidebar

The sidebar provides:

- Application branding.
- Main application navigation.
- Intelligent feature navigation.
- Active page indication.
- Student settings.
- Logout operation.

### 9.2 Top Navigation

The top navigation provides:

- Current page title or breadcrumb.
- Student profile access.
- Mobile navigation toggle.
- Optional academic deadline indicators.

### 9.3 Main Content Area

The main content area contains:

- Page heading and description.
- Primary page actions.
- Academic summary cards.
- Forms and tables.
- Graph visualizations.
- Scheduling interfaces.
- Results and validation messages.

---

## 10. Proposed Page Structure

| Page                     | Responsible Developer |
| ------------------------ | --------------------- |
| Login                    | Shared                |
| Registration             | Shared                |
| Dashboard                | Shared                |
| Student Profile          | Shared                |
| Learning Progress        | Shared                |
| Subject Management       | Methmal               |
| Topic Management         | Methmal               |
| Prerequisite Management  | Methmal               |
| Learning Route Generator | Methmal               |
| Academic Tasks           | Appu                  |
| Learning Debt Detector   | Appu                  |
| Recovery Planner         | Appu                  |
| Study Availability       | Samarathunga          |
| Study Schedule           | Samarathunga          |
| What-If Simulator        | Samarathunga          |
| Scenario Comparison      | Samarathunga          |

Related functionalities may be combined into one page
using tabs, panels or modal dialogs where appropriate.

Shared page ownership must be agreed before implementation.

---

## 11. Dashboard Design

### Purpose

Provide an integrated overview of the student's
academic information and planning activities.

### Dashboard Components

- Total academic subjects.
- Total learning topics.
- Overall learning progress.
- Pending academic tasks.
- Upcoming deadlines.
- Overdue academic tasks.
- Identified learning debt.
- Eligible learning topics.
- Upcoming study sessions.
- Subject-wise learning progress.
- Quick access to the three innovative features.

Dashboard values must be calculated from current
academic data rather than hard-coded values.

### Dashboard APIs

- GET /api/v1/dashboard/summary
- GET /api/v1/dashboard/upcoming
- GET /api/v1/dashboard/subjects

---

## 12. Authentication Interface Design

### 12.1 Login Page

Required elements:

- StudyRoute branding.
- Email input.
- Password input.
- Show or hide password control.
- Login button.
- Registration page link.
- Validation and authentication feedback.

### 12.2 Registration Page

Required elements:

- Full name.
- Email address.
- Password.
- Confirm password.
- Timezone selection.
- Registration button.
- Login page link.

The confirm password field is used for frontend
validation and does not need to be stored.

The backend must independently validate registration
requests.

Passwords must never be stored in frontend browser
storage or displayed in diagnostic messages.

---

## 13. Learning Route Generator Interface

Responsible Developer: Methmal

Branch: feature/route-generator

Accent Colour: Primary Blue

### 13.1 Subject Management

Interface operations:

- View subjects.
- Create subjects.
- Edit subjects.
- Delete permitted subjects.
- View subject-wise learning progress.

### 13.2 Topic Management

Interface operations:

- View learning topics.
- Create topics.
- Edit topic information.
- Delete permitted topics.
- Define estimated study durations.
- Display completion status.
- Access topic progress updates.

### 13.3 Prerequisite Management

Required components:

- Prerequisite topic selector.
- Dependent topic selector.
- Add prerequisite action.
- Existing prerequisite relationship list.
- Remove prerequisite action.
- Circular dependency warnings.

Prerequisite direction must be clearly explained.

A prerequisite must appear before its dependent topic.

### 13.4 Learning Route Interface

Required components:

- Subject selection.
- Include completed topics option.
- Generate Route button.
- Directed graph visualization.
- Recommended learning sequence.
- Eligible topics section.
- Blocked topics section.
- Missing prerequisite explanations.
- Estimated study durations.

### 13.5 Graph Visualization Standards

| Node State    | Visual Representation                |
| ------------- | ------------------------------------ |
| Completed     | Green with completed label           |
| Eligible      | Blue with eligible label             |
| Blocked       | Neutral grey with lock indicator     |
| Invalid cycle | Red warning and explicit explanation |

Directed edges must point from prerequisite topics
toward dependent topics.

Graph visualization must support readable topic labels.

A text-based learning sequence must also be provided
so users are not dependent solely on a visual graph.

### 13.6 Relevant APIs

- GET /api/v1/subjects
- GET /api/v1/topics
- GET /api/v1/prerequisites
- POST /api/v1/prerequisites
- GET /api/v1/learning-routes/graph
- POST /api/v1/learning-routes/generate
- GET /api/v1/learning-routes/eligible-topics
- GET /api/v1/learning-routes/blocked-topics

---

## 14. Learning Debt Detector Interface

Responsible Developer: Appu

Branch: feature/debt-detector

Accent Colour: Green

### 14.1 Academic Task Management

Required components:

- Academic task list.
- Subject filter.
- Task type filter.
- Task status filter.
- Deadline information.
- Priority indicators.
- Estimated task duration.
- Create and edit task forms.
- Task completion action.
- Delete permitted task action.

### 14.2 Learning Debt Dashboard

Required components:

- Number of identified debt topics.
- Number of affected dependent topics.
- Estimated recovery duration.
- Incomplete foundational topics.
- Self-assessed confidence indicators.
- Academic deadline risks.
- Learning debt explanations.
- Analyze Learning Debt action.

Unknown confidence must be displayed as Not Assessed,
rather than being presented as zero.

### 14.3 Recovery Planner

Required components:

- Generate Recovery Plan button.
- Prioritized recovery activity list.
- Revision recommendations.
- Recovery priority indicators.
- Estimated revision durations.
- Prerequisite eligibility indicators.
- Recovery progress controls.
- Recovery plan status.

### 14.4 Priority Display

| Priority | Visual Treatment                    |
| -------- | ----------------------------------- |
| Critical | Red indicator and label             |
| High     | Amber indicator and label           |
| Medium   | Blue or neutral indicator and label |
| Low      | Muted indicator and label           |

The displayed priority categories must correspond to
the agreed priority calculation rules.

The custom Java min-heap must determine processing
order. The frontend must not replace the algorithm
with independent client-side sorting.

### 14.5 Relevant APIs

- GET /api/v1/academic-tasks
- POST /api/v1/academic-tasks
- GET /api/v1/academic-tasks/prioritized
- POST /api/v1/learning-debt/analyze
- GET /api/v1/learning-debt/impact/{topicId}
- POST /api/v1/recovery-plans/generate
- GET /api/v1/recovery-plans
- PATCH /api/v1/recovery-items/{itemId}/status

---

## 15. What-If Simulator Interface

Responsible Developer: Samarathunga

Branch: feature/what-if-simulator

Accent Colour: Purple

### 15.1 Study Availability Management

Required components:

- Date selection.
- Starting time input.
- Ending time input.
- Preferred study period option.
- Availability list or calendar.
- Add, edit and delete actions.
- Overlapping availability warnings.
- Total available study duration.

### 15.2 Study Schedule

Required components:

- Daily schedule view.
- Weekly schedule view.
- Schedule date range.
- Study session cards.
- Academic task information.
- Study session status.
- Generate Schedule action.
- Activate Schedule action.
- Unscheduled activity warnings.

Daily and weekly views must respect the student's
configured timezone.

### 15.3 Scenario Configuration

Required components:

- Original schedule selection.
- Scenario title.
- Scenario type.
- Scenario description.
- Relevant hypothetical changes.
- Run Simulation action.

Supported scenarios:

- Missed study sessions.
- Reduced study availability.
- Increased study availability.
- Changed academic deadlines.
- Combined changes.

### 15.4 Scenario Comparison

The comparison interface must display:

- Original schedule.
- Simulated schedule.
- Rescheduled sessions.
- Added sessions.
- Removed sessions.
- Total scheduled study duration.
- Unscheduled activities.
- Deadline conflicts.
- Explanations for schedule changes.

The interface must clearly indicate that the simulated
schedule has not yet been applied.

### 15.5 Scenario Acceptance

Required operations:

- Accept simulated schedule.
- Confirm applicable academic changes.
- Discard simulation.
- Handle stale scenario warnings.

Accepting a scenario requires explicit confirmation.

The original schedule must not be modified before
successful backend acceptance.

### 15.6 Relevant APIs

- GET /api/v1/study-availability
- POST /api/v1/study-availability
- POST /api/v1/study-schedules/generate
- GET /api/v1/study-schedules/active
- POST /api/v1/simulations
- POST /api/v1/simulations/{scenarioId}/generate
- GET /api/v1/simulations/{scenarioId}/comparison
- POST /api/v1/simulations/{scenarioId}/accept
- POST /api/v1/simulations/{scenarioId}/discard

---

## 16. Shared UI Components

| Component         | Purpose                           |
| ----------------- | --------------------------------- |
| Sidebar           | Application navigation            |
| Topbar            | Page context and student profile  |
| Button            | User actions                      |
| Card              | Information grouping              |
| Form              | Data collection                   |
| Input             | Text and numeric values           |
| Select            | Option selection                  |
| Table             | Structured academic information   |
| Badge             | Status and priority labels        |
| Progress Bar      | Learning progress                 |
| Modal             | Confirmation and focused forms    |
| Alert             | Errors, warnings and information  |
| Toast             | Temporary operation feedback      |
| Loading Indicator | Processing feedback               |
| Empty State       | Missing or unavailable records    |
| Graph Container   | Learning dependency visualization |
| Schedule Card     | Planned academic activity         |

All shared components should use the common design tokens.

Developers must not create conflicting global component
styles independently.

---

## 17. Button Design Standards

### Primary Button

Used for the main action on a page.

Examples:

- Generate Route.
- Analyze Learning Debt.
- Generate Recovery Plan.
- Run Simulation.

### Secondary Button

Used for supporting actions.

Examples:

- Edit.
- Cancel.
- Back.
- View Details.

### Destructive Button

Used for operations that may remove or discard data.

Examples:

- Delete Subject.
- Delete Topic.
- Discard Scenario.

Destructive operations must use clear confirmation
where accidental activation could cause data loss.

### Disabled State

Buttons must be disabled when an operation is unavailable
or while a duplicate submission would be unsafe.

---

## 18. Form Design Standards

Every form must provide:

- Clear visible field labels.
- Appropriate input types.
- Required field indicators.
- Helpful placeholder or example values where appropriate.
- Inline validation messages.
- Accessible keyboard navigation.
- Clear submit and cancel actions.
- Processing feedback.
- Successful operation feedback.

Frontend validation improves usability but does not
replace backend validation.

User-provided text must be rendered safely to prevent
HTML or script injection.

---

## 19. Data Visualization Standards

### Learning Progress

Use progress bars and numeric percentages.

### Learning Dependencies

Use directed graph visualizations with arrow indicators.

### Learning Debt

Use confidence indicators, priority labels and
affected-topic summaries.

### Study Schedules

Use time-based cards, daily views and weekly views.

### Simulation Results

Use side-by-side or stacked schedule comparisons.

All visualizations must provide meaningful labels
and supporting textual information.

Frontend visualization libraries may be considered
after team review.

Such libraries must only visualize results and
must not replace the required Java algorithms.

---

## 20. Responsive Design

The application will follow a desktop-oriented
dashboard design with responsive support.

| Screen Category | Proposed Width   |
| --------------- | ---------------- |
| Mobile          | Below 768px      |
| Tablet          | 768px to 1023px  |
| Desktop         | 1024px and above |

### Desktop

- Persistent sidebar.
- Multi-column dashboard cards.
- Side-by-side simulation comparisons.
- Full academic management tables.

### Tablet

- Collapsible sidebar.
- Reduced dashboard columns.
- Flexible content layouts.

### Mobile

- Drawer-based navigation.
- Single-column content.
- Stacked schedule comparisons.
- Responsive forms.
- Scrollable tables or mobile card alternatives.

The application must avoid unnecessary horizontal
page scrolling.

Large graphs and tables may use dedicated scrollable
containers.

---

## 21. Accessibility Standards

- Provide meaningful text labels.
- Maintain sufficient colour contrast.
- Support keyboard navigation.
- Provide visible keyboard focus indicators.
- Associate form labels with their controls.
- Provide alternative text for meaningful images.
- Use semantic HTML elements.
- Avoid relying only on colour to communicate status.
- Respect reduced-motion preferences.
- Provide accessible modal dialogs.
- Present validation messages near relevant inputs.
- Provide textual alternatives to important visualizations.

Accessibility must be verified during implementation
rather than assumed from the design specification.

---

## 22. Interface Feedback and State Management

Each data-driven interface must support:

1. Initial state.
2. Loading state.
3. Successful result state.
4. Empty state.
5. Error state.

Examples of meaningful feedback:

- No learning topics have been created yet.
- Your learning route has been generated.
- This prerequisite would create a circular dependency.
- No incomplete foundational topics were identified.
- Some activities could not fit within available time.
- The original schedule has changed. Regenerate the simulation.

The frontend must not report success until the backend
confirms successful processing.

---

## 23. Proposed Frontend Directory Structure

```text
frontend/
├── index.html
│
├── pages/
│   ├── auth/
│   │   ├── login.html
│   │   └── register.html
│   │
│   ├── dashboard/
│   │   └── dashboard.html
│   │
│   ├── profile/
│   │   └── profile.html
│   │
│   ├── progress/
│   │   └── progress.html
│   │
│   ├── route-generator/
│   │   ├── subjects.html
│   │   ├── topics.html
│   │   ├── prerequisites.html
│   │   └── learning-route.html
│   │
│   ├── debt-detector/
│   │   ├── academic-tasks.html
│   │   ├── learning-debt.html
│   │   └── recovery-planner.html
│   │
│   └── what-if-simulator/
│       ├── study-availability.html
│       ├── study-schedule.html
│       ├── simulator.html
│       └── scenario-comparison.html
│
├── components/
│
└── assets/
    ├── css/
    │   ├── common/
    │   │   ├── variables.css
    │   │   ├── reset.css
    │   │   ├── layout.css
    │   │   ├── components.css
    │   │   └── responsive.css
    │   │
    │   └── features/
    │       ├── route-generator.css
    │       ├── debt-detector.css
    │       └── what-if-simulator.css
    │
    ├── js/
    │   ├── common/
    │   │   ├── navigation.js
    │   │   ├── auth.js
    │   │   ├── validation.js
    │   │   └── notifications.js
    │   │
    │   ├── api/
    │   │   └── api-client.js
    │   │
    │   └── features/
    │       ├── route-generator.js
    │       ├── debt-detector.js
    │       └── what-if-simulator.js
    │
    └── images/
```

This is the proposed frontend structure.

Additional feature-specific files may be created
as necessary.

The exact file structure will be established during
Phase 4.

---

## 24. CSS Ownership Standards

### Shared CSS

The common CSS files define:

- Application colour palette.
- Typography.
- Spacing.
- Navigation layout.
- Buttons.
- Forms.
- Tables.
- Cards.
- Alerts.
- Responsive behaviour.

### Feature CSS

Each developer maintains their own feature styles.

Feature selectors should be scoped to their feature
containers to prevent unintended global changes.

Example:

```css
.route-generator-page .graph-container {
  min-height: 320px;
}

.debt-detector-page .recovery-card {
  border-radius: var(--radius-md);
}

.what-if-page .comparison-grid {
  display: grid;
  gap: var(--space-md);
}
```

Shared stylesheet modifications must be coordinated
with the team.

---

## 25. JavaScript Development Standards

- Use modern JavaScript syntax.
- Use consistent camelCase naming.
- Separate API communication from UI rendering.
- Use asynchronous operations for HTTP requests.
- Handle unsuccessful responses.
- Avoid unnecessary global variables.
- Reuse shared API utilities.
- Prevent duplicate form submissions.
- Render user-supplied content safely.
- Avoid storing sensitive credentials.
- Maintain readable and documented source code.

The core graph, min-heap and scheduling algorithms
must be implemented in the Java backend.

JavaScript is primarily responsible for interaction
and result presentation.

---

## 26. Frontend Serving Strategy

The proposed deployment strategy is to serve the
frontend and REST API from the same Spring Boot origin.

Example:

```text
Application:
http://localhost:8080

REST API:
http://localhost:8080/api/v1
```

The existing frontend directory remains the shared
source directory for frontend development.

During Phase 4, Maven resource configuration will
be considered to package frontend files into the
Spring Boot application's static resources.

This allows the packaged application to serve the
frontend through the embedded Tomcat server without
requiring a separate frontend server.

Frontend files should not be maintained manually in
two different source directories.

The build and development-time resource refresh
process must be verified before adoption.

---

## 27. Shared API Integration

All frontend modules will use the same API base path.

```javascript
const API_BASE_URL = "/api/v1";
```

The common API client must support:

- GET, POST, PUT, PATCH and DELETE requests.
- JSON request serialization.
- JSON response handling.
- Session-based authentication.
- CSRF token handling.
- HTTP status handling.
- Responses with no content.
- Validation errors.
- Authentication expiration.
- Network failures.

Detailed API communication must follow:

docs/api/rest-api-contracts.md

Frontend code must not directly access MariaDB.

---

## 28. Individual Frontend Responsibilities

### Methmal

- Subject management interfaces.
- Topic management interfaces.
- Prerequisite management interfaces.
- Graph visualization.
- Learning route generation interfaces.
- Route-specific CSS and JavaScript.
- Route-specific API integration.
- Feature usability testing.

### Appu

- Academic task management interfaces.
- Deadline and priority displays.
- Learning debt analysis interfaces.
- Confidence visualizations.
- Recovery planner interfaces.
- Debt-specific CSS and JavaScript.
- Debt-specific API integration.
- Feature usability testing.

### Samarathunga

- Study availability interfaces.
- Daily and weekly study schedules.
- Scenario configuration.
- Alternative schedule visualizations.
- Original and simulated schedule comparisons.
- Scenario acceptance and discard interfaces.
- Simulator-specific CSS and JavaScript.
- Simulator-specific API integration.
- Feature usability testing.

### Shared Responsibilities

- Application branding.
- Authentication interfaces.
- Student profile interfaces.
- Learning progress interfaces.
- Common dashboard.
- Navigation.
- Shared CSS design system.
- Common JavaScript API client.
- Accessibility standards.

Exact ownership of shared implementation files
must be agreed before Phase 4.

---

## 29. UI/UX Testing Strategy

| Test ID | Scenario                            | Expected Result                           |
| ------- | ----------------------------------- | ----------------------------------------- |
| UI-001  | Navigate between application pages  | Correct page displayed                    |
| UI-002  | Submit valid registration form      | Successful registration feedback          |
| UI-003  | Submit incomplete required form     | Validation feedback displayed             |
| UI-004  | Generate valid learning route       | Graph and sequence displayed              |
| UI-005  | Create circular prerequisite        | Clear error explanation displayed         |
| UI-006  | Display eligible and blocked topics | Distinct labels and indicators            |
| UI-007  | Analyze learning debt               | Debt reasons displayed                    |
| UI-008  | Display unknown confidence          | Not Assessed displayed                    |
| UI-009  | Generate recovery plan              | Prioritized activities displayed          |
| UI-010  | Generate weekly schedule            | Sessions displayed accurately             |
| UI-011  | Create hypothetical scenario        | Original plan preserved                   |
| UI-012  | Compare simulation results          | Differences clearly displayed             |
| UI-013  | Accept scenario                     | Confirmation and backend result displayed |
| UI-014  | Discard scenario                    | Original academic information unchanged   |
| UI-015  | Backend returns validation error    | Meaningful message displayed              |
| UI-016  | Backend unavailable                 | Network error feedback displayed          |
| UI-017  | Empty academic dataset              | Appropriate empty state displayed         |
| UI-018  | Resize to mobile width              | Responsive layout maintained              |
| UI-019  | Navigate using keyboard             | Interactive controls accessible           |
| UI-020  | Render user-provided HTML-like text | Text rendered safely                      |
| UI-021  | Submit repeated processing request  | Unsafe duplicate submission prevented     |
| UI-022  | Authentication session expires      | Appropriate login redirection             |
| UI-023  | Display UTC session timestamp       | Correct student-local time displayed      |
| UI-024  | Display unscheduled activity        | Warning and reason displayed              |

These test cases are planned and have not yet
been executed.

---

## 30. Requirements Traceability

| Interface Module                  | Supported Requirements |
| --------------------------------- | ---------------------- |
| Authentication and Profile        | FR-001 to FR-005       |
| Subjects and Topics               | FR-006 to FR-013       |
| Academic Tasks                    | FR-014 to FR-021       |
| Study Availability and Scheduling | FR-022 to FR-027       |
| Learning Route Generator          | FR-028 to FR-037       |
| Learning Debt and Recovery        | FR-038 to FR-047       |
| What-If Simulator                 | FR-048 to FR-058       |
| Dashboard and Progress            | FR-059 to FR-065       |

The common design system also supports usability,
maintainability, responsiveness and accessibility
requirements.

---

## 31. UI/UX Design Verification Checklist

- [ ] Common colour palette approved.
- [ ] Typography standards approved.
- [ ] Navigation structure approved.
- [ ] Dashboard layout approved.
- [ ] Learning Route interface reviewed.
- [ ] Learning Debt interface reviewed.
- [ ] What-If Simulator interface reviewed.
- [ ] Shared components identified.
- [ ] Feature frontend ownership confirmed.
- [ ] Responsive design standards reviewed.
- [ ] API integration strategy confirmed.
- [ ] Frontend-serving strategy verified.
- [ ] Accessibility standards reviewed.
- [ ] UI test cases prepared.
- [ ] All developers have reviewed the design.

---

## 32. Pending Design Decisions

- Final application logo.
- Final interface mockups.
- Shared component implementation ownership.
- Authentication page implementation ownership.
- Dashboard implementation ownership.
- Learning progress implementation ownership.
- Graph visualization technology.
- Calendar visualization technology.
- Final icon library if required.
- Maven frontend resource packaging.
- Development-time frontend refresh strategy.
- Team UI/UX review and approval.

---

## 33. Design Justification

The proposed dashboard-oriented interface provides
a consistent environment for academic planning,
learning dependency analysis, recovery planning and
schedule simulation.

Feature-specific accents distinguish the three
innovative features while common layout and component
standards maintain a unified application appearance.

The separation of shared and feature-specific
frontend files supports independent development
and reduces integration conflicts.

Graph visualizations, prioritized recovery lists
and schedule comparisons communicate the outputs of
the required data structures and algorithms.

The UI/UX design supports the approved StudyRoute
proposal without introducing unrelated application
modules.

---

## 34. Reference Documents

- Approved StudyRoute Coursework Proposal
- NIBM PDSA Coursework Assessment Announcement
- [System Architecture](system-architecture.md)
- [Entity Relationship Diagram](entity-relationship-diagram.md)
- [Data Dictionary](data-dictionary.md)
- [Shared Java Models](shared-java-models.md)
- [REST API Contracts](../api/rest-api-contracts.md)
- [Functional Requirements](../requirements/functional-requirements.md)
- [Non-Functional Requirements](../requirements/non-functional-requirements.md)
- [Feature Allocation](../requirements/feature-allocation.md)

---

<div align="center">

**StudyRoute — Common UI/UX Design**

Better Plans. Clearer Paths. Smarter Learning.

Programming, Data Structures and Algorithms

Higher National Diploma in Software Engineering

National Institute of Business Management

</div>
