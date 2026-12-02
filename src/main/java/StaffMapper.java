import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Data Mapper: moves AdministrativeStaff objects to and from the administrative_staff table. */
public class StaffMapper {
    private final Database database;

    public StaffMapper(Database database) {
        this.database = database;
    }

    public void insert(AdministrativeStaff staff) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO administrative_staff (staff_id, name) VALUES (?, ?)")) {
                ps.setString(1, staff.getStaffId());
                ps.setString(2, staff.getName());
                ps.executeUpdate();
            }
        });
    }

    public List<AdministrativeStaff> findAll() {
        List<AdministrativeStaff> staff = new ArrayList<>();
        try (Statement statement = database.getConnection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT * FROM administrative_staff ORDER BY staff_id")) {
            while (rs.next()) {
                staff.add(new AdministrativeStaff(rs.getString("staff_id"), rs.getString("name")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load staff", e);
        }
        return staff;
    }
}