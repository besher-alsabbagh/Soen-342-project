import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Data Mapper: moves Patient objects to and from the patient table. */
public class PatientMapper {
    private final Database database;

    public PatientMapper(Database database) {
        this.database = database;
    }

    public void insert(Patient patient) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO patient (patient_id, first_name, last_name, date_of_birth, phone_number) "
                            + "VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, patient.getPatientId());
                ps.setString(2, patient.getFirstName());
                ps.setString(3, patient.getLastName());
                ps.setString(4, SqlValues.text(patient.getDateOfBirth()));
                ps.setString(5, patient.getPhoneNumber());
                ps.executeUpdate();
            }
        });
    }

    public List<Patient> findAll() {
        List<Patient> patients = new ArrayList<>();
        try (Statement statement = database.getConnection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT * FROM patient ORDER BY patient_id")) {
            while (rs.next()) {
                String dob = rs.getString("date_of_birth");
                patients.add(new Patient(
                        rs.getString("patient_id"),
                        rs.getString("first_name"),
                        rs.getString("last_name"),
                        dob == null ? null : LocalDate.parse(dob),
                        rs.getString("phone_number")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load patients", e);
        }
        return patients;
    }
}