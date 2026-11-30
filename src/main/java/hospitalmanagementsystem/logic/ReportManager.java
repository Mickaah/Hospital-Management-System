package hospitalmanagementsystem.logic;

import hospitalmanagementsystem.database.AppointmentDAO;
import hospitalmanagementsystem.dsa.SystemDataStructures;
import hospitalmanagementsystem.model.Appointments;
import hospitalmanagementsystem.model.Patient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// Builds the reports on patient visits and treatments (the screens only have to show the text or rows)
public class ReportManager {

    private final AppointmentDAO dao = new AppointmentDAO();
    private final SystemDataStructures sds = SystemDataStructures.getInstance();

    // Every appointment of one patient (waiting and finished), for a table
    public List<Appointments> getVisitHistory(int patientId) {
        return dao.getByPatientId(patientId);
    }

    // Only the finished visits of one patient (the treatment history)
    public List<Appointments> getCompletedVisits(int patientId) {
        List<Appointments> done = new ArrayList<>();
        for (Appointments a : dao.getByPatientId(patientId)) {
            if (Appointments.STATUS_DONE.equals(a.getStatus())) {
                done.add(a);
            }
        }
        return done;
    }

    // Full text report for one patient; the patient is verified with the hash table first
    public String patientReport(int patientId) {
        Patient p = sds.findPatient(patientId);
        if (p == null) {
            return "No patient is registered with ID " + patientId + ".";
        }

        List<Appointments> visits = getVisitHistory(patientId);
        int done = 0;
        for (Appointments a : visits) {
            if (Appointments.STATUS_DONE.equals(a.getStatus())) {
                done++;
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("PATIENT VISIT AND TREATMENT REPORT\n");
        sb.append("==================================\n");
        sb.append("Patient ID      : ").append(p.getId()).append('\n');
        sb.append("Name            : ").append(nz(p.getName())).append('\n');
        sb.append("Age             : ").append(p.getAge()).append('\n');
        sb.append("Gender          : ").append(nz(p.getGender())).append('\n');
        sb.append("Medical history : ").append(nz(p.getMedicalHistory())).append("\n\n");
        sb.append("Total visits: ").append(visits.size())
                .append(" (").append(done).append(" completed, ")
                .append(visits.size() - done).append(" waiting)\n\n");

        int n = 1;
        for (Appointments a : visits) {
            String treatment = (a.getTreatment() == null || a.getTreatment().trim().isEmpty())
                    ? "(none recorded)" : a.getTreatment();
            sb.append("Visit ").append(n++).append(" - ").append(nz(a.getAppointmentDate())).append('\n');
            sb.append("  Doctor   : ").append(nz(a.getDoctorName())).append('\n');
            sb.append("  Urgency  : ").append(nz(a.getUrgencyLevel())).append('\n');
            sb.append("  Concern  : ").append(nz(a.getConcern())).append('\n');
            sb.append("  Status   : ").append(nz(a.getStatus())).append('\n');
            sb.append("  Treatment: ").append(treatment).append("\n\n");
        }
        return sb.toString();
    }

    // Hospital-wide summary: patients, waiting and completed visits, and completed visits per doctor / urgency
    public String summaryReport() {
        List<Appointments> waiting = dao.getAll();
        List<Appointments> done = dao.getCompleted();

        Map<String, Integer> byDoctor = new TreeMap<>();
        Map<String, Integer> byUrgency = new TreeMap<>();
        for (Appointments a : done) {
            count(byDoctor, a.getDoctorName());
            count(byUrgency, a.getUrgencyLevel());
        }

        StringBuilder sb = new StringBuilder();
        sb.append("HOSPITAL SUMMARY REPORT\n");
        sb.append("=======================\n");
        sb.append("Registered patients  : ").append(sds.getAllPatientsSorted().size()).append('\n');
        sb.append("Waiting appointments : ").append(waiting.size()).append('\n');
        sb.append("Completed visits     : ").append(done.size()).append("\n\n");

        sb.append("Completed visits per doctor\n");
        appendCounts(sb, byDoctor);
        sb.append("\nCompleted visits per urgency level\n");
        appendCounts(sb, byUrgency);
        return sb.toString();
    }

    private static void count(Map<String, Integer> map, String key) {
        String k = (key == null || key.trim().isEmpty()) ? "(unknown)" : key.trim();
        Integer old = map.get(k);
        map.put(k, old == null ? 1 : old + 1);
    }

    private static void appendCounts(StringBuilder sb, Map<String, Integer> map) {
        if (map.isEmpty()) {
            sb.append("  (none yet)\n");
            return;
        }
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            sb.append("  ").append(e.getKey()).append(" : ").append(e.getValue()).append('\n');
        }
    }

    private static String nz(String s) {
        return (s == null || s.trim().isEmpty()) ? "-" : s;
    }
}