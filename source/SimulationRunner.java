package pharmasim;

import java.util.ArrayList;
import java.util.List;

// runs a whole study: validate, make the patients, simulate each one
public class SimulationRunner {

    public static StudyResult run(SimulationConfig cfg) {
        SimulationValidator.validate(cfg);

        StudyResult s = new StudyResult();
        s.cfg = cfg.copy();
        s.patients = PopulationGenerator.generate(cfg);
        s.metrics = new ArrayList<PatientMetrics>();

        for (int i = 0; i < s.patients.size(); i++) {
            // only the first patient keeps the full curves, the others keep only the measures
            SimulationResult r = SimulationEngine.simulate(cfg, s.patients.get(i), i == 0);
            s.metrics.add(PatientMetrics.compute(cfg, r));
            if (i == 0) s.shown = r;
        }

        if (cfg.doseSearch) s.doseSearch = DoseSearch.run(cfg, s.patients);
        s.comparison = SolverComparison.run(cfg, s.patients.get(0));
        return s;
    }
}
