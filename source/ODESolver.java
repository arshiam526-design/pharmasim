package pharmasim;

public interface ODESolver {

    // moves the state x0 from time t0 to t1 with a constant input rate rin
    // returns the new state, x0 is not changed
    double[] integrate(CompartmentModel model, double t0, double[] x0, double t1, double rin);

    String name();
}
