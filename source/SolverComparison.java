package pharmasim;

// Runs Euler, RK4 and RK45 for the same patient and compares them with a reference (spec 10).
// A one-compartment model has an exact analytical reference.
// For the other models a very accurate RK45 run is used as the reference.
public class SolverComparison {

    public String referenceName;
    public String[] names;
    public double[] maxErr;
    public double[] rmse;
    public double[] times;
    public double[][] absErr;   // [solver][row]

    public static SolverComparison run(SimulationConfig cfg, Patient p) {
        SolverType[] types = SolverType.values();
        SimulationResult[] results = new SimulationResult[types.length];
        for (int i = 0; i < types.length; i++) {
            SimulationConfig c = cfg.copy();
            c.solverType = types[i];
            results[i] = SimulationEngine.simulate(c, p, false);
        }

        SolverComparison cmp = new SolverComparison();
        double[] reference;
        if (cfg.modelType == ModelType.ONE_COMP) {
            double first = cfg.useLoadingDose ? SimulationEngine.loadingDose(cfg, p) : cfg.doseMg;
            reference = ReferenceComparator.exactOneCompCurve(cfg, p.cl, p.v, first,
                    results[0].times, results[0].preDose);
            cmp.referenceName = "Analytical (exact) solution";
        } else {
            SimulationConfig c = cfg.copy();
            c.solverType = SolverType.RK45;
            c.tol = 1e-10;
            c.hmax = cfg.stepSizeHours;
            c.hmin = Math.min(1e-6, c.hmax);
            reference = SimulationEngine.simulate(c, p, false).conc;
            cmp.referenceName = "RK45 with tol 1e-10 (no analytical solution for this model)";
        }

        int n = types.length;
        cmp.names = new String[n];
        cmp.maxErr = new double[n];
        cmp.rmse = new double[n];
        cmp.times = results[0].times;
        cmp.absErr = new double[n][reference.length];
        for (int i = 0; i < n; i++) {
            cmp.names[i] = results[i].solverName;
            cmp.maxErr[i] = ReferenceComparator.maxError(results[i].conc, reference);
            cmp.rmse[i] = ReferenceComparator.rmse(results[i].conc, reference);
            for (int j = 0; j < reference.length; j++) {
                cmp.absErr[i][j] = Math.abs(results[i].conc[j] - reference[j]);
            }
        }
        return cmp;
    }
}
