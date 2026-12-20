package pharmasim;

import java.util.List;
import java.util.Locale;

// builds the summary report text (spec 11)
public class ReportBuilder {

    private static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "not available";
        return String.format(Locale.ROOT, "%.4f", v);
    }

    // mean, standard deviation, min and max of a list of values
    private static String stats(double[] values) {
        double[] s = Stats.summary(values);
        if (s[0] == 0) return "not available";
        return String.format(Locale.ROOT, "mean %.4f, SD %.4f, min %.4f, max %.4f", s[1], s[2], s[3], s[4]);
    }

    public static String build(StudyResult s) {
        SimulationConfig c = s.cfg;
        List<PatientMetrics> list = s.metrics;
        int n = list.size();
        StringBuilder sb = new StringBuilder();

        sb.append("PharmaSim summary report\n\n");

        sb.append("1. Medicine and regimen\n");
        sb.append("Model: ").append(c.modelType).append(", route: ").append(c.route).append("\n");
        sb.append("CLstd = ").append(c.clStd).append(" L/h, Vstd = ").append(c.vStd).append(" L");
        if (c.modelType != ModelType.ONE_COMP) {
            sb.append(", k12 = ").append(c.k12).append(", k21 = ").append(c.k21);
        }
        if (c.route == Route.ORAL || c.modelType == ModelType.ORAL_TWO_COMP) {
            sb.append(", ka = ").append(c.ka).append(", F = ").append(c.f);
        }
        sb.append("\n");
        sb.append("Therapeutic window: ").append(c.cLow).append(" to ").append(c.cHigh).append(" mg/L\n");
        sb.append("Dose ").append(c.doseMg).append(" mg every ").append(c.tauHours).append(" h, ")
          .append(c.numDoses).append(" doses");
        if (c.route == Route.INFUSION) sb.append(", infusion time ").append(c.infusionTimeHours).append(" h");
        sb.append("\n");
        sb.append("Follow-up ").append(c.followupHours).append(" h, simulation end ").append(num(c.tEnd())).append(" h\n");
        if (c.useLoadingDose) {
            sb.append("Loading dose: on, Ctarget = ").append(c.cTarget).append(" mg/L, patient 1 gets ")
              .append(num(s.shown.firstDose)).append(" mg as the first dose\n");
        } else {
            sb.append("Loading dose: off\n");
        }
        sb.append("Effect model: ").append(c.effectType);
        if (c.effectType == EffectType.EMAX) {
            sb.append(" (E0 = ").append(c.e0).append(", Emax = ").append(c.emax).append(", EC50 = ")
              .append(c.ec50).append(", gamma = ").append(c.gamma).append(")");
        } else if (c.effectType == EffectType.LINEAR) {
            sb.append(" (E0 = ").append(c.e0).append(", SLOPE = ").append(c.slope).append(")");
        }
        if (c.delayedEffect) sb.append(", delayed effect on (ke0 = ").append(c.ke0).append(")");
        sb.append("\n\n");

        sb.append("2. Numerical method\n");
        sb.append("Solver ").append(c.solverType).append(", step ").append(c.stepSizeHours).append(" h");
        if (c.solverType == SolverType.RK45) {
            sb.append(", tol = ").append(c.tol).append(", hmin = ").append(c.hmin).append(", hmax = ").append(c.hmax);
        }
        sb.append("\n\n");

        sb.append("3. Patients\n");
        if (n == 1) {
            sb.append("One patient, weight ").append(c.weightKg).append(" kg\n\n");
        } else {
            sb.append("Population of ").append(n).append(" patients, seed ").append(c.seed)
              .append(", mean weight ").append(c.muWT).append(" kg, SD ").append(c.sigmaWT)
              .append(" kg, omegaCL = ").append(c.omegaCL).append(", omegaV = ").append(c.omegaV).append("\n\n");
        }

        // collect one array per measure for the population statistics
        double[] wt = new double[n], cl = new double[n], v = new double[n], cmax = new double[n];
        double[] auc = new double[n], hl = new double[n], racc = new double[n], twin = new double[n];
        double[] pctSub = new double[n], pctWin = new double[n], pctTox = new double[n];
        int toxicPatients = 0;
        for (int i = 0; i < n; i++) {
            PatientMetrics m = list.get(i);
            wt[i] = m.patient.weightKg;
            cl[i] = m.patient.cl;
            v[i] = m.patient.v;
            cmax[i] = m.cmax;
            auc[i] = m.auc;
            hl[i] = m.halfLife;
            racc[i] = m.racc;
            twin[i] = m.tWin;
            pctSub[i] = m.pctSub;
            pctWin[i] = m.pctWin;
            pctTox[i] = m.pctTox;
            if (m.tTox > 0) toxicPatients++;
        }

        sb.append("4. Results\n");
        if (n == 1) {
            PatientMetrics m = list.get(0);
            sb.append("CL = ").append(num(m.patient.cl)).append(" L/h, V = ").append(num(m.patient.v)).append(" L\n");
            sb.append("Cmax = ").append(num(m.cmax)).append(" mg/L at Tmax = ").append(num(m.tmax)).append(" h\n");
            sb.append("AUC = ").append(num(m.auc)).append(" mg*h/L\n");
            sb.append("Half-life: ").append(ReferenceComparator.formatHalfLife(m.halfLife)).append("\n");
            sb.append("Accumulation ratio = ").append(num(m.racc)).append("\n");
            sb.append("Css,avg = ").append(num(m.cssAvg)).append(" mg/L\n");
            if (!Double.isNaN(m.maxEffect)) sb.append("Peak effect = ").append(num(m.maxEffect)).append("\n");
            sb.append("Time below / inside / above the window: ").append(num(m.tSub)).append(" / ")
              .append(num(m.tWin)).append(" / ").append(num(m.tTox)).append(" h of ").append(num(m.tSim)).append(" h\n");
            sb.append("Percent below / inside / above: ").append(num(m.pctSub)).append(" / ")
              .append(num(m.pctWin)).append(" / ").append(num(m.pctTox)).append(" %\n\n");
        } else {
            sb.append("Weight (kg): ").append(stats(wt)).append("\n");
            sb.append("Clearance (L/h): ").append(stats(cl)).append("\n");
            sb.append("Volume (L): ").append(stats(v)).append("\n");
            sb.append("Cmax (mg/L): ").append(stats(cmax)).append("\n");
            sb.append("AUC (mg*h/L): ").append(stats(auc)).append("\n");
            sb.append("Half-life (h): ").append(stats(hl)).append(" (available for ")
              .append((int) Stats.summary(hl)[0]).append(" of ").append(n).append(" patients)\n");
            sb.append("Accumulation ratio: ").append(stats(racc)).append("\n");
            sb.append("Hours inside the window: ").append(stats(twin)).append("\n");
            sb.append("Average time inside the window: ").append(num(Stats.summary(twin)[1])).append(" h = ")
              .append(num(Stats.summary(pctWin)[1])).append(" % of the simulated time\n");
            sb.append("Average percent below / above the window: ").append(num(Stats.summary(pctSub)[1]))
              .append(" / ").append(num(Stats.summary(pctTox)[1])).append(" %\n");
            sb.append("Patients with some toxic time: ").append(toxicPatients).append(" of ").append(n).append("\n\n");
        }

        sb.append("5. Solver comparison (patient 1)\n");
        sb.append("Reference: ").append(s.comparison.referenceName).append("\n");
        for (int i = 0; i < s.comparison.names.length; i++) {
            sb.append(String.format(Locale.ROOT, "%s: max error = %.3e mg/L, RMSE = %.3e mg/L\n",
                    s.comparison.names[i], s.comparison.maxErr[i], s.comparison.rmse[i]));
        }
        sb.append("\n");

        sb.append("6. Dose search\n");
        if (s.doseSearch == null) {
            sb.append("Not done.\n\n");
        } else {
            DoseSearchResult d = s.doseSearch;
            sb.append("Doses from ").append(c.searchMinDose).append(" to ").append(c.searchMaxDose)
              .append(" mg in ").append(c.searchSteps).append(" steps, using ").append(d.patientsUsed)
              .append(" patient(s)\n");
            for (int i = 0; i < d.doses.length; i++) {
                sb.append(String.format(Locale.ROOT, "dose %.2f mg: mean %%Twin = %.2f, mean %%Ttox = %.2f, mean Cmax = %.4f\n",
                        d.doses[i], d.meanPctWin[i], d.meanPctTox[i], d.meanCmax[i]));
            }
            sb.append(String.format(Locale.ROOT, "Best dose: %.2f mg (mean %%Twin = %.2f, mean %%Ttox = %.2f)\n\n",
                    d.bestDose(), d.meanPctWin[d.bestIndex], d.meanPctTox[d.bestIndex]));
        }

        sb.append("7. Interpretation\n");
        sb.append(interpretation(s, Stats.summary(pctWin)[1], Stats.summary(pctSub)[1],
                Stats.summary(pctTox)[1], toxicPatients)).append("\n");
        return sb.toString();
    }

    private static String interpretation(StudyResult s, double win, double sub, double tox, int toxicPatients) {
        StringBuilder sb = new StringBuilder();
        if (win >= 70 && tox <= 5) {
            sb.append("The regimen is likely safe and effective. On average ").append(num(win))
              .append("% of the time is inside the therapeutic window and ").append(num(tox)).append("% is toxic.");
        } else if (tox > 10) {
            sb.append("The regimen is likely unsafe. The concentration is above the toxic limit for ")
              .append(num(tox)).append("% of the time. Try a lower dose or a longer interval.");
        } else if (sub > 50) {
            sb.append("The regimen is likely not effective. The concentration is below the therapeutic range for ")
              .append(num(sub)).append("% of the time. Try a higher dose, a shorter interval or a loading dose.");
        } else {
            sb.append("The regimen is only partly effective: ").append(num(win)).append("% of the time inside the window, ")
              .append(num(sub)).append("% below and ").append(num(tox)).append("% above.");
        }
        if (s.metrics.size() > 1) {
            sb.append(" ").append(toxicPatients).append(" of ").append(s.metrics.size())
              .append(" patients had some toxic time.");
        }
        if (s.doseSearch != null) {
            DoseSearchResult d = s.doseSearch;
            sb.append(String.format(Locale.ROOT, " The dose search suggests about %.2f mg (mean time in window %.2f%%).",
                    d.bestDose(), d.meanPctWin[d.bestIndex]));
        }
        sb.append(" This is a simulation with virtual patients, not medical advice.");
        return sb.toString();
    }
}
