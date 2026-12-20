package pharmasim;

import java.util.List;

// everything one run produces. Only patient 1 keeps the full curves in memory.
public class StudyResult {

    public SimulationConfig cfg;
    public List<Patient> patients;
    public List<PatientMetrics> metrics;
    public SimulationResult shown;
    public SolverComparison comparison;
    public DoseSearchResult doseSearch;   // null if no dose search was asked for
}
