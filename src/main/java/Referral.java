import java.time.LocalDate;

public class Referral {
    private String referralId;
    private LocalDate date;
    private String clinicalReason;
    private ReferralPriority priority;
    private ReferralStatus status;
    private Patient patient;
    private HealthCareProfessional referringProfessional;   // 1 (required)
    private MedicalSpecialty requestedSpecialty;            // 0..1
    private HealthCareProfessional requestedProfessional;   // 0..1

    public Referral(String referralId, LocalDate date, String clinicalReason,
                    ReferralPriority priority, Patient patient,
                    HealthCareProfessional referringProfessional,
                    MedicalSpecialty requestedSpecialty,
                    HealthCareProfessional requestedProfessional) {
        if (referringProfessional == null) {
            throw new IllegalArgumentException("A referral must identify a referring professional");
        }
        if (requestedSpecialty == null && requestedProfessional == null) {
            throw new IllegalArgumentException(
                    "A referral must identify a requested specialty or professional");
        }
        this.referralId = referralId;
        this.date = date;
        this.clinicalReason = clinicalReason;
        this.priority = priority;
        this.status = ReferralStatus.OPEN;
        this.patient = patient;
        this.referringProfessional = referringProfessional;
        this.requestedSpecialty = requestedSpecialty;
        this.requestedProfessional = requestedProfessional;
    }
    /** Rebuilds a saved referral from the database (keeps its status). */
    Referral(String referralId, LocalDate date, String clinicalReason,
             ReferralPriority priority, ReferralStatus status, Patient patient,
             HealthCareProfessional referringProfessional,
             MedicalSpecialty requestedSpecialty,
             HealthCareProfessional requestedProfessional) {
        this(referralId, date, clinicalReason, priority, patient,
                referringProfessional, requestedSpecialty, requestedProfessional);
        this.status = status;
    }
    public String getType() {
        if (requestedSpecialty != null) {
            return requestedSpecialty.getName();
        }
        return requestedProfessional.getProfessionalType();
    }

    public void markScheduled() {
        status = ReferralStatus.SCHEDULED;
    }

    public void close() {
        status = ReferralStatus.CLOSED;
    }

    public String getReferralId() {
        return referralId;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getClinicalReason() {
        return clinicalReason;
    }

    public ReferralPriority getPriority() {
        return priority;
    }

    public ReferralStatus getStatus() {
        return status;
    }

    public Patient getPatient() {
        return patient;
    }

    public HealthCareProfessional getReferringProfessional() {
        return referringProfessional;
    }

    public MedicalSpecialty getRequestedSpecialty() {
        return requestedSpecialty;
    }

    public HealthCareProfessional getRequestedProfessional() {
        return requestedProfessional;
    }
}