import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class Main {
    public static void main(String[] args) throws IOException {
        // Data is stored in clinic.db; it is still there the next time the program runs
        try (ClinicSystem system = new ClinicSystem()) {
            seedIfEmpty(system);

            AdministrativeStaff staff = system.getStaff().findStaff("S1");
            ScheduleController scheduleController = system.scheduleController();
            AppointmentController appointmentController = system.appointmentController(staff);

            System.out.println("Loaded from database: "
                    + system.getProfessionals().getAllProfessionals().size() + " professional(s), "
                    + system.getPatients().getAllPatients().size() + " patient(s), "
                    + system.getAppointments().getAllAppointments().size() + " appointment(s)");

            // Search availability
            List<TimeSlot> freeSlots = scheduleController.searchAvailability(
                    "P1", null,
                    LocalDate.of(2026, 11, 1),
                    LocalDate.of(2026, 11, 30));

            System.out.println("Available slots: " + freeSlots.size());

            // Book appointment
            if (!freeSlots.isEmpty()) {
                Optional<Appointment> booking = appointmentController.requestAppointment(
                        "PAT1", "P1", freeSlots.get(0));

                booking.ifPresent(a -> System.out.println("Appointment booked: "
                        + a.getAppointmentId() + " at " + a.getStartDateTime()));
            }

            // Export P1's calendar to an iCal file
            ExportController exportController = system.exportController();
            int exported = exportController.exportProfessionalCalendar(
                    "P1", LocalDate.of(2026, 11, 1), "P1_calendar.ics");
            System.out.println("Exported " + exported + " appointment(s) to P1_calendar.ics");
        }
    }

    // First run only: create the demo data
    private static void seedIfEmpty(ClinicSystem system) {
        if (system.getStaff().findStaff("S1") == null) {
            system.getStaff().addStaff(new AdministrativeStaff("S1", "Admin"));
        }
        if (system.getPatients().findPatient("PAT1") == null) {
            system.getPatients().addPatient(new Patient(
                    "PAT1", "John", "Smith",
                    LocalDate.of(2000, 1, 1), "5145551234"));
        }
        if (system.getProfessionals().findProfessional("P1") == null) {
            system.getProfessionals().addProfessional(new HealthCareProfessional("P1"));

            ScheduleController scheduleController = system.scheduleController();
            scheduleController.selectProfessional("P1");
            scheduleController.makeAvailability(
                    LocalDate.of(2026, 11, 1),
                    LocalDate.of(2026, 11, 30),
                    RepetitionPattern.WEEKLY,
                    Arrays.asList(DayOfWeek.MONDAY),
                    LocalTime.of(9, 0),
                    LocalTime.of(12, 0));
            System.out.println("Demo data created");
        }
    }
}