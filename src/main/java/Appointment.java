import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Appointment {
    private String appointmentId;
    private LocalDateTime requestedAt;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private AppointmentStatus status;
    private String additionalNotes;
    private Patient patient;
    private HealthCareProfessional professional;
    private AdministrativeStaff requestedBy;
    private Referral referral;                                   // 0..1
    private List<ResourceAllocation> resourceAllocations = new ArrayList<>();

    public Appointment(String appointmentId, Patient patient,
                       HealthCareProfessional professional,
                       AdministrativeStaff staff, TimeSlot slot) {
        this.appointmentId = appointmentId;
        this.patient = patient;
        this.professional = professional;
        this.requestedBy = staff;
        this.startDateTime = LocalDateTime.of(slot.getDate(), slot.getStartTime());
        this.endDateTime = LocalDateTime.of(slot.getDate(), slot.getEndTime());
        this.requestedAt = LocalDateTime.now();
        this.status = AppointmentStatus.REQUESTED;
    }
    /** Rebuilds a saved appointment from the database (keeps its id, time and status). */
    Appointment(String appointmentId, LocalDateTime requestedAt,
                LocalDateTime startDateTime, LocalDateTime endDateTime,
                AppointmentStatus status, String additionalNotes,
                Patient patient, HealthCareProfessional professional,
                AdministrativeStaff requestedBy, Referral referral) {
        this.appointmentId = appointmentId;
        this.requestedAt = requestedAt;
        this.startDateTime = startDateTime;
        this.endDateTime = endDateTime;
        this.status = status;
        this.additionalNotes = additionalNotes;
        this.patient = patient;
        this.professional = professional;
        this.requestedBy = requestedBy;
        this.referral = referral;
    }

    /** Re-attaches a saved resource reservation without re-checking availability. */
    void restoreAllocation(Resource resource) {
        ResourceAllocation allocation = new ResourceAllocation(this, resource);
        resourceAllocations.add(allocation);
        resource.addAllocation(allocation);
    }

    public void setStatus(AppointmentStatus newStatus) {
        if (newStatus == AppointmentStatus.CONFIRMED && status != AppointmentStatus.REQUESTED) {
            throw new IllegalStateException("Only requested appointments can be confirmed");
        }
        status = newStatus;
    }

    public void cancel() {
        if (status == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException("Appointment is already cancelled");
        }
        status = AppointmentStatus.CANCELLED;
    }

    /** Links this appointment to the referral it is based on. */
    public void setReferral(Referral referral) {
        this.referral = referral;
        if (referral != null) {
            referral.markScheduled();
        }
    }

    /** Free-text notes recorded when closing / finalizing the appointment. */
    public void setAdditionalNotes(String additionalNotes) {
        this.additionalNotes = additionalNotes;
    }

    /** Reserves a resource for this appointment's time; refuses double booking. */
    public void reserveResource(Resource resource) {
        if (!resource.isAvailable(startDateTime, endDateTime)) {
            throw new IllegalStateException(
                    "Resource " + resource.getResourceId() + " is already booked at that time");
        }
        ResourceAllocation allocation = new ResourceAllocation(this, resource);
        resourceAllocations.add(allocation);
        resource.addAllocation(allocation);
    }

    public TimeSlot getTimeSlot() {
        return new TimeSlot(professional.getProfessionalId(),
                startDateTime.toLocalDate(),
                startDateTime.toLocalTime(),
                endDateTime.toLocalTime());
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public String getAdditionalNotes() {
        return additionalNotes;
    }

    public Patient getPatient() {
        return patient;
    }

    public HealthCareProfessional getProfessional() {
        return professional;
    }

    public AdministrativeStaff getRequestedBy() {
        return requestedBy;
    }

    public Referral getReferral() {
        return referral;
    }

    public List<ResourceAllocation> getResourceAllocations() {
        return resourceAllocations;
    }
}