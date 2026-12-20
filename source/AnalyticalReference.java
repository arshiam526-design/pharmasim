package pharmasim;

// exact one-compartment answers, used to check the solvers (spec 10)
public final class AnalyticalReference {

    private AnalyticalReference() { }

    // IV bolus at t = 0: C = D/V * e^(-kel t)
    public static double bolus(double d, double v, double kel, double t) {
        if (t < 0) return 0;
        return d / v * Math.exp(-kel * t);
    }

    // constant infusion r0 (mg/h) from t = 0 to tinf
    public static double infusion(double r0, double tinf, double v, double kel, double t) {
        if (t < 0) return 0;
        double base = r0 / (kel * v);
        if (t <= tinf) return base * (1 - Math.exp(-kel * t));
        return base * (1 - Math.exp(-kel * tinf)) * Math.exp(-kel * (t - tinf));
    }

    // oral dose at t = 0 with first order absorption ka
    public static double oral(double d, double f, double ka, double v, double kel, double t) {
        if (t < 0) return 0;
        if (Math.abs(ka - kel) < 1e-9) {
            return f * d * ka * t / v * Math.exp(-kel * t);   // special case ka = kel
        }
        return f * d * ka / (v * (ka - kel)) * (Math.exp(-kel * t) - Math.exp(-ka * t));
    }

    // largest difference between a solver curve and the exact curve
    public static double maxError(double[] simulatedC, double[] exactC) {
        if (simulatedC.length != exactC.length) {
            throw new IllegalArgumentException("Curves must have the same length: "
                    + simulatedC.length + " vs " + exactC.length);
        }
        double m = 0;
        for (int i = 0; i < simulatedC.length; i++) {
            m = Math.max(m, Math.abs(simulatedC[i] - exactC[i]));
        }
        return m;
    }
}
