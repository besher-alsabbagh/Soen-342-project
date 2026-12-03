import java.io.IOException;
import java.io.PrintStream;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Text menu for the clinic system. The user picks everything from numbered
 * lists (professionals, patients, slots, appointments, referrals, resources),
 * so no ids have to be typed. All changes are saved to the database.
 */
public class ConsoleApp {
    private final ClinicSystem system;
    private final Scanner in;
    private final PrintStream out;
    private final ScheduleController scheduleController;
    private final AppointmentController appointmentController;
    private final ExportController exportController;

    public ConsoleApp(ClinicSystem system, Scanner in, PrintStream out) {
        this.system = system;
        this.in = in;
        this.out = out;
        seedDemoData();
        this.scheduleController = system.scheduleController();
        this.appointmentController = system.appointmentController(system.getStaff().findStaff("S1"));
        this.exportController = system.exportController();
    }

    public void run() {
        out.println("=== SOEN 342 Clinic Scheduling ===");
        while (true) {
            out.println();
            out.println("1) Search availability and book an appointment");
            out.println("2) Manage appointments (confirm, cancel, notes, resources)");
            out.println("3) Make availability for a professional");
            out.println("4) Create a referral");
            out.println("5) Export a calendar (iCal)");
            out.println("6) Import / export availability (CSV)");
            out.println("7) Add a patient, professional or resource");
            out.println("8) Show all data");
            out.println("0) Exit");
            int choice = readInt("Choose: ", 0, 8);
            if (choice == 0) {
                out.println("Goodbye. All changes are saved in the database.");
                return;
            }
            try {
                switch (choice) {
                    case 1 -> searchAndBook();
                    case 2 -> manageAppointments();
                    case 3 -> makeAvailability();
                    case 4 -> createReferral();
                    case 5 -> exportCalendar();
                    case 6 -> csvMenu();
                    case 7 -> addMenu();
                    case 8 -> showAll();
                    default -> { }
                }
            } catch (IOException | RuntimeException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ 1
    private void searchAndBook() {
        out.println("Search by:  1) professional   2) specialty   3) all professionals");
        int by = readInt("Choose: ", 1, 3);
        String professionalId = null;
        String specialty = null;
        if (by == 1) {
            HealthCareProfessional p = pickProfessional("Professional");
            if (p == null) return;
            professionalId = p.getProfessionalId();
        } else if (by == 2) {
            specialty = readText("Specialty (e.g. Cardiology): ");
        }
        LocalDate start = readDate("From date", LocalDate.now());
        LocalDate end = readDate("To date", start.plusWeeks(4));

        List<TimeSlot> slots = scheduleController.searchAvailability(professionalId, specialty, start, end);
        if (slots.isEmpty()) {
            out.println("No free slots found.");
            return;
        }
        TimeSlot slot = pick("Free slots", slots, this::describeSlot);
        if (slot == null) return;

        Patient patient = pickPatient();
        if (patient == null) return;

        String referralId = null;
        List<Referral> openReferrals = new ArrayList<>();
        for (Referral r : system.getReferrals().getAllReferrals()) {
            if (r.getStatus() == ReferralStatus.OPEN && r.getPatient() == patient) {
                openReferrals.add(r);
            }
        }
        if (!openReferrals.isEmpty() && readYesNo("Link it to one of this patient's open referrals?")) {
            Referral referral = pick("Open referrals", openReferrals, this::describeReferral);
            if (referral != null) referralId = referral.getReferralId();
        }

        Optional<Appointment> booking = referralId == null
                ? appointmentController.requestAppointment(patient.getPatientId(), slot.getProfessionalId(), slot)
                : appointmentController.requestAppointment(patient.getPatientId(), slot.getProfessionalId(), slot, referralId);
        if (booking.isPresent()) {
            out.println("Booked: " + describeAppointment(booking.get()));
        } else {
            out.println("That slot is no longer available.");
        }
    }

    // ------------------------------------------------------------------ 2
    private void manageAppointments() {
        List<Appointment> appointments = system.getAppointments().getAllAppointments();
        if (appointments.isEmpty()) {
            out.println("No appointments yet.");
            return;
        }
        Appointment a = pick("Appointments", appointments, this::describeAppointment);
        if (a == null) return;

        out.println("1) Confirm   2) Cancel   3) Record additional notes   4) Reserve a resource");
        int action = readInt("Choose: ", 1, 4);
        switch (action) {
            case 1 -> appointmentController.confirmAppointment(a.getAppointmentId());
            case 2 -> appointmentController.cancelAppointment(a.getAppointmentId());
            case 3 -> appointmentController.recordAdditionalNotes(a.getAppointmentId(), readText("Notes: "));
            case 4 -> {
                Resource r = pick("Resources", system.getResources().getAllResources(),
                        res -> res.getResourceId() + "  " + res.getName() + " (" + res.getType() + ")");
                if (r == null) return;
                appointmentController.reserveResource(a.getAppointmentId(), r.getResourceId());
            }
            default -> { }
        }
        out.println("Updated: " + describeAppointment(a));
    }

    // ------------------------------------------------------------------ 3
    private void makeAvailability() {
        HealthCareProfessional p = pickProfessional("Professional");
        if (p == null) return;
        scheduleController.selectProfessional(p.getProfessionalId());

        LocalDate start = readDate("Start date", LocalDate.now());
        LocalDate end = readDate("End date", start.plusWeeks(4));
        out.println("Repeat:  1) weekly   2) monthly");
        RepetitionPattern pattern = readInt("Choose: ", 1, 2) == 1
                ? RepetitionPattern.WEEKLY : RepetitionPattern.MONTHLY;
        DayOfWeek day = pick("Day of the week", List.of(DayOfWeek.values()), DayOfWeek::toString);
        if (day == null) return;
        LocalTime from = readTime("Start time (HH:mm)");
        LocalTime to = readTime("End time (HH:mm)");

        scheduleController.makeAvailability(start, end, pattern, List.of(day), from, to);
        out.println("Availability added for " + describeProfessional(p) + ".");
    }

    // ------------------------------------------------------------------ 4
    private void createReferral() {
        Patient patient = pickPatient();
        if (patient == null) return;
        HealthCareProfessional referring = pickProfessional("Referring professional");
        if (referring == null) return;

        out.println("Refer to:  1) a specialty   2) a specific professional");
        String specialty = null;
        String requestedId = null;
        if (readInt("Choose: ", 1, 2) == 1) {
            specialty = readText("Specialty: ");
        } else {
            HealthCareProfessional requested = pickProfessional("Requested professional");
            if (requested == null) return;
            requestedId = requested.getProfessionalId();
        }
        String reason = readText("Clinical reason: ");
        ReferralPriority priority = pick("Priority", List.of(ReferralPriority.values()), ReferralPriority::toString);
        if (priority == null) return;

        Referral referral = appointmentController.createReferral(patient.getPatientId(),
                referring.getProfessionalId(), specialty, requestedId, reason, priority);
        out.println("Created: " + describeReferral(referral));
    }

    // ------------------------------------------------------------------ 5
    private void exportCalendar() throws IOException {
        out.println("Export the calendar of:  1) a professional   2) a patient   3) a referral type");
        int by = readInt("Choose: ", 1, 3);
        LocalDate start = readDate("Include appointments from", LocalDate.now());
        int count;
        String file;
        if (by == 1) {
            HealthCareProfessional p = pickProfessional("Professional");
            if (p == null) return;
            file = readTextOrDefault("File name", p.getProfessionalId() + "_calendar.ics");
            count = exportController.exportProfessionalCalendar(p.getProfessionalId(), start, file);
        } else if (by == 2) {
            Patient patient = pickPatient();
            if (patient == null) return;
            file = readTextOrDefault("File name", patient.getPatientId() + "_calendar.ics");
            count = exportController.exportPatientCalendar(patient.getPatientId(), start, file);
        } else {
            String type = readText("Referral type (e.g. Cardiology): ");
            file = readTextOrDefault("File name", type.replaceAll("\\W", "") + "_calendar.ics");
            count = exportController.exportReferralTypeCalendar(type, start, file);
        }
        out.println("Exported " + count + " appointment(s) to " + file);
    }

    // ------------------------------------------------------------------ 6
    private void csvMenu() throws IOException {
        out.println("1) Import availability from CSV   2) Export availability to CSV");
        if (readInt("Choose: ", 1, 2) == 1) {
            String file = readTextOrDefault("File name", "sample_availability.csv");
            out.println("Imported " + scheduleController.importFromCSV(file) + " slot(s).");
        } else {
            String file = readTextOrDefault("File name", "availability_export.csv");
            out.println("Exported " + scheduleController.exportToCSV(file) + " slot(s) to " + file);
        }
    }

    // ------------------------------------------------------------------ 7
    private void addMenu() {
        out.println("Add:  1) patient   2) professional   3) resource");
        int what = readInt("Choose: ", 1, 3);
        if (what == 1) {
            String id = readText("Patient id: ");
            Patient patient = new Patient(id, readText("First name: "), readText("Last name: "),
                    readDate("Date of birth", LocalDate.of(2000, 1, 1)), readText("Phone: "));
            system.getPatients().addPatient(patient);
            out.println("Added patient " + describePatient(patient));
        } else if (what == 2) {
            HealthCareProfessional p = new HealthCareProfessional(readText("Professional id: "),
                    readText("Name: "), readText("License number: "), readText("Type (e.g. Cardiologist): "),
                    readYesNo("External professional?"));
            String specialty = readTextOrDefault("Specialty (Enter for none)", "");
            if (!specialty.isEmpty()) {
                p.addSpecialty(new MedicalSpecialty(specialty));
            }
            system.getProfessionals().addProfessional(p);
            out.println("Added professional " + describeProfessional(p));
        } else {
            Resource r = new Resource(readText("Resource id: "), readText("Name: "),
                    readText("Type (e.g. Room, Equipment): "));
            system.getResources().addResource(r);
            out.println("Added resource " + r.getResourceId() + " " + r.getName());
        }
    }

    // ------------------------------------------------------------------ 8
    private void showAll() {
        printList("Professionals", system.getProfessionals().getAllProfessionals(), this::describeProfessional);
        printList("Patients", system.getPatients().getAllPatients(), this::describePatient);
        printList("Appointments", system.getAppointments().getAllAppointments(), this::describeAppointment);
        printList("Referrals", system.getReferrals().getAllReferrals(), this::describeReferral);
        printList("Resources", system.getResources().getAllResources(),
                r -> r.getResourceId() + "  " + r.getName() + " (" + r.getType() + ")");
    }

    // ================================================================== helpers
    private HealthCareProfessional pickProfessional(String title) {
        return pick(title, system.getProfessionals().getAllProfessionals(), this::describeProfessional);
    }

    private Patient pickPatient() {
        return pick("Patient", system.getPatients().getAllPatients(), this::describePatient);
    }

    /** Shows a numbered list and returns the chosen item, or null for 0 / empty list. */
    private <T> T pick(String title, List<T> items, Function<T, String> label) {
        if (items.isEmpty()) {
            out.println(title + ": none available.");
            return null;
        }
        printList(title, items, label);
        int choice = readInt("Pick a number (0 to go back): ", 0, items.size());
        return choice == 0 ? null : items.get(choice - 1);
    }

    private <T> void printList(String title, List<T> items, Function<T, String> label) {
        out.println("--- " + title + " ---");
        if (items.isEmpty()) {
            out.println("  (none)");
        }
        for (int i = 0; i < items.size(); i++) {
            out.println("  " + (i + 1) + ") " + label.apply(items.get(i)));
        }
    }

    private String describeProfessional(HealthCareProfessional p) {
        String name = p.getName() == null ? "(no name)" : p.getName();
        String type = p.getProfessionalType() == null ? "" : " - " + p.getProfessionalType();
        List<String> specialties = new ArrayList<>();
        for (MedicalSpecialty s : p.getSpecialties()) {
            specialties.add(s.getName());
        }
        return p.getProfessionalId() + "  " + name + type
                + (specialties.isEmpty() ? "" : " " + specialties)
                + (p.isExternal() ? " (external)" : "");
    }

    private String describePatient(Patient patient) {
        return patient.getPatientId() + "  " + patient.getFirstName() + " " + patient.getLastName();
    }

    private String describeSlot(TimeSlot slot) {
        HealthCareProfessional p = system.getProfessionals().findProfessional(slot.getProfessionalId());
        String who = p == null || p.getName() == null ? slot.getProfessionalId() : p.getName();
        return slot.getDate() + " " + slot.getDate().getDayOfWeek() + "  "
                + slot.getStartTime() + "-" + slot.getEndTime() + "  with " + who;
    }

    private String describeAppointment(Appointment a) {
        HealthCareProfessional p = a.getProfessional();
        String who = p.getName() == null ? p.getProfessionalId() : p.getName();
        StringBuilder text = new StringBuilder(a.getAppointmentId() + "  "
                + a.getStartDateTime().toLocalDate() + " " + a.getStartDateTime().toLocalTime()
                + "-" + a.getEndDateTime().toLocalTime()
                + "  " + a.getPatient().getFirstName() + " " + a.getPatient().getLastName()
                + " with " + who + "  [" + a.getStatus() + "]");
        if (a.getReferral() != null) {
            text.append("  referral: ").append(a.getReferral().getType());
        }
        if (!a.getResourceAllocations().isEmpty()) {
            List<String> names = new ArrayList<>();
            for (ResourceAllocation r : a.getResourceAllocations()) {
                names.add(r.getResource().getName());
            }
            text.append("  resources: ").append(names);
        }
        if (a.getAdditionalNotes() != null) {
            text.append("  notes: ").append(a.getAdditionalNotes());
        }
        return text.toString();
    }

    private String describeReferral(Referral r) {
        String patient = r.getPatient() == null ? "?" : r.getPatient().getFirstName() + " " + r.getPatient().getLastName();
        return r.getReferralId() + "  " + r.getType() + " for " + patient
                + "  (" + r.getPriority() + ", " + r.getStatus() + ")";
    }

    // ------------------------------------------------------------------ input
    private String readLine(String prompt) {
        out.print(prompt);
        if (!in.hasNextLine()) {
            throw new IllegalStateException("No more input");
        }
        return in.nextLine().trim();
    }

    private String readText(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) return text;
            out.println("Please enter a value.");
        }
    }

    private String readTextOrDefault(String prompt, String defaultValue) {
        String text = readLine(prompt + (defaultValue.isEmpty() ? ": " : " [" + defaultValue + "]: "));
        return text.isEmpty() ? defaultValue : text;
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) return value;
            } catch (NumberFormatException ignored) {
                // fall through to the message below
            }
            out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt + " (y/n): ").toLowerCase();
            if (text.startsWith("y")) return true;
            if (text.startsWith("n")) return false;
        }
    }

    private LocalDate readDate(String prompt, LocalDate defaultValue) {
        while (true) {
            String text = readLine(prompt + " (yyyy-mm-dd) [" + defaultValue + "]: ");
            if (text.isEmpty()) return defaultValue;
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                out.println("Invalid date, use the format 2026-12-07.");
            }
        }
    }

    private LocalTime readTime(String prompt) {
        while (true) {
            String text = readLine(prompt + ": ");
            try {
                return LocalTime.parse(text.length() == 4 ? "0" + text : text);
            } catch (DateTimeParseException e) {
                out.println("Invalid time, use the format 09:30.");
            }
        }
    }

    // ------------------------------------------------------------------ demo data
    /** Adds a small set of demo data the first time, so the menu has something to show. */
    private void seedDemoData() {
        if (system.getStaff().findStaff("S1") == null) {
            system.getStaff().addStaff(new AdministrativeStaff("S1", "Front Desk"));
        }
        if (system.getPatients().findPatient("PAT1") == null) {
            system.getPatients().addPatient(new Patient("PAT1", "John", "Smith", LocalDate.of(2000, 1, 1), "5145551234"));
        }
        if (system.getPatients().findPatient("PAT2") == null) {
            system.getPatients().addPatient(new Patient("PAT2", "Mary", "Jones", LocalDate.of(1990, 5, 5), "5145559999"));
        }
        if (system.getResources().findResource("ROOM1") == null) {
            system.getResources().addResource(new Resource("ROOM1", "Exam Room 1", "Room"));
        }
        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        if (system.getProfessionals().findProfessional("P2") == null) {
            HealthCareProfessional cardio = new HealthCareProfessional("P2", "Ben Roy", "LIC-2", "Cardiologist", false);
            cardio.addSpecialty(new MedicalSpecialty("Cardiology"));
            system.getProfessionals().addProfessional(cardio);
            addDemoSlots("P2", nextMonday, DayOfWeek.MONDAY);
        }
        if (system.getProfessionals().findProfessional("P3") == null) {
            HealthCareProfessional gp = new HealthCareProfessional("P3", "Ana Lee", "LIC-3", "Family Doctor", false);
            gp.addSpecialty(new MedicalSpecialty("Family Medicine"));
            system.getProfessionals().addProfessional(gp);
            addDemoSlots("P3", nextMonday.plusDays(2), DayOfWeek.WEDNESDAY);
        }
    }

    private void addDemoSlots(String professionalId, LocalDate start, DayOfWeek day) {
        ScheduleController schedule = system.scheduleController();
        schedule.selectProfessional(professionalId);
        LocalDate end = start.plusWeeks(4);
        for (LocalTime t = LocalTime.of(9, 0); t.isBefore(LocalTime.of(11, 0)); t = t.plusMinutes(30)) {
            schedule.makeAvailability(start, end, RepetitionPattern.WEEKLY, List.of(day), t, t.plusMinutes(30));
        }
    }
}