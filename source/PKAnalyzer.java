package pharmasim;

// the measures of spec section 9, all static and working on plain arrays
public final class PKAnalyzer {

    private PKAnalyzer() { }

    // 9.1 highest concentration
    public static double cmax(double[] c) {
        double m = Double.NEGATIVE_INFINITY;
        for (double v : c) {
            if (v > m) m = v;
        }
        return m;
    }

    // 9.1 time of the highest concentration (first time it happens)
    public static double tmax(double[] t, double[] c) {
        int best = 0;
        for (int i = 1; i < c.length; i++) {
            if (c[i] > c[best]) best = i;
        }
        return t[best];
    }

    // 9.2 area under the curve, trapezoidal rule
    public static double auc(double[] t, double[] c) {
        double sum = 0;
        for (int i = 0; i < t.length - 1; i++) {
            sum += (c[i] + c[i + 1]) / 2.0 * (t[i + 1] - t[i]);
        }
        return sum;
    }

    // 9.3 terminal half-life from the last m = 5 samples.
    // All five need t >= tLast and C > 0, otherwise the answer is NaN (not available).
    // A straight line is fitted to ln(C), the half-life is ln2 / (-slope).
    public static double halfLife(double[] t, double[] c, double tLast) {
        int m = 5;
        int n = t.length;
        if (n < m) return Double.NaN;
        double[] ts = new double[m];
        double[] ys = new double[m];
        for (int j = 0; j < m; j++) {
            int i = n - m + j;
            if (t[i] < tLast - 1e-9 || !(c[i] > 0)) return Double.NaN;
            ts[j] = t[i];
            ys[j] = Math.log(c[i]);
        }
        double tBar = 0, yBar = 0;
        for (int j = 0; j < m; j++) {
            tBar += ts[j];
            yBar += ys[j];
        }
        tBar /= m;
        yBar /= m;
        double num = 0, den = 0;
        for (int j = 0; j < m; j++) {
            num += (ts[j] - tBar) * (ys[j] - yBar);
            den += (ts[j] - tBar) * (ts[j] - tBar);
        }
        if (den == 0) return Double.NaN;
        double b = num / den;
        if (b >= 0) return Double.NaN;   // concentration is not falling
        return Math.log(2) / (-b);
    }

    // 9.4 accumulation ratio = peak in the last interval / peak in the first interval
    public static double accumulationRatio(double[] t, double[] c, double tau, double tLastDoseStart) {
        double e = 1e-9;
        double first = peakIn(t, c, 0 - e, tau - e);
        double last = peakIn(t, c, tLastDoseStart - e, tLastDoseStart + tau - e);
        if (!(first > 0) || Double.isInfinite(last)) return Double.NaN;
        return last / first;
    }

    private static double peakIn(double[] t, double[] c, double from, double to) {
        double m = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < t.length; i++) {
            if (t[i] >= from && t[i] < to && c[i] > m) m = c[i];
        }
        return m;
    }

    // 9.5 hours below, inside and above the window, returned as {below, inside, above}.
    // Every interval is cut where the straight line crosses clow or chigh.
    // Each piece is classified by the concentration at its midpoint.
    public static double[] windowTimes(double[] t, double[] c, double clow, double chigh) {
        double below = 0, inside = 0, above = 0;
        double[] cross = new double[2];
        for (int i = 0; i < t.length - 1; i++) {
            double ta = t[i], tb = t[i + 1];
            double ca = c[i], cb = c[i + 1];
            if (tb <= ta) continue;   // two rows at the same time

            double lo = Math.min(ca, cb), hi = Math.max(ca, cb);
            int nc = 0;
            if (lo < clow && clow < hi) cross[nc++] = ta + (clow - ca) / (cb - ca) * (tb - ta);
            if (lo < chigh && chigh < hi) cross[nc++] = ta + (chigh - ca) / (cb - ca) * (tb - ta);
            if (nc == 2 && cross[0] > cross[1]) {
                double tmp = cross[0];
                cross[0] = cross[1];
                cross[1] = tmp;
            }

            double start = ta;
            for (int s = 0; s <= nc; s++) {
                double end = (s < nc) ? cross[s] : tb;
                double dt = end - start;
                if (dt > 0) {
                    double mid = (start + end) / 2.0;
                    double cmid = ca + (cb - ca) / (tb - ta) * (mid - ta);
                    if (cmid < clow) below += dt;
                    else if (cmid <= chigh) inside += dt;
                    else above += dt;
                }
                start = end;
            }
        }
        return new double[] { below, inside, above };
    }

    // 9.6 average steady-state concentration = F * D / (CL * tau). Use f = 1 for IV.
    public static double cssAvg(double f, double d, double cl, double tau) {
        return f * d / (cl * tau);
    }
}
