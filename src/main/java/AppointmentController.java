import java.time.LocalDate;
import java.util.Optional;

public class AppointmentController {
    private PatientRegistry patientRegistry;
    private ProfessionalRegistry professionalRegistry;
    private AppointmentRegistry appointmentRegistry;
    private ReferralRegistry referralRegistry;
    private ResourceRegistry resourceRegistry;
    private AdministrativeStaff currentStaff;

    public AppointmentController(PatientRegistry patientRegistry,
                                 ProfessionalRegistry professionalRegistry,
                                 AppointmentRegistry appointmentRegistry,
                                 AdministrativeStaff currentStaff) {
        this(patientRegistry, professionalRegistry, appointmentRegistry,
                new ReferralRegistry(), new ResourceRegistry(), currentStaff);
    }

    public AppointmentController(PatientRegistry patientRegistry,
                                 ProfessionalRegistry professionalRegistry,
                                 AppointmentRegistry appointmentRegistry,
                                 ReferralRegistry referralRegistry,
                                 ResourceRegistry resourceRegistry,
                                 AdministrativeStaff currentStaff) {
        this.patientRegistry = patientRegistry;
        this.professionalRegistry = professionalRegistry;
        this.appointmentRegistry = appointmentRegistry;
        this.referralRegistry = referralRegistry;
        this.resourceRegistry = resourceRegistry;
        this.currentStaff = currentStaff;
    }

    // Returns empty if the slot is not available
    public Optional<Appointment> requestAppointment(String patientId,
                                                    String professionalId,
                                                    TimeSlot slot) {
        Patient patient = patientRegistry.findPatient(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found");
        }

        HealthCareProfessional professional = professionalRegistry.findProfessional(professionalId);
        if (professional == null) {
            throw new IllegalArgumentException("Professional not found");
        }

        if (!professional.isAvailable(slot)) {
            return Optional.empty();
        }

        Appointment appointment = appointmentRegistry.createAppointment(
                patient, professional, currentStaff, slot);
        professional.addAppointment(appointment);
        return Optional.of(appointment);
    }

    // Same as above, but the appointment is based on an existing referral
    public Optional<Appointment> requestAppointment(String patientId,
                                                    String professionalId,
                                                    TimeSlot slot,
                                                    String referralId) {
        Referral referral = findReferralOrThrow(referralId);
        Optional<Appointment> booking = requestAppointment(patientId, professionalId, slot);
        booking.ifPresent(appointment -> {
            appointment.setReferral(referral);
            appointmentRegistry.save(appointment);
            referralRegistry.save(referral);
        });
        return booking;
    }

    public void confirmAppointment(String appointmentId) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointmentRegistry.save(appointment);
    }

    public void cancelAppointment(String appointmentId) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        appointment.cancel();
        appointmentRegistry.save(appointment);
    }

    public void recordAdditionalNotes(String appointmentId, String notes) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        appointment.setAdditionalNotes(notes);
        appointmentRegistry.save(appointment);
    }

    public void reserveResource(String appointmentId, String resourceId) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        Resource resource = resourceRegistry.findResource(resourceId);
        if (resource == null) {
            throw new IllegalArgumentException("Resource not found");
        }
        appointment.reserveResource(resource);
        appointmentRegistry.save(appointment);
    }

    // Pass null for requestedSpecialty or requestedProfessionalId, but not both
    public Referral createReferral(String patientId, String referringProfessionalId,
                                   String requestedSpecialty, String requestedProfessionalId,
                                   String clinicalReason, ReferralPriority priority) {
        Patient patient = patientRegistry.findPatient(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found");
        }
        HealthCareProfessional referring = professionalRegistry.findProfessional(referringProfessionalId);
        if (referring == null) {
            throw new IllegalArgumentException("Referring professional not found");
        }
        HealthCareProfessional requested = null;
        if (requestedProfessionalId != null) {
            requested = professionalRegistry.findProfessional(requestedProfessionalId);
            if (requested == null) {
                throw new IllegalArgumentException("Requested professional not found");
            }
        }
        MedicalSpecialty specialty = requestedSpecialty == null
                ? null : new MedicalSpecialty(requestedSpecialty);

        return referralRegistry.createReferral(LocalDate.now(), clinicalReason, priority,
                patient, referring, specialty, requested);
    }

    private Appointment findAppointmentOrThrow(String appointmentId) {
        Appointment appointment = appointmentRegistry.findAppointment(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found");
        }
        return appointment;
    }

    private Referral findReferralOrThrow(String referralId) {
        Referral referral = referralRegistry.findReferral(referralId);
        if (referral == null) {
            throw new IllegalArgumentException("Referral not found");
        }
        return referral;
    }
}