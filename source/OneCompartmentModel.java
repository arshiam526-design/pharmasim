package pharmasim;

// dA/dt = Rin - kel * A   (spec 4.1)
public class OneCompartmentModel extends CompartmentModel {

    public OneCompartmentModel(double cl, double v1, double k12, double k21,
                               double ka, double f, double ke0, boolean useEffectSite) {
        super(cl, v1, k12, k21, ka, f, ke0, useEffectSite);
    }

    protected int amountCount() { return 1; }
    protected int centralIndex() { return 0; }

    protected void amountDerivatives(double t, double[] x, double rin, double[] out) {
        out[0] = rin - k10 * x[0];   // kel = CL / V
    }
}
