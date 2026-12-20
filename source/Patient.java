package pharmasim;

// one virtual patient with weight, clearance and volume
public class Patient {

    public final int id;
    public final double weightKg;
    public final double cl;   // L/h
    public final double v;    // L, central volume

    public Patient(int id, double weightKg, double cl, double v) {
        this.id = id;
        this.weightKg = weightKg;
        this.cl = cl;
        this.v = v;
    }

    // allometric scaling (spec 3.2 and 8). Use eta = 0 for a single patient.
    public static Patient create(int id, double wt, double clStd, double vStd, double etaCL, double etaV) {
        double cl = clStd * Math.pow(wt / 70.0, 0.75) * Math.exp(etaCL);
        double v = vStd * (wt / 70.0) * Math.exp(etaV);
        return new Patient(id, wt, cl, v);
    }
}
