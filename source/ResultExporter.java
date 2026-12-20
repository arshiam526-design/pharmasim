package pharmasim;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;

// saves the results to files (spec 11)
public class ResultExporter {

    // the time series file holds the first patients only so it does not get too big
    public static final int MAX_SERIES_PATIENTS = 50;

    private static String num(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "NA";
        return Double.toString(v);
    }

    // writes four files: <base>_timeseries.csv, _patients.csv, _summary.txt, _settings.properties
    public static void exportAll(StudyResult s, String base) throws IOException {
        writeTimeSeries(new File(base + "_timeseries.csv"), s);
        writePatientMetrics(new File(base + "_patients.csv"), s);

        try (Writer w = new FileWriter(base + "_summary.txt")) {
            w.write(ReportBuilder.build(s));
            if (s.patients.size() > MAX_SERIES_PATIENTS) {
                w.write("\nThe time series file has the first " + MAX_SERIES_PATIENTS + " of "
                        + s.patients.size() + " patients. The patients file has all of them.\n");
            }
        }

        // settings file, it can be loaded again to repeat the run (seed included)
        try (Writer w = new FileWriter(base + "_settings.properties")) {
            s.cfg.toProperties().store(w, "PharmaSim settings");
        }
    }

    // time, compartment amounts, concentration, effect and window status (spec 11)
    private static void writeTimeSeries(File file, StudyResult s) throws IOException {
        int count = Math.min(s.patients.size(), MAX_SERIES_PATIENTS);
        try (BufferedWriter w = new BufferedWriter(new FileWriter(file))) {
            for (int p = 0; p < count; p++) {
                // other patients are simulated again one at a time to save memory
                SimulationResult r = (p == 0) ? s.shown : SimulationEngine.simulate(s.cfg, s.patients.get(p), true);
                if (p == 0) w.write(header(s.cfg, r) + "\n");

                for (int i = 0; i < r.size(); i++) {
                    StringBuilder line = new StringBuilder();
                    line.append(r.patient.id).append(",").append(num(r.times[i]));
                    for (int a = 0; a < r.amountCount; a++) line.append(",").append(num(r.amounts[i][a]));
                    if (r.ce != null) line.append(",").append(num(r.ce[i]));
                    line.append(",").append(num(r.conc[i]));
                    if (r.effect != null) line.append(",").append(num(r.effect[i]));
                    line.append(",").append(r.statusAt(i));
                    w.write(line.toString());
                    w.newLine();
                }
            }
        }
    }

    private static String header(SimulationConfig c, SimulationResult r) {
        String h = "patient_id,time_h";
        if (c.modelType == ModelType.ONE_COMP) h += ",A_mg";
        else if (c.modelType == ModelType.TWO_COMP) h += ",A1_mg,A2_mg";
        else h += ",Ag_mg,A1_mg,A2_mg";
        if (r.ce != null) h += ",Ce_mg_per_L";
        h += ",concentration_mg_per_L";
        if (r.effect != null) h += ",effect";
        h += ",window_status";
        return h;
    }

    // weight, clearance, volume, Cmax, Tmax, AUC, half-life and time in the window (spec 11)
    private static void writePatientMetrics(File file, StudyResult s) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(file))) {
            w.write("patient_id,weight_kg,CL_L_per_h,V_L,loading_dose_mg,Cmax_mg_per_L,Tmax_h,AUC_mg_h_per_L,"
                    + "half_life_h,Racc,Css_avg_mg_per_L,T_sub_h,T_win_h,T_tox_h,pct_sub,pct_win,pct_tox,peak_effect\n");
            for (PatientMetrics m : s.metrics) {
                w.write(m.patient.id + "," + num(m.patient.weightKg) + "," + num(m.patient.cl) + ","
                        + num(m.patient.v) + "," + num(m.loadingDose) + "," + num(m.cmax) + "," + num(m.tmax) + ","
                        + num(m.auc) + "," + num(m.halfLife) + "," + num(m.racc) + "," + num(m.cssAvg) + ","
                        + num(m.tSub) + "," + num(m.tWin) + "," + num(m.tTox) + "," + num(m.pctSub) + ","
                        + num(m.pctWin) + "," + num(m.pctTox) + "," + num(m.maxEffect));
                w.newLine();
            }
        }
    }
}
