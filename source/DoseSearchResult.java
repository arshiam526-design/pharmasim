package pharmasim;

// result of the dose search: one entry for every dose that was tried
public class DoseSearchResult {

    public double[] doses;
    public double[] meanPctWin;
    public double[] meanPctTox;
    public double[] meanCmax;
    public int bestIndex;
    public int patientsUsed;

    public double bestDose() {
        return doses[bestIndex];
    }
}
