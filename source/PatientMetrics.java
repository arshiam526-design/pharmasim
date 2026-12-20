package pharmasim;

// the measures of spec section 9 for one patient. NaN means not available.
public class PatientMetrics {

    public Patient patient;
    public double cmax, tmax, auc, halfLife, racc, cssAvg;
    public double tSub, tWin, tTox, tSim;
    public double pctSub, pctWin, pctTox;
    public double maxEffect;
    public double loadingDose = Double.NaN;

    public static PatientMetrics compute(SimulationConfig cfg, SimulationResult r) {
        PatientMetrics m = new PatientMetrics();
        double[] t = r.times;
        double[] c = r.conc;
        m.patient = r.patient;

        m.cmax = PKAnalyzer.cmax(c);
        m.tmax = PKAnalyzer.tmax(t, c);
        m.auc = PKAnalyzer.auc(t, c);
        m.halfLife = PKAnalyzer.halfLife(t, c, cfg.lastDoseComplete());
        m.racc = PKAnalyzer.accumulationRatio(t, c, cfg.tauHours, cfg.lastDoseStart());

        double fRoute = (cfg.route == Route.ORAL) ? cfg.f : 1.0;
        m.cssAvg = PKAnalyzer.cssAvg(fRoute, cfg.doseMg, r.patient.cl, cfg.tauHours);

        double[] w = PKAnalyzer.windowTimes(t, c, cfg.cLow, cfg.cHigh);
        m.tSub = w[0];
        m.tWin = w[1];
        m.tTox = w[2];
        m.tSim = t[t.length - 1] - t[0];
        m.pctSub = 100 * m.tSub / m.tSim;
        m.pctWin = 100 * m.tWin / m.tSim;
        m.pctTox = 100 * m.tTox / m.tSim;

        m.maxEffect = r.maxEffect;
        if (cfg.useLoadingDose) m.loadingDose = r.firstDose;
        return m;
    }
}
