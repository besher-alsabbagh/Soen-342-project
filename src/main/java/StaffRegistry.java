import java.util.ArrayList;
import java.util.List;

public class StaffRegistry {
    private List<AdministrativeStaff> staff = new ArrayList<>();
    private StaffMapper mapper;   // null = in memory only

    public StaffRegistry() {
    }

    public StaffRegistry(StaffMapper mapper) {
        this.mapper = mapper;
        this.staff = mapper.findAll();
    }

    public AdministrativeStaff findStaff(String staffId) {
        for (AdministrativeStaff member : staff) {
            if (staffId.equals(member.getStaffId())) {
                return member;
            }
        }
        return null;
    }

    public void addStaff(AdministrativeStaff member) {
        if (findStaff(member.getStaffId()) != null) {
            throw new IllegalArgumentException("Staff " + member.getStaffId() + " already exists");
        }
        if (mapper != null) {
            mapper.insert(member);
        }
        staff.add(member);
    }

    public List<AdministrativeStaff> getAllStaff() {
        return staff;
    }
}