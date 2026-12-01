import java.util.ArrayList;
import java.util.List;

public class ResourceRegistry {
    private List<Resource> resources = new ArrayList<>();

    public void addResource(Resource resource) {
        resources.add(resource);
    }

    public Resource findResource(String resourceId) {
        for (Resource resource : resources) {
            if (resourceId.equals(resource.getResourceId())) {
                return resource;
            }
        }
        return null;
    }

    public List<Resource> getAllResources() {
        return resources;
    }
}