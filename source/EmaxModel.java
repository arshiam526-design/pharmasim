package pharmasim;

// E(C) = E0 + Emax * C^gamma / (EC50^gamma + C^gamma)   (spec 7.1)
public class EmaxModel implements EffectModel {

    private final double e0, emax, ec50, gamma;

    public EmaxModel(double e0, double emax, double ec50, double gamma) {
        if (!(ec50 > 0)) throw new IllegalArgumentException("EC50 must be greater than 0, found " + ec50);
        if (!(gamma > 0)) throw new IllegalArgumentException("gamma must be greater than 0, found " + gamma);
        this.e0 = e0;
        this.emax = emax;
        this.ec50 = ec50;
        this.gamma = gamma;
    }

    public double effect(double c) {
        double cc = Math.max(c, 0.0);   // a tiny negative value would make pow() give NaN
        double cg = Math.pow(cc, gamma);
        return e0 + emax * cg / (Math.pow(ec50, gamma) + cg);
    }
}
