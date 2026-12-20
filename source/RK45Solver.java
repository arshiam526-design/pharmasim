package pharmasim;

// Adaptive Runge-Kutta (Dormand-Prince) as in spec 6.4.
// Each step gives a 5th order and a 4th order answer. Their difference is the error.
// If err <= tol the step is accepted, otherwise it is repeated with a smaller h.
public class RK45Solver implements ODESolver {

    private static final double EPS = 1e-9;   // smallest value used in the error formula

    private static final double[] C = { 0, 1 / 5.0, 3 / 10.0, 4 / 5.0, 8 / 9.0, 1.0 };
    private static final double[][] A = {
        {},
        { 1 / 5.0 },
        { 3 / 40.0, 9 / 40.0 },
        { 44 / 45.0, -56 / 15.0, 32 / 9.0 },
        { 19372 / 6561.0, -25360 / 2187.0, 64448 / 6561.0, -212 / 729.0 },
        { 9017 / 3168.0, -355 / 33.0, 46732 / 5247.0, 49 / 176.0, -5103 / 18656.0 }
    };
    private static final double[] B5 = { 35 / 384.0, 0, 500 / 1113.0, 125 / 192.0, -2187 / 6784.0, 11 / 84.0 };
    private static final double[] B4 = { 5179 / 57600.0, 0, 7571 / 16695.0, 393 / 640.0,
                                         -92097 / 339200.0, 187 / 2100.0, 1 / 40.0 };

    private final double tol, hmin, hmax, hStart;

    public RK45Solver(double tol, double hmin, double hmax, double hStart) {
        if (!(tol > 0)) throw new IllegalArgumentException("Tolerance tol must be greater than 0, found " + tol);
        if (!(hmin > 0)) throw new IllegalArgumentException("hmin must be greater than 0, found " + hmin);
        if (!(hmax >= hmin)) throw new IllegalArgumentException("hmax must be at least hmin, found hmax=" + hmax + ", hmin=" + hmin);
        if (!(hStart > 0)) throw new IllegalArgumentException("hStart must be greater than 0, found " + hStart);
        this.tol = tol;
        this.hmin = hmin;
        this.hmax = hmax;
        this.hStart = hStart;
    }

    public double[] integrate(CompartmentModel model, double t0, double[] x0, double t1, double rin) {
        double[] x = x0.clone();
        int n = x.length;
        double[][] k = new double[7][n];
        double[] xs = new double[n], x5 = new double[n], x4 = new double[n];
        double t = t0;
        double h = clamp(hStart);

        while (t1 - t > 1e-12) {
            double step = Math.min(h, t1 - t);   // never go past t1

            // the seven derivative evaluations
            model.derivatives(t, x, rin, k[0]);
            for (int s = 1; s <= 5; s++) {
                for (int i = 0; i < n; i++) {
                    double sum = 0;
                    for (int j = 0; j < s; j++) sum += A[s][j] * k[j][i];
                    xs[i] = x[i] + step * sum;
                }
                model.derivatives(t + C[s] * step, xs, rin, k[s]);
            }
            for (int i = 0; i < n; i++) {
                double sum = 0;
                for (int j = 0; j < 6; j++) sum += B5[j] * k[j][i];
                x5[i] = x[i] + step * sum;
            }
            model.derivatives(t + step, x5, rin, k[6]);
            for (int i = 0; i < n; i++) {
                double sum = 0;
                for (int j = 0; j < 7; j++) sum += B4[j] * k[j][i];
                x4[i] = x[i] + step * sum;
            }

            boolean atMinimum = step <= hmin * (1 + 1e-9);

            // stop with an error instead of looping forever on NaN
            boolean finite = true;
            for (int i = 0; i < n; i++) {
                if (!Double.isFinite(x5[i]) || !Double.isFinite(x4[i])) finite = false;
            }
            if (!finite && atMinimum) {
                throw new IllegalStateException("RK45 gave a non-finite value at t = " + t
                        + " h even with the smallest step. Check the model inputs.");
            }

            // error estimate, Ce is included because it is part of x
            double err = Double.POSITIVE_INFINITY;
            if (finite) {
                err = 0;
                for (int i = 0; i < n; i++) {
                    double e = Math.abs(x5[i] - x4[i]) / Math.max(Math.abs(x5[i]), EPS);
                    if (e > err) err = e;
                }
            }

            // new step size, used after accepted and rejected steps
            double factor = 5.0;
            if (err > 0) factor = Math.min(5.0, Math.max(0.2, 0.9 * Math.pow(tol / err, 0.2)));
            double hNew = clamp(step * factor);

            // at hmin the step cannot get smaller, so it is accepted
            if (finite && (err <= tol || atMinimum)) {
                System.arraycopy(x5, 0, x, 0, n);
                t += step;
            }
            h = hNew;
        }
        return x;
    }

    private double clamp(double h) {
        return Math.min(hmax, Math.max(hmin, h));
    }

    public String name() {
        return "RK45";
    }
}
