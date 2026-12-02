/**
 * Builds the whole system on top of a SQLite database: opens the database,
 * creates the mappers, loads every registry (in dependency order) and hands
 * out controllers. Close it when the program ends.
 */
public class ClinicSystem implements AutoCloseable {
    private final Database database;
    private final PatientRegistry patients;
    private final StaffRegistry staff;
    private final ProfessionalRegistry professionals;
    private final ResourceRegistry resources;
    private final ReferralRegistry referrals;
    private final AppointmentRegistry appointments;

    public ClinicSystem() {
        this(Database.DEFAULT_URL);
    }

    public ClinicSystem(String databaseUrl) {
        database = new Database(databaseUrl);
        patients = new PatientRegistry(new PatientMapper(database));
        staff = new StaffRegistry(new StaffMapper(database));
        professionals = new ProfessionalRegistry(new ProfessionalMapper(database));
        resources = new ResourceRegistry(new ResourceMapper(database));
        referrals = new ReferralRegistry(new ReferralMapper(database), patients, professionals);
        appointments = new AppointmentRegistry(new AppointmentMapper(database),
                patients, professionals, staff, referrals, resources);
    }

    public ScheduleController scheduleController() {
        return new ScheduleController(professionals);
    }

    public AppointmentController appointmentController(AdministrativeStaff currentStaff) {
        return new AppointmentController(patients, professionals, appointments,
                referrals, resources, currentStaff);
    }

    public ExportController exportController() {
        return new ExportController(appointments, new ICalGateway());
    }

    public PatientRegistry getPatients() {
        return patients;
    }

    public StaffRegistry getStaff() {
        return staff;
    }

    public ProfessionalRegistry getProfessionals() {
        return professionals;
    }

    public ResourceRegistry getResources() {
        return resources;
    }

    public ReferralRegistry getReferrals() {
        return referrals;
    }

    public AppointmentRegistry getAppointments() {
        return appointments;
    }

    @Override
    public void close() {
        database.close();
    }
}