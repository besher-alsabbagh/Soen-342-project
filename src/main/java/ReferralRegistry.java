import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReferralRegistry {
    private List<Referral> referrals = new ArrayList<>();
    private int nextId = 1;

    public Referral createReferral(LocalDate date, String clinicalReason,
                                   ReferralPriority priority, Patient patient,
                                   HealthCareProfessional referringProfessional,
                                   MedicalSpecialty requestedSpecialty,
                                   HealthCareProfessional requestedProfessional) {
        Referral referral = new Referral("R" + nextId, date, clinicalReason, priority,
                patient, referringProfessional, requestedSpecialty, requestedProfessional);
        nextId++;
        referrals.add(referral);
        return referral;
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