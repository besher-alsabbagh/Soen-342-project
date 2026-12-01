import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Resource {
    private String resourceId;
    private String name;
    private String type;
    private List<ResourceAllocation> allocations = new ArrayList<>();

    public Resource(String resourceId, String name, String type) {
        this.resourceId = resourceId;
        this.name = name;
        this.type = type;
    }

    public boolean isAvailable(LocalDateTime start, LocalDateTime end) {
        for (ResourceAllocation allocation : allocations) {
            Appointment a = allocation.getAppointment();
            if (a.getStatus() != AppointmentStatus.CANCELLED
                    && start.isBefore(a.getEndDateTime())
                    && a.getStartDateTime().isBefore(end)) {
                return false;
            }
        }
        return true;
    }

    void addAllocation(ResourceAllocation allocation) {
        allocations.add(allocation);
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public List<ResourceAllocation> getAllocations() {
        return allocations;
    }
}