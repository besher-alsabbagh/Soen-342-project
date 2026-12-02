import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Data Mapper: moves Resource objects to and from the resource table. */
public class ResourceMapper {
    private final Database database;

    public ResourceMapper(Database database) {
        this.database = database;
    }

    public void insert(Resource resource) {
        database.inTransaction(connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO resource (resource_id, name, type) VALUES (?, ?, ?)")) {
                ps.setString(1, resource.getResourceId());
                ps.setString(2, resource.getName());
                ps.setString(3, resource.getType());
                ps.executeUpdate();
            }
        });
    }

    public List<Resource> findAll() {
        List<Resource> resources = new ArrayList<>();
        try (Statement statement = database.getConnection().createStatement();
             ResultSet rs = statement.executeQuery("SELECT * FROM resource ORDER BY resource_id")) {
            while (rs.next()) {
                resources.add(new Resource(rs.getString("resource_id"),
                        rs.getString("name"), rs.getString("type")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load resources", e);
        }
        return resources;
    }
}