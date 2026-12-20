package pharmasim;

// the recorded curves of one patient.
// At a bolus or oral dose time there are two rows with the same time:
// one just before the dose (preDose = true) and one just after it.
// amounts, effect and ce are null if the full series was not kept.
public class SimulationResult {

    public Patient patient;
    public String solverName;
    public double[] times;
    public double[] conc;
    public boolean[] preDose;
    public double[][] amounts;
    public double[] effect;
    public double[] ce;
    public int amountCount;
    public double maxEffect = Double.NaN;
    public double firstDose;
    public double cLow, cHigh;

    public int size() {
        return times.length;
    }

    // therapeutic window status of row i (spec 9.5)
    public String statusAt(int i) {
        if (conc[i] < cLow) return "SUBTHERAPEUTIC";
        if (conc[i] <= cHigh) return "THERAPEUTIC";
        return "TOXIC";
    }
}
