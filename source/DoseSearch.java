package pharmasim;

import java.util.List;

// Tries doses from searchMinDose to searchMaxDose and keeps the dose with the highest
// average percentage of time inside the therapeutic window. A tie keeps the smaller dose.
// For a big population only the first 200 patients are used to keep it fast.
public class DoseSearch {

    public static final int MAX_PATIENTS = 200;

    public static DoseSearchResult run(SimulationConfig cfg, List<Patient> patients) {
        int steps = cfg.searchSteps;
        int used = Math.min(patients.size(), MAX_PATIENTS);

        DoseSearchResult result = new DoseSearchResult();
        result.doses = new double[steps];
        result.meanPctWin = new double[steps];
        result.meanPctTox = new double[steps];
        result.meanCmax = new double[steps];
        result.patientsUsed = used;

        for (int s = 0; s < steps; s++) {
            double dose = cfg.searchMinDose + (cfg.searchMaxDose - cfg.searchMinDose) * s / (steps - 1);
            SimulationConfig c = cfg.copy();
            c.doseMg = dose;

            double win = 0, tox = 0, cmax = 0;
            for (int i = 0; i < used; i++) {
                SimulationResult r = SimulationEngine.simulate(c, patients.get(i), false);
                PatientMetrics m = PatientMetrics.compute(c, r);
                win += m.pctWin;
                tox += m.pctTox;
                cmax += m.cmax;
            }
            result.doses[s] = dose;
            result.meanPctWin[s] = win / used;
            result.meanPctTox[s] = tox / used;
            result.meanCmax[s] = cmax / used;

            if (result.meanPctWin[s] > result.meanPctWin[result.bestIndex] + 1e-9) {
                result.bestIndex = s;
            }
        }
        return result;
    }
}
