# Soen-342-project

Clinic appointment scheduling system (SOEN 342).

| Name | Student ID |
|---|---|
| Besher AlSabbagh | 40313611 |
| Tala Karraz | 40297514 |
| Peter Fitopoulos | 40316056 |

## Requirements

- Java 17 or newer
- Maven 3.8 or newer (downloads SQLite JDBC and iCal4j automatically)

## Run the program

From the project root:

```bash
mvn compile exec:java
```

This starts a command-line menu. Everything is chosen from numbered lists (professionals,
patients, free slots, appointments, referrals, resources), and pressing Enter at a date
prompt uses the default range (today to four weeks from now).

1. Search availability and book an appointment (optionally based on a referral)
2. Manage appointments: confirm, cancel, record additional notes, reserve a resource
3. Make availability for a professional
4. Create a referral
5. Export a calendar to iCal (`.ics`) by professional, patient or referral type
6. Import / export availability as CSV (`sample_availability.csv` is provided)
7. Add a patient, professional or resource
8. Show all data

Data is saved in `clinic.db` (SQLite) in the project folder and is still there the next time
the program runs. The first run adds demo data (two professionals with free slots over the
next four weeks, two patients and an exam room). Delete `clinic.db` to start over.

## Run the tests

Each test is a `main` method in `src/test/java`:

```bash
mvn compile test-compile exec:java -Dexec.mainClass=PersistenceTest -Dexec.classpathScope=test
```

Replace `PersistenceTest` with `ReferralResourceTest`, `ImportExportTest` or
`MakeAvailabilityTest` to run the others. Each prints a success message, or stops with the
check that failed.

## Design

- **Domain layer:** controllers (`ScheduleController`, `AppointmentController`,
  `ExportController`), registries, and domain classes (`HealthCareProfessional`, `Schedule`,
  `AvailabilityBlock`, `Appointment`, `Referral`, `Resource`, `ResourceAllocation`, ...).
  `ClinicSystem` creates and connects everything.
- **Persistence (SQLite):** **Data Mapper** pattern. Each mapper (`PatientMapper`,
  `ProfessionalMapper`, `ReferralMapper`, `ResourceMapper`, `AppointmentMapper`,
  `StaffMapper`) is the only place with SQL; domain classes never see the database.
  Object-relational structural patterns: **Identity Field** (every table has a primary key,
  e.g. `AvailabilityBlock.blockId`), **Foreign Key Mapping** (e.g. appointment → patient,
  professional, referral) and **Association Table Mapping** (`professional_specialty`,
  `resource_allocation`). Schema: `src/main/resources/schema.sql`.
- **iCal export:** **Gateway** pattern. `ICalGateway` is the only class that uses the iCal4j
  library. Exports leave out sensitive data; a professional's calendar does not show patient
  names.
- **Business rules enforced in code** (also written as OCL): a referral needs a referring
  professional and a requested specialty or professional; an appointment must start before
  it ends; a professional and a resource cannot be double booked.

## Deliverables

| Deliverable | Location |
|---|---|
| Class diagram (single, iteration 3) | `Class_Diagrams/ClassDiagram.puml`, `ClassDiagram.svg` |
| System data model (UML) | `Data_Model/` |
| OCL constraints | `OCL/constraints.ocl` |
| iCal export sequence diagram | `Sequence_Diagrams/exportCalendar.png` |
| Use case diagram | `Use_Case/UseCase_iteration3.png` |
| System sequence diagrams | `SSD/Iteration3/` |
| Interaction diagrams | `Interaction_Diagrams/` |
| Operation contracts | `Operation_Contracts/operation-contracts.md` |
| System operations | `System_Operations/system-operations.md` |
| Fully dressed scenarios | `Fully_Dressed_Scenarios/fully-dressed-scenarios.md` |
| Domain model | `Domain_Model/` |

Iterations are tagged in git: `iteration-2` and `iteration-3`.