package pharmasim;

// gut, central and peripheral compartment, state = [Ag, A1, A2]   (spec 4.3)
public class OralTwoCompartmentModel extends CompartmentModel {

    public OralTwoCompartmentModel(double cl, double v1, double k12, double k21,
                                   double ka, double f, double ke0, boolean useEffectSite) {
        super(cl, v1, k12, k21, ka, f, ke0, useEffectSite);
        if (!(ka > 0)) throw new IllegalArgumentException("ka must be greater than 0 for the oral model, found " + ka);
        if (!(f > 0 && f <= 1)) throw new IllegalArgumentException("F must be in (0, 1] for the oral model, found " + f);
    }

    protected int amountCount() { return 3; }
    protected int centralIndex() { return 1; }
    public boolean hasGut() { return true; }

    protected void amountDerivatives(double t, double[] x, double rin, double[] out) {
        double ag = x[0], a1 = x[1], a2 = x[2];
        out[0] = -ka * ag;
        out[1] = rin + f * ka * ag - (k10 + k12) * a1 + k21 * a2;
        out[2] = k12 * a1 - k21 * a2;
    }
}
