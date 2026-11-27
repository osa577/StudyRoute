<div align="center">

# 🎓 StudyRoute

### An Intelligent Study Planning and Learning Path Tool

**Plan Smarter · Learn in the Right Order · Stay on Track**

![Status](https://img.shields.io/badge/Status-In%20Development-orange)
![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?logo=apachemaven&logoColor=white)
![HTML5](https://img.shields.io/badge/HTML5-E34F26?logo=html5&logoColor=white)
![CSS3](https://img.shields.io/badge/CSS3-1572B6?logo=css&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?logo=javascript&logoColor=black)
![Database](https://img.shields.io/badge/Database-MariaDB-003545?logo=mariadb&logoColor=white)

[Overview](#-overview) •
[Features](#-key-features) •
[Architecture](#-system-architecture) •
[Getting Started](#-getting-started) •
[Development Team](#-development-team)

</div>

---

## 📖 Overview

StudyRoute is a web-based academic planning system designed to guide students through prerequisite-dependent learning, identify unfinished academic work, and explore alternative study schedules.

Developed for the Programming, Data Structures and Algorithms (PDSA) coursework at NIBM, the project aims to demonstrate practical algorithmic problem-solving through a Java and Spring Boot application.

Rather than simply listing tasks on a calendar, StudyRoute will use relationships between topics and priority-driven decisions to help students build actionable study plans.

> **Development Status:** The initial Spring Boot backend, REST API endpoints and database connectivity have been tested locally. The three core innovative features are currently planned for implementation.

---

## 🎯 Problem Statement

Traditional study planning applications primarily focus on task scheduling, reminders and time management.

However, they often fail to address more complex academic planning challenges such as:

- Understanding prerequisite relationships between academic topics.
- Identifying incomplete learning activities and knowledge gaps.
- Determining the correct order in which topics should be studied.
- Prioritizing overdue academic activities.
- Evaluating the consequences of changes to study schedules.
- Recovering from accumulated learning debt.

StudyRoute aims to address these challenges by applying data structures and algorithms to generate intelligent and adaptive learning plans.

```text
Academic Topics + Prerequisites + Progress
                    |
                    v
            Analyze Dependencies
                    |
                    v
          Identify Learning Gaps
                    |
                    v
          Generate a Study Route
                    |
                    v
         Evaluate Alternative Plans
```

---

## ✨ Key Features

| Feature                                        | Description                                                                            |
| ---------------------------------------------- | -------------------------------------------------------------------------------------- |
| 🗺️ Prerequisite-Aware Learning Route Generator | Generates valid learning routes based on topic dependencies and completed activities.  |
| 📚 Learning Debt Detector and Recovery Planner | Identifies unfinished learning activities and generates prioritized recovery plans.    |
| 🔄 What-If Study Route Simulator               | Evaluates hypothetical changes to academic plans without modifying the original plan.  |
| 📊 Academic Dashboard                          | Presents learning progress, study routes and recovery information.                     |
| 👤 User Authentication                         | Provides planned user registration, authentication and personalized academic planning. |
| 💻 Web Interface                               | Provides an accessible interface for interacting with the system.                      |

---

### 🗺️ 01 — Prerequisite-Aware Learning Route Generator

The Prerequisite-Aware Learning Route Generator represents academic topics as vertices and prerequisite relationships as directed edges.

The system will analyze these relationships to generate a valid learning sequence while accounting for completed topics and mandatory prerequisites.

#### Planned Functionalities

- Create academic topics and prerequisite relationships.
- Construct directed dependency graphs.
- Identify completed and incomplete topics.
- Generate prerequisite-respecting learning routes.
- Detect circular prerequisite relationships.
- Identify eligible topics for the next study session.
- Visualize generated learning routes.

#### Data Structures and Algorithms

- Directed Graph
- Adjacency List
- Topological Sorting
- Queue
- Breadth-First Search (BFS)
- Depth-First Search (DFS)
- Cycle Detection

---

### 📚 02 — Learning Debt Detector and Recovery Planner

The Learning Debt Detector and Recovery Planner identifies unfinished or overdue academic activities that may negatively affect future learning progress.

The system will evaluate recovery priorities based on defined criteria such as urgency, academic importance and dependency impact.

#### Planned Functionalities

- Identify incomplete learning activities.
- Detect accumulated learning debt.
- Evaluate recovery priorities.
- Identify affected dependent topics.
- Generate prioritized recovery plans.
- Respect mandatory prerequisite relationships.
- Update recovery recommendations based on progress.

#### Data Structures and Algorithms

- Priority Queue
- Binary Min Heap
- Graph Traversal
- Breadth-First Search (BFS)
- Priority-Based Selection

---

### 🔄 03 — What-If Study Route Simulator

The What-If Study Route Simulator allows students to evaluate hypothetical changes to academic plans before applying them.

The simulator will operate on a separate representation of the current study plan and recalculate the proposed learning route based on modified inputs.

#### Planned Functionalities

- Simulate changes to available study time.
- Simulate delayed or incomplete academic activities.
- Evaluate changes to topic completion.
- Recalculate proposed learning routes.
- Compare original and simulated plans.
- Identify potential academic scheduling conflicts.
- Preserve the original plan until changes are accepted.

#### Data Structures and Algorithms

- Directed Graph
- Adjacency List
- Graph Traversal
- Topological Sorting
- Priority Queue
- Scenario-Based Recalculation

---

## 🧠 PDSA Implementation Plan

StudyRoute is designed to demonstrate the practical application of programming, data structures and algorithms in solving real-world academic planning problems.

### 1. Directed Graphs

Academic topics are represented as vertices, while prerequisite relationships are represented as directed edges.

A directed edge from topic A to topic B indicates that topic A must be completed before topic B.

```mermaid
graph TD
    A[Programming Fundamentals] --> B[Arrays]
    A --> C[Functions]
    B --> D[Data Structures]
    C --> D
    D --> E[Graph Algorithms]
```

### 2. Adjacency List

An adjacency list will be used to represent prerequisite relationships efficiently.

```text
Programming Fundamentals:
    -> Arrays
    -> Functions

Arrays:
    -> Data Structures

Functions:
    -> Data Structures

Data Structures:
    -> Graph Algorithms
```

**Space Complexity:** O(V + E)

Where:

- V represents the number of vertices.
- E represents the number of edges.

---

### 3. Topological Sorting

Topological sorting will be used to generate valid learning sequences in a directed acyclic graph.

The planned implementation uses Kahn's Algorithm with indegree tracking and a queue.

```mermaid
flowchart TD
    A[Construct Dependency Graph] --> B[Calculate Indegrees]
    B --> C[Identify Zero-Indegree Topics]
    C --> D[Add Eligible Topics to Queue]
    D --> E[Process Topic]
    E --> F[Update Dependent Topic Indegrees]
    F --> G{Queue Empty?}
    G -->|No| E
    G -->|Yes| H{All Topics Processed?}
    H -->|Yes| I[Generate Learning Route]
    H -->|No| J[Report Circular Dependency]
```

**Time Complexity:** O(V + E)

**Auxiliary Space Complexity:** O(V)

These bounds assume a standard queue-based implementation without a heap-based tie-breaking strategy.

---

### 4. Breadth-First Search (BFS)

Breadth-First Search will be used to explore topic dependencies level by level.

Potential applications include:

- Identifying downstream academic dependencies.
- Exploring the impact of incomplete learning activities.
- Discovering affected academic topics.
- Supporting recovery planning.

**Time Complexity:** O(V + E)

**Auxiliary Space Complexity:** O(V)

---

### 5. Depth-First Search (DFS)

Depth-First Search will be used to explore reachable academic topics and support dependency validation.

Potential applications include:

- Detecting circular prerequisites.
- Exploring dependency chains.
- Validating graph structures.
- Identifying reachable academic topics.

**Time Complexity:** O(V + E)

**Auxiliary Space Complexity:** O(V)

---

### 6. Priority Queue and Binary Min Heap

A heap-based priority queue will be used to organize eligible learning recovery activities according to defined priority criteria.

```text
                Highest Priority
                 /           \
            Task B           Task C
           /      \
       Task D      Task E
```

The priority key will determine the processing order, while prerequisite eligibility will be evaluated separately.

| Operation       | Time Complexity |
| --------------- | --------------- |
| Insert          | O(log n)        |
| Extract Minimum | O(log n)        |
| Peek Minimum    | O(1)            |
| Build Heap      | O(n)            |

---

### 7. Scenario Simulation

The simulator will maintain an independent representation of the original study plan.

```mermaid
flowchart LR
    A[Original Study Plan] --> B[Create Scenario Copy]
    B --> C[Apply Hypothetical Changes]
    C --> D[Recalculate Learning Route]
    D --> E[Evaluate Results]
    A --> F[Compare Plans]
    E --> F
    F --> G[Accept or Discard Scenario]
```

The final computational complexity will depend on the selected scheduling and scenario recalculation strategy.

---

## 🏗️ System Architecture

StudyRoute follows a planned layered and feature-based full-stack architecture.

```mermaid
flowchart TD
    U[Student] <-->|Interaction| UI[HTML CSS JavaScript Frontend]

    UI <-->|HTTP JSON| API[Spring Boot REST API]

    API --> AUTH[Authentication Module]
    API --> ROUTE[Learning Route Generator]
    API --> DEBT[Learning Debt Recovery Planner]
    API --> SIM[What-If Simulator]

    ROUTE --> ALG[Data Structures and Algorithms]
    DEBT --> ALG
    SIM --> ALG

    AUTH --> JDBC[Spring JDBC]
    ROUTE --> JDBC
    DEBT --> JDBC
    SIM --> JDBC

    JDBC <--> DB[(MariaDB StudyRoute Database)]
```

### Architectural Layers

| Layer                | Responsibility                               |
| -------------------- | -------------------------------------------- |
| Presentation Layer   | User interfaces and client-side interactions |
| REST API Layer       | HTTP request handling and JSON responses     |
| Business Logic Layer | Feature-specific operations and validation   |
| Algorithm Layer      | Graph processing, sorting and prioritization |
| Data Access Layer    | Database communication using Spring JDBC     |
| Database Layer       | Persistent storage of application data       |

---

## 🛠️ Technology Stack

### Frontend Development

| Technology         | Purpose                                        |
| ------------------ | ---------------------------------------------- |
| HTML5              | Web page structure                             |
| CSS3               | Styling and responsive layouts                 |
| JavaScript         | Client-side interactions and API communication |
| Visual Studio Code | Frontend development environment               |

### Backend Development

| Technology             | Purpose                                          |
| ---------------------- | ------------------------------------------------ |
| Java 25                | Backend programming and algorithm implementation |
| Spring Boot 4.2.0      | Backend application framework                    |
| Spring Web MVC         | REST API development                             |
| Spring JDBC            | Database access                                  |
| Spring Validation      | Input validation                                 |
| Apache Maven           | Build and dependency management                  |
| Embedded Apache Tomcat | Application web server                           |
| Apache NetBeans        | Backend development environment                  |

### Database

| Technology          | Purpose                                   |
| ------------------- | ----------------------------------------- |
| MariaDB             | Relational database management            |
| XAMPP               | Local database service                    |
| MariaDB Connector/J | Java database driver                      |
| SQLTools            | Database administration and SQL execution |

### Development and Collaboration Tools

| Technology     | Purpose                               |
| -------------- | ------------------------------------- |
| Git            | Version control                       |
| GitHub         | Source code hosting and collaboration |
| GitHub Desktop | Graphical Git workflow                |
| Postman        | REST API testing                      |
| Markdown       | Project documentation                 |
| Mermaid        | Architecture and algorithm diagrams   |

---

## 📂 Project Structure

```text
StudyRoute/
│
├── backend/
│   ├── .mvn/
│   │
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/studyroute/backend/
│   │   │   │       │
│   │   │   │       ├── auth/
│   │   │   │       ├── common/
│   │   │   │       ├── config/
│   │   │   │       │
│   │   │   │       ├── controller/
│   │   │   │       │   └── TestController.java
│   │   │   │       │
│   │   │   │       ├── features/
│   │   │   │       │   ├── routegenerator/
│   │   │   │       │   ├── debtdetector/
│   │   │   │       │   └── whatifsimulator/
│   │   │   │       │
│   │   │   │       └── BackendApplication.java
│   │   │   │
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   │
│   │   └── test/
│   │
│   ├── .gitattributes
│   ├── .gitignore
│   ├── mvnw
│   ├── mvnw.cmd
│   └── pom.xml
│
├── frontend/
│   ├── assets/
│   │   ├── css/
│   │   ├── images/
│   │   └── js/
│   └── pages/
│
├── database/
│   └── setup.sql
│
├── docs/
│   ├── api/
│   ├── diagrams/
│   └── screenshots/
│
├── tests/
│
├── .gitignore
└── README.md
```

Each feature package is reserved for independent implementation by the assigned developer.

Feature-specific controllers, services, repositories, models and algorithm implementations will be added during development.

Private database configuration files and generated build artifacts are excluded from version control.

---

## 🔄 How It Works

### Planned System Workflow

```mermaid
flowchart TD
    A[User Login] --> B[Academic Dashboard]
    B --> C[Define Academic Topics]
    C --> D[Define Prerequisites]
    D --> E[Record Learning Progress]
    E --> F[Validate Dependency Graph]
    F --> G[Generate Learning Route]
    G --> H[Detect Learning Debt]
    H --> I[Generate Recovery Plan]
    I --> J[Simulate Alternative Plans]
    J --> K[Review Recommendations]
    K --> L[Update Study Plan]
```

1. Students define academic topics and their prerequisite relationships.
2. The system records learning progress.
3. Academic dependencies are validated.
4. A prerequisite-aware learning route is generated.
5. Incomplete learning activities are identified.
6. Recovery activities are prioritized.
7. Alternative academic scenarios can be simulated.
8. Students review and update their study plans.

---

## 📸 Screenshots

Application screenshots will be added to the repository as development progresses.

| Interface                      | Development Status |
| ------------------------------ | ------------------ |
| Login and Registration         | Planned            |
| Academic Dashboard             | Planned            |
| Learning Route Generator       | Planned            |
| Learning Debt Recovery Planner | Planned            |
| What-If Study Route Simulator  | Planned            |

Screenshots will be maintained in:

```text
docs/screenshots/
```

---

## 🚀 Getting Started

### Prerequisites

Ensure that the following development tools are installed:

- Java Development Kit (JDK) 25 or a compatible newer JDK
- Apache NetBeans
- Visual Studio Code
- XAMPP
- SQLTools
- SQLTools MySQL/MariaDB Driver
- Postman
- Git
- GitHub Desktop

A separate Maven installation is not required when using the included Maven Wrapper.

---

### Step 1 — Clone the Repository

```bash
git clone https://github.com/osa577/StudyRoute.git
cd StudyRoute
```

Alternatively, clone the repository using GitHub Desktop.

The project should be placed outside the XAMPP `htdocs` directory because Spring Boot provides its own embedded web server.

---

### Step 2 — Configure the Java Environment

Verify the Java installation:

```bash
java -version
```

Verify the Java compiler:

```bash
javac -version
```

On Windows PowerShell, verify JAVA_HOME:

```powershell
echo $env:JAVA_HOME
```

---

### Step 3 — Start the Database Server

Open XAMPP Control Panel and start the MySQL database service.

The following services are not required for StudyRoute:

- Apache HTTP Server
- XAMPP Tomcat
- FileZilla
- Mercury

Connect to the local MariaDB database using SQLTools in Visual Studio Code.

| Configuration           | Value     |
| ----------------------- | --------- |
| Host                    | 127.0.0.1 |
| Port                    | 3306      |
| Driver                  | MariaDB   |
| Initial Database        | test      |
| Administrative Username | root      |

Use the appropriate password for your local administrative account.

---

### Step 4 — Create the Database

Execute the SQL statements in:

```text
database/setup.sql
```

Alternatively, execute:

```sql
CREATE DATABASE IF NOT EXISTS studyroute
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Verify the database:

```sql
SHOW DATABASES;
```

---

### Step 5 — Create a Dedicated Database User

Execute the following SQL statements using an administrative connection.

Replace the password placeholder with your own strong private password.

```sql
CREATE USER 'studyroute_app'@'127.0.0.1'
IDENTIFIED BY 'YOUR_PRIVATE_PASSWORD';
```

Grant the required database permissions:

```sql
GRANT SELECT, INSERT, UPDATE, DELETE
ON studyroute.*
TO 'studyroute_app'@'127.0.0.1';
```

If the account already exists, use `ALTER USER` to update its password instead of creating it again.

Database schema creation and modification should be performed separately using an authorized administrative account.

Do not commit SQL files containing actual passwords.

---

### Step 6 — Configure Private Database Credentials

Create the following file:

```text
backend/application-local.properties
```

Add:

```properties
# Private Local Database Configuration

spring.datasource.password=YOUR_PRIVATE_PASSWORD
```

Replace the placeholder with your local database password.

This configuration file is excluded from Git.

Verify the Git ignore configuration from the repository root:

```powershell
git check-ignore backend/application-local.properties
```

Expected output:

```text
backend/application-local.properties
```

Never commit private database credentials to GitHub.

---

### Step 7 — Build the Backend

Navigate to the backend directory:

```powershell
cd backend
```

Build the application using Maven Wrapper:

```powershell
.\mvnw.cmd clean package
```

Expected successful build output:

```text
BUILD SUCCESS
```

---

### Step 8 — Run the Spring Boot Application

Execute:

```powershell
.\mvnw.cmd spring-boot:run
```

Alternatively:

1. Open Apache NetBeans.
2. Select File > Open Project.
3. Select the backend directory.
4. Allow Maven to resolve dependencies.
5. Right-click StudyRoute Backend.
6. Select Run.

The backend should be available at:

```text
http://localhost:8080
```

Run the application from the backend directory so Spring Boot can load the private local configuration file.

---

### Step 9 — Verify Backend Connectivity

Open Postman and execute the following GET request:

```http
GET http://localhost:8080/api/test
```

Expected response:

```json
{
  "application": "StudyRoute",
  "status": "success",
  "message": "Spring Boot backend is working"
}
```

Expected HTTP Status:

```text
200 OK
```

---

### Step 10 — Verify Database Connectivity

Execute the following GET request:

```http
GET http://localhost:8080/api/test/database
```

Expected response:

```json
{
  "status": "success",
  "database": "Connected",
  "message": "Database connection successful"
}
```

Expected HTTP Status:

```text
200 OK
```

These endpoints are temporary development diagnostics and should be removed or restricted before production deployment.

---

## 🔌 API Endpoints

### Currently Available Development Endpoints

| Method | Endpoint             | Description                               |
| ------ | -------------------- | ----------------------------------------- |
| GET    | `/api/test`          | Verifies Spring Boot backend connectivity |
| GET    | `/api/test/database` | Verifies database connectivity            |

### Planned API Modules

| Module            | Planned Responsibility                              |
| ----------------- | --------------------------------------------------- |
| Authentication    | User registration and authentication                |
| Learning Route    | Academic dependency processing and route generation |
| Learning Debt     | Debt detection and recovery planning                |
| What-If Simulator | Academic scenario simulation                        |
| Dashboard         | Academic progress and planning summaries            |

Detailed API documentation will be maintained in:

```text
docs/api/
```

---

## 🧪 Testing Strategy

StudyRoute will use multiple testing approaches throughout the development process.

| Testing Type           | Purpose                                             |
| ---------------------- | --------------------------------------------------- |
| Unit Testing           | Verify individual algorithms and functions          |
| Integration Testing    | Verify communication between application components |
| Database Testing       | Verify persistence and database operations          |
| API Testing            | Verify REST API requests and responses              |
| Functional Testing     | Verify application feature behavior                 |
| User Interface Testing | Verify usability and frontend interactions          |
| Regression Testing     | Verify existing functionality after modifications   |

### Initial Environment Verification

| Test                            | Status |
| ------------------------------- | ------ |
| Java Environment                | Passed |
| Maven Compilation               | Passed |
| Spring Boot Application Startup | Passed |
| REST API Connectivity           | Passed |
| JDBC Database Connectivity      | Passed |
| Postman API Testing             | Passed |

---

### Planned Algorithm Testing Scenarios

| Scenario                           | Expected Result                                              |
| ---------------------------------- | ------------------------------------------------------------ |
| Topic with no prerequisites        | Topic is eligible for selection                              |
| Topic with multiple prerequisites  | Required prerequisites appear before the dependent topic     |
| Circular prerequisite relationship | Cycle is detected and reported                               |
| Completed prerequisite             | Completion is recognized                                     |
| Incomplete academic activity       | Learning debt is identified                                  |
| Multiple recovery activities       | Eligible activities are prioritized                          |
| Reduced study availability         | Hypothetical plan is recalculated                            |
| Scenario cancellation              | Original learning plan remains unchanged                     |
| Database unavailable               | Failed request is handled without exposing sensitive details |

---

## 📊 Algorithm Complexity Analysis

| Algorithm or Data Structure | Time Complexity | Space Complexity |
| --------------------------- | --------------- | ---------------- |
| Adjacency List Construction | O(V + E)        | O(V + E)         |
| Breadth-First Search        | O(V + E)        | O(V) auxiliary   |
| Depth-First Search          | O(V + E)        | O(V) auxiliary   |
| Kahn's Topological Sorting  | O(V + E)        | O(V) auxiliary   |
| Graph Cycle Detection       | O(V + E)        | O(V) auxiliary   |
| Heap Insertion              | O(log n)        | O(1) auxiliary   |
| Heap Extraction             | O(log n)        | O(1) auxiliary   |
| Heap Minimum Lookup         | O(1)            | O(1) auxiliary   |
| Binary Heap Construction    | O(n)            | O(n) storage     |
| Scenario Recalculation      | To be evaluated | To be evaluated  |

### Complexity Notation

- **V:** Number of academic topics or vertices.
- **E:** Number of prerequisite relationships or edges.
- **n:** Number of elements in the priority queue.

The complexity values describe the planned standard algorithm implementations. Actual performance measurements will be documented after implementation and testing.

---

## 🤝 Collaborative Development

StudyRoute follows a feature-based development workflow.

Each developer is responsible for implementing an assigned innovative feature independently, including its frontend, backend, data structures, algorithms, database integration and testing.

### Git Branch Structure

```text
main
│
├── feature/route-generator
│
├── feature/debt-detector
│
└── feature/what-if-simulator
```

| Branch                      | Responsibility                              |
| --------------------------- | ------------------------------------------- |
| `main`                      | Stable integrated application               |
| `feature/route-generator`   | Prerequisite-Aware Learning Route Generator |
| `feature/debt-detector`     | Learning Debt Detector and Recovery Planner |
| `feature/what-if-simulator` | What-If Study Route Simulator               |

### Development Workflow

```mermaid
flowchart LR
    A[Clone Repository] --> B[Select Feature Branch]
    B --> C[Develop Feature]
    C --> D[Test Implementation]
    D --> E[Commit Changes]
    E --> F[Push Feature Branch]
    F --> G[Create Pull Request]
    G --> H[Review and Integrate]
    H --> I[Main Branch]
```

### Collaboration Guidelines

- Work on the assigned feature branch.
- Synchronize with the shared project before development.
- Use descriptive and meaningful commit messages.
- Commit only relevant project files.
- Coordinate modifications to shared components.
- Test features before requesting integration.
- Use pull requests to integrate completed features.
- Never commit passwords or private configuration files.
- Never commit generated Maven build artifacts.
- Maintain appropriate technical documentation.

---

## 🔐 Security and Configuration

The project uses separate shared and private configuration files.

| File                           | Purpose                              | Git Status |
| ------------------------------ | ------------------------------------ | ---------- |
| `application.properties`       | Shared application configuration     | Tracked    |
| `application-local.properties` | Private database credentials         | Ignored    |
| `.gitignore`                   | Version control exclusions           | Tracked    |
| `pom.xml`                      | Dependencies and build configuration | Tracked    |
| `database/setup.sql`           | Database initialization              | Tracked    |
| `target/`                      | Generated Maven build artifacts      | Ignored    |

Each developer maintains an independent local database account and private password.

Production authentication, authorization, secure deployment and additional security controls will be implemented during subsequent development.

---

## 📈 Project Development Status

| Component                                   | Status      |
| ------------------------------------------- | ----------- |
| Project Planning                            | Completed   |
| Development Environment Setup               | Completed   |
| Spring Boot Backend Initialization          | Completed   |
| Database Connectivity                       | Verified    |
| Initial REST API Testing                    | Verified    |
| GitHub Repository Setup                     | In Progress |
| Database Schema Design                      | Planned     |
| User Authentication                         | Planned     |
| Academic Dashboard                          | Planned     |
| Prerequisite-Aware Learning Route Generator | Planned     |
| Learning Debt Detector and Recovery Planner | Planned     |
| What-If Study Route Simulator               | Planned     |
| System Integration                          | Planned     |
| Final System Testing                        | Planned     |

---

## 🔮 Future Improvements

- Calendar integration and academic deadline reminders.
- Personalized academic recommendations.
- Advanced learning analytics.
- Interactive dependency graph visualization.
- Improved recovery prioritization strategies.
- Advanced scenario comparison.
- Responsive mobile interface.
- Academic performance reporting.
- Production-ready security and access controls.
- Cloud-based deployment.

---

## 👥 Development Team

| Team Member           | Student ID      | Assigned Feature                            |
| --------------------- | --------------- | ------------------------------------------- |
| Methmal — Team Leader | COHNDSE261P-004 | Prerequisite-Aware Learning Route Generator |
| Samarathunga          | COHNDSE261P-007 | Learning Debt Detector and Recovery Planner |
| Appu                  | COHNDSE261P-013 | What-If Study Route Simulator               |

Each team member contributes to the development of a complete innovative feature, covering frontend development, backend implementation, data structures, algorithms, database integration and testing.

---

## 🎓 Academic Information

| Item              | Details                                            |
| ----------------- | -------------------------------------------------- |
| Institution       | National Institute of Business Management (NIBM)   |
| Programme         | Higher National Diploma in Software Engineering    |
| Module            | Programming, Data Structures and Algorithms (PDSA) |
| Project Name      | StudyRoute                                         |
| Project Type      | Academic Group Software Development Project        |
| Application Type  | Full-Stack Web Application                         |
| Backend Language  | Java                                               |
| Backend Framework | Spring Boot                                        |

The project is intended to demonstrate the practical application of:

- Object-Oriented Programming
- Data Structures
- Algorithm Design
- Algorithm Complexity Analysis
- Graph-Based Problem Solving
- Database Management
- REST API Development
- Full-Stack Software Development
- Collaborative Software Engineering

---

## 📄 Repository Access

StudyRoute is a private academic project developed for educational purposes.

Repository access is restricted to authorized collaborators.

No open-source license has been selected.

---

<div align="center">

# 🎓 StudyRoute

### Better Plans. Clearer Paths. Smarter Learning.

**Developed for the Programming, Data Structures and Algorithms Coursework**

**Higher National Diploma in Software Engineering — NIBM**

© 2026 StudyRoute Development Team.

</div>
