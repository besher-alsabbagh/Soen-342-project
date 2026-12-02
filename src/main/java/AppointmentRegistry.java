import java.util.ArrayList;
import java.util.List;

public class AppointmentRegistry {
    private List<Appointment> appointments = new ArrayList<>();
    private int nextId = 1;
    private AppointmentMapper mapper;   // null = in memory only

    public AppointmentRegistry() {
    }

    /** Loads saved appointments and re-attaches each one to its professional. */
    public AppointmentRegistry(AppointmentMapper mapper, PatientRegistry patients,
                               ProfessionalRegistry professionals, StaffRegistry staff,
                               ReferralRegistry referrals, ResourceRegistry resources) {
        this.mapper = mapper;
        this.appointments = mapper.findAll(patients, professionals, staff, referrals, resources);
        List<String> ids = new ArrayList<>();
        for (Appointment appointment : appointments) {
            ids.add(appointment.getAppointmentId());
            appointment.getProfessional().addAppointment(appointment);
        }
        this.nextId = SqlValues.nextId(ids);
    }

    public Appointment createAppointment(Patient patient,
                                         HealthCareProfessional professional,
                                         AdministrativeStaff staff, TimeSlot slot) {
        Appointment appointment = new Appointment("A" + nextId, patient,
                professional, staff, slot);
        if (mapper != null) {
            mapper.insert(appointment);
        }
        nextId++;
        appointments.add(appointment);
        return appointment;
    }

    /** Saves changes to an appointment (status, notes, referral, resources). */
    public void save(Appointment appointment) {
        if (mapper != null) {
            mapper.update(appointment);
        }
    }

    public Appointment findAppointment(String appointmentId) {
        for (Appointment appointment : appointments) {
            if (appointmentId.equals(appointment.getAppointmentId())) {
                return appointment;
            }
        }
        return null;
    }

    public List<Appointment> getAllAppointments() {
        return appointments;
    }
}