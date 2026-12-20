package pharmasim;

// Base class of the three body models (spec 4).
// State array order:
//   one compartment    [A]
//   two compartment    [A1, A2]
//   oral               [Ag, A1, A2]
// If the delayed effect is on, Ce is added as the last number (spec 7.3).
public abstract class CompartmentModel {

    protected final double cl;
    protected final double v1;
    protected final double k10;
    protected final double k12;
    protected final double k21;
    protected final double ka;
    protected final double f;
    protected final double ke0;
    protected final boolean useEffectSite;

    protected CompartmentModel(double cl, double v1, double k12, double k21,
                               double ka, double f, double ke0, boolean useEffectSite) {
        if (!(cl > 0)) throw new IllegalArgumentException("Clearance must be greater than 0, found " + cl);
        if (!(v1 > 0)) throw new IllegalArgumentException("Central volume must be greater than 0, found " + v1);
        if (!(k12 >= 0)) throw new IllegalArgumentException("k12 must not be negative, found " + k12);
        if (!(k21 >= 0)) throw new IllegalArgumentException("k21 must not be negative, found " + k21);
        if (useEffectSite && !(ke0 > 0)) {
            throw new IllegalArgumentException("ke0 must be greater than 0 when the delayed effect is on, found " + ke0);
        }
        this.cl = cl;
        this.v1 = v1;
        this.k10 = cl / v1;
        this.k12 = k12;
        this.k21 = k21;
        this.ka = ka;
        this.f = f;
        this.ke0 = ke0;
        this.useEffectSite = useEffectSite;
    }

    // number of drug amounts (without Ce)
    protected abstract int amountCount();

    // position of the central compartment in the state array
    protected abstract int centralIndex();

    // fills out[] with the rate of change of every drug amount
    protected abstract void amountDerivatives(double t, double[] x, double rin, double[] out);

    public int stateSize() {
        return amountCount() + (useEffectSite ? 1 : 0);
    }

    // position of Ce in the state array, -1 if the delayed effect is off
    public int ceIndex() {
        return useEffectSite ? amountCount() : -1;
    }

    // writes dx/dt into out, so the solvers do not create a new array every call
    public final void derivatives(double t, double[] x, double rin, double[] out) {
        amountDerivatives(t, x, rin, out);
        if (useEffectSite) {
            int ce = amountCount();
            out[ce] = ke0 * (concentration(x) - x[ce]);   // dCe/dt = ke0 (C - Ce)
        }
    }

    public final double[] derivatives(double t, double[] x, double rin) {
        double[] dx = new double[stateSize()];
        derivatives(t, x, rin, dx);
        return dx;
    }

    // C = A1 / V1
    public double concentration(double[] x) {
        return x[centralIndex()] / v1;
    }

    // adds a dose to the state (spec 5.1). An infusion is handled through rin instead.
    public void applyDose(double[] x, double dose, Route route) {
        if (route == Route.BOLUS) {
            x[centralIndex()] += dose;
        } else if (route == Route.ORAL) {
            if (!hasGut()) {
                throw new IllegalArgumentException("ORAL route needs a model with a gut compartment");
            }
            x[0] += dose;
        }
    }

    public boolean hasGut() {
        return false;
    }

    public double getK10() { return k10; }
    public double getV1() { return v1; }
    public double getCl() { return cl; }
    public boolean usesEffectSite() { return useEffectSite; }
}
