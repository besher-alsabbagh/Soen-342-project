import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Mapper for HealthCareProfessional and the objects it owns:
 * its specialties (Association Table Mapping through professional_specialty)
 * and its schedule's availability blocks (Foreign Key Mapping + Identity Field).
 */
public class ProfessionalMapper {
    private final Database database;

    public ProfessionalMapper(Database database) {
        this.database = database;
    }

    public void insert(HealthCareProfessional professional) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO health_care_professional "
                            + "(professional_id, name, license_number, professional_type, is_external) "
                            + "VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, professional.getProfessionalId());
                ps.setString(2, professional.getName());
                ps.setString(3, professional.getLicenseNumber());
                ps.setString(4, professional.getProfessionalType());
                ps.setInt(5, professional.isExternal() ? 1 : 0);
                ps.executeUpdate();
            }
            saveSpecialtiesAndBlocks(connection, professional);
        });
    }

    /** Saves changed fields, new specialties and new availability blocks. */
    public void update(HealthCareProfessional professional) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE health_care_professional SET name = ?, license_number = ?, "
                            + "professional_type = ?, is_external = ? WHERE professional_id = ?")) {
                ps.setString(1, professional.getName());
                ps.setString(2, professional.getLicenseNumber());
                ps.setString(3, professional.getProfessionalType());
                ps.setInt(4, professional.isExternal() ? 1 : 0);
                ps.setString(5, professional.getProfessionalId());
                ps.executeUpdate();
            }
            saveSpecialtiesAndBlocks(connection, professional);
        });
    }

    private void saveSpecialtiesAndBlocks(Connection connection, HealthCareProfessional professional)
            throws SQLException {
        for (MedicalSpecialty specialty : professional.getSpecialties()) {
            SpecialtyRows.ensureExists(connection, specialty.getName());
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR IGNORE INTO professional_specialty (professional_id, specialty_name) "
                            + "VALUES (?, ?)")) {
                ps.setString(1, professional.getProfessionalId());
                ps.setString(2, specialty.getName());
                ps.executeUpdate();
            }
        }

        // Blocks are never edited once created, so only unsaved ones (no id yet) are inserted
        for (AvailabilityBlock block : professional.getSchedule().getBlocks()) {
            if (block.getBlockId() != null) {
                continue;
            }
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO availability_block (professional_id, day_of_week, start_time, end_time, "
                            + "start_date, end_date, repetition_pattern) VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                ps.setString(1, professional.getProfessionalId());
                ps.setString(2, block.getDayOfWeek().name());
                ps.setString(3, SqlValues.text(block.getStartTime()));
                ps.setString(4, SqlValues.text(block.getEndTime()));
                ps.setString(5, SqlValues.text(block.getStartDate()));
                ps.setString(6, SqlValues.text(block.getEndDate()));
                ps.setString(7, block.getRepetitionPattern().name());
                ps.executeUpdate();
            }
            block.setBlockId(database.lastInsertId());
        }
    }

    public List<HealthCareProfessional> findAll() {
        List<HealthCareProfessional> professionals = new ArrayList<>();
        Connection connection = database.getConnection();
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT * FROM health_care_professional ORDER BY professional_id")) {
            while (rs.next()) {
                professionals.add(new HealthCareProfessional(
                        rs.getString("professional_id"),
                        rs.getString("name"),
                        rs.getString("license_number"),
                        rs.getString("professional_type"),
                        rs.getInt("is_external") == 1));
            }
            for (HealthCareProfessional professional : professionals) {
                loadSpecialties(connection, professional);
                loadBlocks(connection, professional);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load professionals", e);
        }
        return professionals;
    }

    private void loadSpecialties(Connection connection, HealthCareProfessional professional)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT specialty_name FROM professional_specialty WHERE professional_id = ?")) {
            ps.setString(1, professional.getProfessionalId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    professional.addSpecialty(new MedicalSpecialty(rs.getString("specialty_name")));
                }
            }
        }
    }

    private void loadBlocks(Connection connection, HealthCareProfessional professional)
            throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT * FROM availability_block WHERE professional_id = ? ORDER BY block_id")) {
            ps.setString(1, professional.getProfessionalId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AvailabilityBlock block = new AvailabilityBlock(
                            DayOfWeek.valueOf(rs.getString("day_of_week")),
                            LocalTime.parse(rs.getString("start_time")),
                            LocalTime.parse(rs.getString("end_time")),
                            LocalDate.parse(rs.getString("start_date")),
                            LocalDate.parse(rs.getString("end_date")),
                            RepetitionPattern.valueOf(rs.getString("repetition_pattern")));
                    block.setBlockId(rs.getLong("block_id"));
                    professional.getSchedule().addBlock(block);
                }
            }
        }
    }
}