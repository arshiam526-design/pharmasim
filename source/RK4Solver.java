package pharmasim;

// classical fourth-order Runge-Kutta with a fixed step   (spec 6.3)
public class RK4Solver implements ODESolver {

    private final double h;

    public RK4Solver(double h) {
        if (!(h > 0)) throw new IllegalArgumentException("Step size h must be greater than 0, found " + h);
        this.h = h;
    }

    public double[] integrate(CompartmentModel model, double t0, double[] x0, double t1, double rin) {
        double[] x = x0.clone();
        int n = x.length;
        double[] k1 = new double[n], k2 = new double[n], k3 = new double[n], k4 = new double[n];
        double[] tmp = new double[n];
        double t = t0;
        while (t1 - t > 1e-12) {
            double s = Math.min(h, t1 - t);
            model.derivatives(t, x, rin, k1);
            for (int i = 0; i < n; i++) tmp[i] = x[i] + s / 2 * k1[i];
            model.derivatives(t + s / 2, tmp, rin, k2);
            for (int i = 0; i < n; i++) tmp[i] = x[i] + s / 2 * k2[i];
            model.derivatives(t + s / 2, tmp, rin, k3);
            for (int i = 0; i < n; i++) tmp[i] = x[i] + s * k3[i];
            model.derivatives(t + s, tmp, rin, k4);
            for (int i = 0; i < n; i++) {
                x[i] += s / 6.0 * (k1[i] + 2 * k2[i] + 2 * k3[i] + k4[i]);
            }
            t += s;
        }
        return x;
    }

    public String name() {
        return "RK4";
    }
}
