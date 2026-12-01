 /** Links one appointment to one reserved resource for the appointment's time. */
public class ResourceAllocation {
    private Appointment appointment;
    private Resource resource;

    public ResourceAllocation(Appointment appointment, Resource resource) {
        this.appointment = appointment;
        this.resource = resource;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public Resource getResource() {
        return resource;
    }
}