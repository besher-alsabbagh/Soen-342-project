import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class ReferralResourceTest {
    public static void main(String[] args) {
        ProfessionalRegistry professionals = new ProfessionalRegistry();
        PatientRegistry patients = new PatientRegistry();
        AppointmentRegistry appointments = new AppointmentRegistry();
        ReferralRegistry referrals = new ReferralRegistry();
        ResourceRegistry resources = new ResourceRegistry();

        HealthCareProfessional gp = new HealthCareProfessional("P1", "Ana Lee", "Family Doctor");
        HealthCareProfessional cardio = new HealthCareProfessional("P2", "Ben Roy", "Cardiologist");
        cardio.addSpecialty(new MedicalSpecialty("Cardiology"));
        professionals.addProfessional(gp);
        professionals.addProfessional(cardio);
        patients.addPatient(new Patient("PAT1", "John", "Smith", LocalDate.of(2000, 1, 1), "5145551234"));
        patients.addPatient(new Patient("PAT2", "Mary", "Jones", LocalDate.of(1990, 5, 5), "5145559999"));
        resources.addResource(new Resource("ROOM1", "Exam Room 1", "Room"));

        AppointmentController controller = new AppointmentController(patients, professionals,
                appointments, referrals, resources, new AdministrativeStaff("S1", "Admin"));

        // 1. Referral needs a referring professional and a specialty or professional
        Referral referral = controller.createReferral("PAT1", "P1", "Cardiology", null,
                "Chest pain", ReferralPriority.URGENT);
        check(referral.getType().equals("Cardiology"), "Referral type should be the specialty");
        check(referral.getStatus() == ReferralStatus.OPEN, "New referral should be OPEN");
        expectFailure(() -> controller.createReferral("PAT1", "P1", null, null, "x", ReferralPriority.ROUTINE),
                "Referral without specialty or professional must be refused");

        // 2. Book an appointment based on the referral
        cardio.addAvailability(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7),
                RepetitionPattern.WEEKLY, List.of(DayOfWeek.MONDAY),
                LocalTime.of(9, 0), LocalTime.of(9, 30));
        cardio.addAvailability(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7),
                RepetitionPattern.WEEKLY, List.of(DayOfWeek.MONDAY),
                LocalTime.of(9, 30), LocalTime.of(10, 0));
        List<TimeSlot> slots = cardio.getFreeSlots(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7));
        check(slots.size() == 2, "Expected 2 free slots but got " + slots.size());

        Optional<Appointment> first = controller.requestAppointment("PAT1", "P2", slots.get(0),
                referral.getReferralId());
        check(first.isPresent(), "First booking should succeed");
        Appointment a1 = first.get();
        check(a1.getReferral() == referral, "Appointment should be linked to the referral");
        check(referral.getStatus() == ReferralStatus.SCHEDULED, "Referral should be SCHEDULED");

        // 3. Resources: no double booking, but back-to-back is fine
        controller.reserveResource(a1.getAppointmentId(), "ROOM1");
        Appointment a2 = controller.requestAppointment("PAT2", "P2", slots.get(1)).get();
        controller.reserveResource(a2.getAppointmentId(), "ROOM1"); // 9:30-10:00 touches, not overlap
        check(resources.findResource("ROOM1").getAllocations().size() == 2, "Back-to-back should be allowed");

        // Overlapping appointment for another professional wanting the same room
        gp.addAvailability(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7),
                RepetitionPattern.WEEKLY, List.of(DayOfWeek.MONDAY),
                LocalTime.of(9, 15), LocalTime.of(9, 45));
        Appointment a3 = controller.requestAppointment("PAT2", "P1",
                gp.getFreeSlots(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7)).get(0)).get();
        expectFailure(() -> controller.reserveResource(a3.getAppointmentId(), "ROOM1"),
                "Overlapping resource booking must be refused");

        // 4. Cancelling frees the resource
        controller.cancelAppointment(a1.getAppointmentId());
        controller.cancelAppointment(a2.getAppointmentId());
        controller.reserveResource(a3.getAppointmentId(), "ROOM1");

        // 5. Notes
        controller.recordAdditionalNotes(a3.getAppointmentId(), "Follow up in 2 weeks");
        check("Follow up in 2 weeks".equals(a3.getAdditionalNotes()), "Notes not saved");

        System.out.println("All referral/resource tests passed");
    }

    private static void expectFailure(Runnable action, String message) {
        try {
            action.run();
        } catch (RuntimeException e) {
            return;
        }
        throw new AssertionError(message);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}