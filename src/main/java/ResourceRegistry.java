import java.util.ArrayList;
import java.util.List;

public class ResourceRegistry {
    private List<Resource> resources = new ArrayList<>();
    private ResourceMapper mapper;   // null = in memory only

    public ResourceRegistry() {
    }

    public ResourceRegistry(ResourceMapper mapper) {
        this.mapper = mapper;
        this.resources = mapper.findAll();
    }

    public void addResource(Resource resource) {
        if (findResource(resource.getResourceId()) != null) {
            throw new IllegalArgumentException("Resource " + resource.getResourceId() + " already exists");
        }
        if (mapper != null) {
            mapper.insert(resource);
        }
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