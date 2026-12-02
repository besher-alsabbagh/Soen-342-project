import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Mapper for Appointment. Patient, professional, staff and referral are
 * Foreign Key Mappings; reserved resources use Association Table Mapping
 * through resource_allocation.
 */
public class AppointmentMapper {
    private final Database database;

    public AppointmentMapper(Database database) {
        this.database = database;
    }

    public void insert(Appointment appointment) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO appointment (appointment_id, requested_at, start_date_time, end_date_time, "
                            + "status, additional_notes, patient_id, professional_id, requested_by, referral_id) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, appointment.getAppointmentId());
                ps.setString(2, SqlValues.text(appointment.getRequestedAt()));
                ps.setString(3, SqlValues.text(appointment.getStartDateTime()));
                ps.setString(4, SqlValues.text(appointment.getEndDateTime()));
                ps.setString(5, SqlValues.text(appointment.getStatus()));
                ps.setString(6, appointment.getAdditionalNotes());
                ps.setString(7, appointment.getPatient().getPatientId());
                ps.setString(8, appointment.getProfessional().getProfessionalId());
                ps.setString(9, appointment.getRequestedBy() == null
                        ? null : appointment.getRequestedBy().getStaffId());
                ps.setString(10, appointment.getReferral() == null
                        ? null : appointment.getReferral().getReferralId());
                ps.executeUpdate();
            }
            saveAllocations(connection, appointment);
        });
    }

    /** Saves status, notes, referral link and any new resource reservations. */
    public void update(Appointment appointment) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE appointment SET status = ?, additional_notes = ?, referral_id = ? "
                            + "WHERE appointment_id = ?")) {
                ps.setString(1, SqlValues.text(appointment.getStatus()));
                ps.setString(2, appointment.getAdditionalNotes());
                ps.setString(3, appointment.getReferral() == null
                        ? null : appointment.getReferral().getReferralId());
                ps.setString(4, appointment.getAppointmentId());
                ps.executeUpdate();
            }
            saveAllocations(connection, appointment);
        });
    }

    private void saveAllocations(Connection connection, Appointment appointment) throws SQLException {
        for (ResourceAllocation allocation : appointment.getResourceAllocations()) {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR IGNORE INTO resource_allocation (appointment_id, resource_id) VALUES (?, ?)")) {
                ps.setString(1, appointment.getAppointmentId());
                ps.setString(2, allocation.getResource().getResourceId());
                ps.executeUpdate();
            }
        }
    }

    public List<Appointment> findAll(PatientRegistry patients, ProfessionalRegistry professionals,
                                     StaffRegistry staff, ReferralRegistry referrals,
                                     ResourceRegistry resources) {
        Map<String, Appointment> byId = new HashMap<>();
        List<Appointment> appointments = new ArrayList<>();
        Connection connection = database.getConnection();
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT * FROM appointment ORDER BY start_date_time")) {
            while (rs.next()) {
                String staffId = rs.getString("requested_by");
                String referralId = rs.getString("referral_id");
                Appointment appointment = new Appointment(
                        rs.getString("appointment_id"),
                        LocalDateTime.parse(rs.getString("requested_at")),
                        LocalDateTime.parse(rs.getString("start_date_time")),
                        LocalDateTime.parse(rs.getString("end_date_time")),
                        AppointmentStatus.valueOf(rs.getString("status")),
                        rs.getString("additional_notes"),
                        patients.findPatient(rs.getString("patient_id")),
                        professionals.findProfessional(rs.getString("professional_id")),
                        staffId == null ? null : staff.findStaff(staffId),
                        referralId == null ? null : referrals.findReferral(referralId));
                appointments.add(appointment);
                byId.put(appointment.getAppointmentId(), appointment);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load appointments", e);
        }

        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT appointment_id, resource_id FROM resource_allocation")) {
            while (rs.next()) {
                Appointment appointment = byId.get(rs.getString("appointment_id"));
                Resource resource = resources.findResource(rs.getString("resource_id"));
                if (appointment != null && resource != null) {
                    appointment.restoreAllocation(resource);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load resource allocations", e);
        }
        return appointments;
    }
}