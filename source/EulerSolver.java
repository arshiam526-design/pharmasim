package pharmasim;

// Euler method: x(m+1) = x(m) + h * f(t, x)   (spec 6.2)
public class EulerSolver implements ODESolver {

    private final double h;

    public EulerSolver(double h) {
        if (!(h > 0)) throw new IllegalArgumentException("Step size h must be greater than 0, found " + h);
        this.h = h;
    }

    public double[] integrate(CompartmentModel model, double t0, double[] x0, double t1, double rin) {
        double[] x = x0.clone();
        double[] k = new double[x.length];
        double t = t0;
        while (t1 - t > 1e-12) {
            double step = Math.min(h, t1 - t);   // last step is shortened to end exactly at t1
            model.derivatives(t, x, rin, k);
            for (int i = 0; i < x.length; i++) {
                x[i] += step * k[i];
            }
            t += step;
        }
        return x;
    }

    public String name() {
        return "Euler";
    }
}
