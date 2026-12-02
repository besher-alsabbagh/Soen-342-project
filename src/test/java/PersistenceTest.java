import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Saves data through ClinicSystem, closes it, reopens the same database file
 * and checks that everything came back.
 * Run with: mvn compile test-compile exec:java -Dexec.mainClass=PersistenceTest -Dexec.classpathScope=test
 */
public class PersistenceTest {
    private static final String FILE = "persistence_test.db";
    private static final String URL = "jdbc:sqlite:" + FILE;
    private static final LocalDate DAY = LocalDate.of(2026, 12, 7);   // a Monday

    public static void main(String[] args) {
        new File(FILE).delete();

        // ---------- 1. Create and save ----------
        try (ClinicSystem system = new ClinicSystem(URL)) {
            AdministrativeStaff staff = new AdministrativeStaff("S1", "Admin");
            system.getStaff().addStaff(staff);
            system.getPatients().addPatient(new Patient("PAT1", "John", "Smith",
                    LocalDate.of(2000, 1, 1), "5145551234"));

            HealthCareProfessional gp = new HealthCareProfessional("P1", "Ana Lee", "LIC-1", "Family Doctor", false);
            HealthCareProfessional cardio = new HealthCareProfessional("P2", "Ben Roy", "LIC-2", "Cardiologist", true);
            cardio.addSpecialty(new MedicalSpecialty("Cardiology"));
            system.getProfessionals().addProfessional(gp);
            system.getProfessionals().addProfessional(cardio);
            system.getResources().addResource(new Resource("ROOM1", "Exam Room 1", "Room"));

            ScheduleController schedule = system.scheduleController();
            schedule.selectProfessional("P2");
            schedule.makeAvailability(DAY, DAY, RepetitionPattern.WEEKLY,
                    List.of(DayOfWeek.MONDAY), LocalTime.of(9, 0), LocalTime.of(9, 30));
            schedule.makeAvailability(DAY, DAY, RepetitionPattern.WEEKLY,
                    List.of(DayOfWeek.MONDAY), LocalTime.of(9, 30), LocalTime.of(10, 0));

            AppointmentController appointments = system.appointmentController(staff);
            Referral referral = appointments.createReferral("PAT1", "P1", "Cardiology", null,
                    "Chest pain", ReferralPriority.URGENT);
            TimeSlot first = schedule.searchAvailability("P2", null, DAY, DAY).get(0);
            Appointment a1 = appointments.requestAppointment("PAT1", "P2", first,
                    referral.getReferralId()).get();
            appointments.confirmAppointment(a1.getAppointmentId());
            appointments.reserveResource(a1.getAppointmentId(), "ROOM1");
            appointments.recordAdditionalNotes(a1.getAppointmentId(), "Bring previous ECG");
        }

        // ---------- 2. Reopen and check ----------
        try (ClinicSystem system = new ClinicSystem(URL)) {
            check(system.getPatients().findPatient("PAT1").getLastName().equals("Smith"), "Patient not restored");
            check(system.getStaff().findStaff("S1") != null, "Staff not restored");

            HealthCareProfessional cardio = system.getProfessionals().findProfessional("P2");
            check(cardio != null && cardio.isExternal(), "Professional not restored");
            check(cardio.getLicenseNumber().equals("LIC-2"), "License not restored");
            check(cardio.hasSpecialty("cardiology"), "Specialty not restored");
            check(cardio.getAvailabilityCount() == 2, "Expected 2 blocks, got " + cardio.getAvailabilityCount());

            Referral referral = system.getReferrals().findReferral("R1");
            check(referral != null, "Referral not restored");
            check(referral.getType().equals("Cardiology"), "Referral type not restored");
            check(referral.getStatus() == ReferralStatus.SCHEDULED, "Referral status not restored");
            check(referral.getReferringProfessional().getProfessionalId().equals("P1"), "Referring professional lost");

            Appointment a1 = system.getAppointments().findAppointment("A1");
            check(a1 != null, "Appointment not restored");
            check(a1.getStatus() == AppointmentStatus.CONFIRMED, "Status not restored");
            check("Bring previous ECG".equals(a1.getAdditionalNotes()), "Notes not restored");
            check(a1.getReferral() == referral, "Appointment-referral link not restored");
            check(a1.getResourceAllocations().size() == 1, "Resource allocation not restored");

            // The booked slot must still be taken after restart (no double booking)
            List<TimeSlot> free = system.scheduleController().searchAvailability("P2", null, DAY, DAY);
            check(free.size() == 1, "Expected 1 free slot after reload, got " + free.size());

            // New ids continue after the saved ones
            AppointmentController appointments = system.appointmentController(system.getStaff().findStaff("S1"));
            Appointment a2 = appointments.requestAppointment("PAT1", "P2", free.get(0)).get();
            check(a2.getAppointmentId().equals("A2"), "Expected id A2, got " + a2.getAppointmentId());

            // Room is still reserved 9:00-9:30, but 9:30-10:00 touches without overlapping
            appointments.reserveResource(a2.getAppointmentId(), "ROOM1");
        }

        new File(FILE).delete();
        System.out.println("All persistence tests passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}