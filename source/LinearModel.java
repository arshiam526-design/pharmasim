package pharmasim;

// E(C) = E0 + SLOPE * C   (spec 7.2)
public class LinearModel implements EffectModel {

    private final double e0, slope;

    public LinearModel(double e0, double slope) {
        this.e0 = e0;
        this.slope = slope;
    }

    public double effect(double c) {
        return e0 + slope * c;
    }
}
