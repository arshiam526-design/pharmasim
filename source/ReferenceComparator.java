package pharmasim;

import java.util.Locale;

// exact one-compartment curve for the whole dosing schedule and the error measures (spec 10)
public class ReferenceComparator {

    // Exact concentration at every recorded time.
    // A row marked preDose is the value just before the dose given at that time.
    public static double[] exactOneCompCurve(SimulationConfig cfg, double cl, double v,
                                             double firstDose, double[] times, boolean[] preDose) {
        double kel = cl / v;
        double[] exact = new double[times.length];
        for (int i = 0; i < times.length; i++) {
            double t = times[i];
            int lastDose = (int) Math.min(cfg.numDoses - 1, Math.floor((t + 1e-9) / cfg.tauHours));
            double sum = 0;
            for (int k = 0; k <= lastDose; k++) {
                double tk = k * cfg.tauHours;
                boolean given = preDose[i] ? (t > tk + 1e-9) : (t >= tk - 1e-9);
                if (!given) continue;
                double dt = Math.max(0, t - tk);
                double dose = (k == 0) ? firstDose : cfg.doseMg;
                if (cfg.route == Route.BOLUS) {
                    sum += AnalyticalReference.bolus(dose, v, kel, dt);
                } else if (cfg.route == Route.INFUSION) {
                    sum += AnalyticalReference.infusion(dose / cfg.infusionTimeHours, cfg.infusionTimeHours, v, kel, dt);
                } else {
                    sum += AnalyticalReference.oral(dose, cfg.f, cfg.ka, v, kel, dt);
                }
            }
            exact[i] = sum;
        }
        return exact;
    }

    public static double maxError(double[] sim, double[] exact) {
        return AnalyticalReference.maxError(sim, exact);
    }

    public static double rmse(double[] sim, double[] exact) {
        if (sim.length != exact.length || sim.length == 0) {
            throw new IllegalArgumentException("Arrays must be non-empty and have the same length.");
        }
        double sum = 0;
        for (int i = 0; i < sim.length; i++) {
            double diff = sim[i] - exact[i];
            sum += diff * diff;
        }
        return Math.sqrt(sum / sim.length);
    }

    // half-life text, NaN means not available (spec 9.3)
    public static String formatHalfLife(double halfLife) {
        if (Double.isNaN(halfLife) || Double.isInfinite(halfLife) || halfLife <= 0) {
            return "not available (follow-up time too short or concentration not falling)";
        }
        return String.format(Locale.ROOT, "%.4f h", halfLife);
    }
}
