package pharmasim;

// central and peripheral compartment, state = [A1, A2]   (spec 4.2)
public class TwoCompartmentModel extends CompartmentModel {

    public TwoCompartmentModel(double cl, double v1, double k12, double k21,
                               double ka, double f, double ke0, boolean useEffectSite) {
        super(cl, v1, k12, k21, ka, f, ke0, useEffectSite);
    }

    protected int amountCount() { return 2; }
    protected int centralIndex() { return 0; }

    protected void amountDerivatives(double t, double[] x, double rin, double[] out) {
        double a1 = x[0], a2 = x[1];
        out[0] = rin - (k10 + k12) * a1 + k21 * a2;
        out[1] = k12 * a1 - k21 * a2;
    }
}
