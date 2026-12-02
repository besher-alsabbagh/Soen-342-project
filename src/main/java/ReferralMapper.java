import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Mapper for Referral. Its links to patient, professionals and specialty
 * are stored as foreign keys (Foreign Key Mapping).
 */
public class ReferralMapper {
    private final Database database;

    public ReferralMapper(Database database) {
        this.database = database;
    }

    public void insert(Referral referral) {
        database.inTransaction(connection -> {
            if (referral.getRequestedSpecialty() != null) {
                SpecialtyRows.ensureExists(connection, referral.getRequestedSpecialty().getName());
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO referral (referral_id, referral_date, clinical_reason, priority, status, "
                            + "patient_id, referring_professional_id, requested_specialty, "
                            + "requested_professional_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, referral.getReferralId());
                ps.setString(2, SqlValues.text(referral.getDate()));
                ps.setString(3, referral.getClinicalReason());
                ps.setString(4, SqlValues.text(referral.getPriority()));
                ps.setString(5, SqlValues.text(referral.getStatus()));
                ps.setString(6, referral.getPatient() == null ? null : referral.getPatient().getPatientId());
                ps.setString(7, referral.getReferringProfessional().getProfessionalId());
                ps.setString(8, referral.getRequestedSpecialty() == null
                        ? null : referral.getRequestedSpecialty().getName());
                ps.setString(9, referral.getRequestedProfessional() == null
                        ? null : referral.getRequestedProfessional().getProfessionalId());
                ps.executeUpdate();
            }
        });
    }

    /** Only the status changes after a referral is created. */
    public void update(Referral referral) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE referral SET status = ? WHERE referral_id = ?")) {
                ps.setString(1, SqlValues.text(referral.getStatus()));
                ps.setString(2, referral.getReferralId());
                ps.executeUpdate();
            }
        });
    }

    public List<Referral> findAll(PatientRegistry patients, ProfessionalRegistry professionals) {
        List<Referral> referrals = new ArrayList<>();
        Connection connection = database.getConnection();
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT * FROM referral ORDER BY referral_id")) {
            while (rs.next()) {
                String patientId = rs.getString("patient_id");
                String specialty = rs.getString("requested_specialty");
                String requestedId = rs.getString("requested_professional_id");
                referrals.add(new Referral(
                        rs.getString("referral_id"),
                        LocalDate.parse(rs.getString("referral_date")),
                        rs.getString("clinical_reason"),
                        ReferralPriority.valueOf(rs.getString("priority")),
                        ReferralStatus.valueOf(rs.getString("status")),
                        patientId == null ? null : patients.findPatient(patientId),
                        professionals.findProfessional(rs.getString("referring_professional_id")),
                        specialty == null ? null : new MedicalSpecialty(specialty),
                        requestedId == null ? null : professionals.findProfessional(requestedId)));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load referrals", e);
        }
        return referrals;
    }
}