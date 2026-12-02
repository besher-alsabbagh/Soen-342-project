import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Makes sure a medical_specialty row exists before something refers to it. */
final class SpecialtyRows {
    private SpecialtyRows() {
    }

    static void ensureExists(Connection connection, String specialtyName) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT OR IGNORE INTO medical_specialty (name) VALUES (?)")) {
            ps.setString(1, specialtyName);
            ps.executeUpdate();
        }
    }
}