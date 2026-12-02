import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ExportController {
    private AppointmentRegistry appointmentRegistry;
    private ICalGateway iCalGateway;

    public ExportController(AppointmentRegistry appointmentRegistry, ICalGateway iCalGateway) {
        this.appointmentRegistry = appointmentRegistry;
        this.iCalGateway = iCalGateway;
    }

    // Patient names are left out of a professional's calendar
    public int exportProfessionalCalendar(String professionalId, LocalDate startDate,
                                          String filePath) throws IOException {
        List<Appointment> selected = new ArrayList<>();
        for (Appointment appointment : getBookedAppointments(startDate)) {
            if (appointment.getProfessional().getProfessionalId().equals(professionalId)) {
                selected.add(appointment);
            }
        }
        iCalGateway.exportAppointments(selected, false, filePath);
        return selected.size();
    }

    public int exportPatientCalendar(String patientId, LocalDate startDate,
                                     String filePath) throws IOException {
        List<Appointment> selected = new ArrayList<>();
        for (Appointment appointment : getBookedAppointments(startDate)) {
            if (appointment.getPatient().getPatientId().equals(patientId)) {
                selected.add(appointment);
            }
        }
        iCalGateway.exportAppointments(selected, true, filePath);
        return selected.size();
    }

    // Referral type = the requested specialty or professional type
    public int exportReferralTypeCalendar(String referralType, LocalDate startDate,
                                          String filePath) throws IOException {
        List<Appointment> selected = new ArrayList<>();
        for (Appointment appointment : getBookedAppointments(startDate)) {
            Referral referral = appointment.getReferral();
            if (referral != null && referralType.equalsIgnoreCase(referral.getType())) {
                selected.add(appointment);
            }
        }
        iCalGateway.exportAppointments(selected, true, filePath);
        return selected.size();
    }

    // Not cancelled, and starting on or after the start date
    private List<Appointment> getBookedAppointments(LocalDate startDate) {
        LocalDate from = (startDate != null) ? startDate : LocalDate.now();
        List<Appointment> booked = new ArrayList<>();
        for (Appointment appointment : appointmentRegistry.getAllAppointments()) {
            if (appointment.getStatus() != AppointmentStatus.CANCELLED
                    && !appointment.getStartDateTime().toLocalDate().isBefore(from)) {
                booked.add(appointment);
            }
        }
        return booked;
    }
}
