import java.util.ArrayList;
import java.util.List;

public class ProfessionalRegistry {
    private List<HealthCareProfessional> professionals = new ArrayList<>();
    private ProfessionalMapper mapper;   // null = in memory only

    public ProfessionalRegistry() {
    }

    public ProfessionalRegistry(ProfessionalMapper mapper) {
        this.mapper = mapper;
        this.professionals = mapper.findAll();
    }

    public HealthCareProfessional findProfessional(String professionalId) {
        for (HealthCareProfessional professional : professionals) {
            if (professionalId.equals(professional.getProfessionalId())) {
                return professional;
            }
        }
        return null;
    }

    // Pass null for professionalId or specialty to ignore that filter
    public List<HealthCareProfessional> findProfessionals(String professionalId, String specialty) {
        List<HealthCareProfessional> result = new ArrayList<>();
        for (HealthCareProfessional professional : professionals) {
            boolean idMatches = professionalId == null
                    || professionalId.equals(professional.getProfessionalId());
            boolean specialtyMatches = specialty == null
                    || professional.hasSpecialty(specialty);
            if (idMatches && specialtyMatches) {
                result.add(professional);
            }
        }
        return result;
    }

    public void addProfessional(HealthCareProfessional professional) {
        if (findProfessional(professional.getProfessionalId()) != null) {
            throw new IllegalArgumentException(
                    "Professional " + professional.getProfessionalId() + " already exists");
        }
        if (mapper != null) {
            mapper.insert(professional);
        }
        professionals.add(professional);
    }

    /** Saves changes to a professional (new availability, new specialties). */
    public void save(HealthCareProfessional professional) {
        if (mapper != null) {
            mapper.update(professional);
        }
    }

    public void saveAll() {
        for (HealthCareProfessional professional : professionals) {
            save(professional);
        }
    }

    // Used by the CSV export
    public List<HealthCareProfessional> getAllProfessionals() {
        return professionals;
    }
}