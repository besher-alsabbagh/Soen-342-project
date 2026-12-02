import java.util.ArrayList;
import java.util.List;

public class PatientRegistry {
    private List<Patient> patients = new ArrayList<>();
    private PatientMapper mapper;   // null = in memory only

    public PatientRegistry() {
    }

    public PatientRegistry(PatientMapper mapper) {
        this.mapper = mapper;
        this.patients = mapper.findAll();
    }

    public Patient findPatient(String patientId) {
        for (Patient patient : patients) {
            if (patientId.equals(patient.getPatientId())) {
                return patient;
            }
        }
        return null;
    }

    public void addPatient(Patient patient) {
        if (findPatient(patient.getPatientId()) != null) {
            throw new IllegalArgumentException("Patient " + patient.getPatientId() + " already exists");
        }
        if (mapper != null) {
            mapper.insert(patient);
        }
        patients.add(patient);
    }

    public List<Patient> getAllPatients() {
        return patients;
    }
}