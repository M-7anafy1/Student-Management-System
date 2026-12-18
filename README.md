# EELU University — Student Management System

Desktop application for managing student records, courses, registration, grades/GPA, and weekly timetables.
College project (*Selected Labs in Software Engineering*), built by a team of 5.

## Overview & Tech Stack

| Area | Technology |
|---|---|
| Language | Java 17 |
| UI | JavaFX 21.0.2 (`javafx-controls`, `javafx-fxml`) with a custom EELU CSS theme |
| Database | SQLite via JDBC (`org.xerial:sqlite-jdbc`), all SQL through `PreparedStatement`, `PRAGMA foreign_keys = ON` |
| Tests | JUnit 5 |
| Build | Maven |

No ORM and no extra third-party UI libraries are used.

## Architecture & Design Patterns

Layers: `ui` (controllers + FXML) → `facade` → `singleton` / `strategy` / `observer` → `repository` → `database`. UI controllers talk **only** to `UniversityFacade`.

| Pattern | Package | Classes | Role |
|---|---|---|---|
| **Singleton** | `singleton` | `CourseRegistrationSystem`, `GradeProcessingSystem` | Thread-safe (double-checked locking) enrollment rules and uniform grade processing |
| **Factory** | `factory` | `StudentFactory`, `CourseFactory` | Only place that instantiates `Student` / `Course` subclasses |
| **Strategy** | `strategy` | `GradingStrategy`, `WeightedGradingStrategy` (20/30/50), `CurveGradingStrategy` (+5, cap 100), `PassFailGradingStrategy` (>= 60) | Swappable grading algorithms |
| **Observer** | `observer` | `GradeListener`, `GradeChangedEvent`, `RegistrationEvent`, `CourseDroppedEvent`, `AcademicEventPublisher`, `StudentNotifier` | Live notifications for grades, registrations, drops |
| **Facade** | `facade` | `UniversityFacade` | Single entry point for every UI controller |

Repositories (`repository`) are a persistence layer, not one of the five patterns.

## Features & Screens

- **Dashboard** – KPI cards, enrollment donut chart, GPA distribution, upcoming timetable, live Observer activity log.
- **Students** – CRUD, search, thesis topic for graduate students, max credits per type (18 / 12 / 6).
- **Courses** – CRUD, search, lab hours for lab courses.
- **Registration** – enroll/drop with four validations: duplicate enrollment, course full, credit limit exceeded, timetable conflict.
- **Grades & GPA** – grade entry, 4.0 credit-weighted GPA, live strategy switcher.
- **Timetable** – per-student weekly schedule and course time-slot manager.

## Team Module Breakdown

| Member | Module |
|---|---|
| 1 | Students |
| 2 | Courses |
| 3 | Registration |
| 4 | Grades |
| 5 | Timetable + Dashboard + Facade + Integration |

## Build, Test & Run

```bash
mvn clean test        # compile and run all JUnit 5 tests
mvn javafx:run        # launch the application
```

In IntelliJ IDEA: open the project folder (it is detected as a Maven project), then use the **Maven** tool window →
`Lifecycle → test` for tests and `Plugins → javafx → javafx:run` to start the app.
If `mvn` is not on your PATH, use IntelliJ's bundled Maven.

## Database & Seeding

- `university.db` is created automatically in the working directory on first launch.
- `DatabaseManager.initializeDatabase()` is idempotent: tables use `CREATE TABLE IF NOT EXISTS`, and sample data
  (5 students, 6 courses, 1–2 time slots per course, including one deliberate overlap) is seeded only when the
  `students` and `courses` tables are empty.
- Foreign keys use `ON DELETE CASCADE` (deleting a student or course removes related enrollments, grades, and time slots).
- Tests use an isolated temporary database (`@TempDir` + JDBC URL override), so `university.db` is never touched.
