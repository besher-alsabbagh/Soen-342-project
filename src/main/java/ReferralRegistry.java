import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReferralRegistry {
    private List<Referral> referrals = new ArrayList<>();
    private int nextId = 1;
    private ReferralMapper mapper;   // null = in memory only

    public ReferralRegistry() {
    }

    public ReferralRegistry(ReferralMapper mapper, PatientRegistry patients,
                            ProfessionalRegistry professionals) {
        this.mapper = mapper;
        this.referrals = mapper.findAll(patients, professionals);
        List<String> ids = new ArrayList<>();
        for (Referral referral : referrals) {
            ids.add(referral.getReferralId());
        }
        this.nextId = SqlValues.nextId(ids);
    }

    public Referral createReferral(LocalDate date, String clinicalReason,
                                   ReferralPriority priority, Patient patient,
                                   HealthCareProfessional referringProfessional,
                                   MedicalSpecialty requestedSpecialty,
                                   HealthCareProfessional requestedProfessional) {
        Referral referral = new Referral("R" + nextId, date, clinicalReason, priority,
                patient, referringProfessional, requestedSpecialty, requestedProfessional);
        if (mapper != null) {
            mapper.insert(referral);
        }
        nextId++;
        referrals.add(referral);
        return referral;
    }

    /** Saves a referral's status change. */
    public void save(Referral referral) {
        if (mapper != null) {
            mapper.update(referral);
        }
    }

    public Referral findReferral(String referralId) {
        for (Referral referral : referrals) {
            if (referralId.equals(referral.getReferralId())) {
                return referral;
            }
        }
        return null;
    }

    public List<Referral> getAllReferrals() {
        return referrals;
    }
}