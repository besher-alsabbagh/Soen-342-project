import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.immutable.ImmutableCalScale;
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class ICalGateway {

    public void exportAppointments(List<Appointment> appointments, boolean showPatientNames,
                                   String filePath) throws IOException {
        Calendar calendar = new Calendar();
        calendar.add(new ProdId("-//SOEN 342 Clinic//EN"));
        calendar.add(ImmutableVersion.VERSION_2_0);
        calendar.add(ImmutableCalScale.GREGORIAN);

        for (Appointment appointment : appointments) {
            VEvent event = new VEvent(appointment.getStartDateTime(),
                    appointment.getEndDateTime(),
                    buildTitle(appointment, showPatientNames));
            event.add(new Uid(appointment.getAppointmentId()));
            calendar.add(event);
        }

        try (FileWriter writer = new FileWriter(filePath, StandardCharsets.UTF_8)) {
            new CalendarOutputter().output(calendar, writer);
        }
    }

    // Only the professional and optionally the patient's name are exported.
    // No phone number, date of birth, notes or referral details.
    private String buildTitle(Appointment appointment, boolean showPatientNames) {
        HealthCareProfessional professional = appointment.getProfessional();
        String professionalName = professional.getName() != null
                ? professional.getName() : professional.getProfessionalId();

        String title = "Appointment with " + professionalName;
        if (showPatientNames) {
            Patient patient = appointment.getPatient();
            title += " - Patient: " + patient.getFirstName() + " " + patient.getLastName();
        }
        return title;
    }
}
