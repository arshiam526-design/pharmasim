package pharmasim;

import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Arrays;
import java.util.Properties;

// All settings of one run. They can be read from a .properties input file (spec 11).
// A missing or wrong required value gives a clear error, nothing is replaced silently.
public class SimulationConfig implements Cloneable {

    // model choices
    public ModelType modelType = ModelType.ONE_COMP;
    public Route route = Route.BOLUS;
    public SolverType solverType = SolverType.RK4;
    public EffectType effectType = EffectType.NONE;
    public boolean delayedEffect = false;    // use Ce instead of C for the effect (spec 7.3)

    // regimen (spec 5)
    public double weightKg = 70.0;
    public double doseMg = 100.0;
    public double tauHours = 8.0;
    public int numDoses = 3;
    public double infusionTimeHours = 1.0;
    public double followupHours = 24.0;
    public double stepSizeHours = 0.1;
    public boolean useLoadingDose = false;

    // drug constants (appendix A.2)
    public double clStd = 5.0;
    public double vStd = 40.0;
    public double k12 = 0.3;
    public double k21 = 0.2;
    public double ka = 1.0;
    public double f = 1.0;
    public double ke0 = 0.5;
    public double cLow = 1.0;
    public double cHigh = 5.0;
    public double cTarget = 3.0;

    // pharmacodynamic constants (appendix A.3)
    public double e0 = 0.0;
    public double emax = 100.0;
    public double ec50 = 2.0;
    public double gamma = 1.0;
    public double slope = 10.0;

    // adaptive solver settings (appendix A.5)
    public double tol = 1e-6;
    public double hmin = 1e-4;
    public double hmax = 1.0;

    // population (appendix A.4), populationSize 1 means one patient with weightKg
    public int populationSize = 1;
    public double muWT = 70.0;
    public double sigmaWT = 10.0;
    public double omegaCL = 0.2;
    public double omegaV = 0.2;
    public long seed = 12345L;

    // dose search
    public boolean doseSearch = false;
    public double searchMinDose = 50.0;
    public double searchMaxDose = 500.0;
    public int searchSteps = 10;

    // time of the last dose (spec 5.2)
    public double lastDoseStart() {
        return (numDoses - 1) * tauHours;
    }

    // time when the last dose is completely given (end of the last infusion)
    public double lastDoseComplete() {
        if (route == Route.INFUSION) return lastDoseStart() + infusionTimeHours;
        return lastDoseStart();
    }

    // simulation end time (spec 5.4)
    public double tEnd() {
        return lastDoseComplete() + followupHours;
    }

    public SimulationConfig copy() {
        try {
            return (SimulationConfig) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
    }

    public static SimulationConfig loadFromFile(String filePath) throws IOException {
        Properties props = new Properties();
        try (Reader r = new FileReader(filePath)) {
            props.load(r);
        }
        return fromProperties(props);
    }

    public static SimulationConfig fromProperties(Properties p) {
        SimulationConfig c = new SimulationConfig();

        c.modelType = readEnum(p, "modelType", ModelType.class);
        c.route = readEnum(p, "route", Route.class);
        c.solverType = readEnum(p, "solverType", SolverType.class);
        c.effectType = readEnum(p, "effectType", EffectType.class);
        c.delayedEffect = readFlag(p, "delayedEffect");
        c.useLoadingDose = readFlag(p, "useLoadingDose");
        c.doseSearch = readFlag(p, "doseSearch");

        // the second argument says if the value is required for these choices
        boolean twoComp = c.modelType != ModelType.ONE_COMP;
        boolean oral = c.route == Route.ORAL || c.modelType == ModelType.ORAL_TWO_COMP;
        boolean emax = c.effectType == EffectType.EMAX;
        boolean linear = c.effectType == EffectType.LINEAR;
        boolean rk45 = c.solverType == SolverType.RK45;

        c.doseMg = readDouble(p, "doseMg", true, c.doseMg);
        c.tauHours = readDouble(p, "tauHours", true, c.tauHours);
        c.numDoses = readInt(p, "numDoses", true, c.numDoses);
        c.followupHours = readDouble(p, "followupHours", true, c.followupHours);
        c.stepSizeHours = readDouble(p, "stepSizeHours", true, c.stepSizeHours);
        c.infusionTimeHours = readDouble(p, "infusionTimeHours", c.route == Route.INFUSION, c.infusionTimeHours);

        c.clStd = readDouble(p, "clStd", true, c.clStd);
        c.vStd = readDouble(p, "vStd", true, c.vStd);
        c.k12 = readDouble(p, "k12", twoComp, c.k12);
        c.k21 = readDouble(p, "k21", twoComp, c.k21);
        c.ka = readDouble(p, "ka", oral, c.ka);
        c.f = readDouble(p, "f", oral, c.f);
        c.cLow = readDouble(p, "cLow", true, c.cLow);
        c.cHigh = readDouble(p, "cHigh", true, c.cHigh);
        c.cTarget = readDouble(p, "cTarget", c.useLoadingDose, c.cTarget);

        c.e0 = readDouble(p, "e0", emax || linear, c.e0);
        c.emax = readDouble(p, "emax", emax, c.emax);
        c.ec50 = readDouble(p, "ec50", emax, c.ec50);
        c.gamma = readDouble(p, "gamma", emax, c.gamma);
        c.slope = readDouble(p, "slope", linear, c.slope);
        c.ke0 = readDouble(p, "ke0", c.delayedEffect, c.ke0);

        c.tol = readDouble(p, "tol", rk45, c.tol);
        c.hmin = readDouble(p, "hmin", rk45, c.hmin);
        c.hmax = readDouble(p, "hmax", rk45, c.hmax);

        c.populationSize = readInt(p, "populationSize", false, 1);
        boolean population = c.populationSize > 1;
        c.weightKg = readDouble(p, "weightKg", !population, c.weightKg);
        c.muWT = readDouble(p, "muWT", population, c.muWT);
        c.sigmaWT = readDouble(p, "sigmaWT", population, c.sigmaWT);
        c.omegaCL = readDouble(p, "omegaCL", population, c.omegaCL);
        c.omegaV = readDouble(p, "omegaV", population, c.omegaV);
        c.seed = readLong(p, "seed", population, c.seed);

        c.searchMinDose = readDouble(p, "searchMinDose", c.doseSearch, c.searchMinDose);
        c.searchMaxDose = readDouble(p, "searchMaxDose", c.doseSearch, c.searchMaxDose);
        c.searchSteps = readInt(p, "searchSteps", c.doseSearch, c.searchSteps);
        return c;
    }

    // all settings as text, so a run can be saved and repeated (the seed is included)
    public Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("modelType", modelType.name());
        p.setProperty("route", route.name());
        p.setProperty("solverType", solverType.name());
        p.setProperty("effectType", effectType.name());
        p.setProperty("delayedEffect", String.valueOf(delayedEffect));
        p.setProperty("useLoadingDose", String.valueOf(useLoadingDose));
        p.setProperty("doseSearch", String.valueOf(doseSearch));
        p.setProperty("weightKg", String.valueOf(weightKg));
        p.setProperty("doseMg", String.valueOf(doseMg));
        p.setProperty("tauHours", String.valueOf(tauHours));
        p.setProperty("numDoses", String.valueOf(numDoses));
        p.setProperty("infusionTimeHours", String.valueOf(infusionTimeHours));
        p.setProperty("followupHours", String.valueOf(followupHours));
        p.setProperty("stepSizeHours", String.valueOf(stepSizeHours));
        p.setProperty("clStd", String.valueOf(clStd));
        p.setProperty("vStd", String.valueOf(vStd));
        p.setProperty("k12", String.valueOf(k12));
        p.setProperty("k21", String.valueOf(k21));
        p.setProperty("ka", String.valueOf(ka));
        p.setProperty("f", String.valueOf(f));
        p.setProperty("ke0", String.valueOf(ke0));
        p.setProperty("cLow", String.valueOf(cLow));
        p.setProperty("cHigh", String.valueOf(cHigh));
        p.setProperty("cTarget", String.valueOf(cTarget));
        p.setProperty("e0", String.valueOf(e0));
        p.setProperty("emax", String.valueOf(emax));
        p.setProperty("ec50", String.valueOf(ec50));
        p.setProperty("gamma", String.valueOf(gamma));
        p.setProperty("slope", String.valueOf(slope));
        p.setProperty("tol", String.valueOf(tol));
        p.setProperty("hmin", String.valueOf(hmin));
        p.setProperty("hmax", String.valueOf(hmax));
        p.setProperty("populationSize", String.valueOf(populationSize));
        p.setProperty("muWT", String.valueOf(muWT));
        p.setProperty("sigmaWT", String.valueOf(sigmaWT));
        p.setProperty("omegaCL", String.valueOf(omegaCL));
        p.setProperty("omegaV", String.valueOf(omegaV));
        p.setProperty("seed", String.valueOf(seed));
        p.setProperty("searchMinDose", String.valueOf(searchMinDose));
        p.setProperty("searchMaxDose", String.valueOf(searchMaxDose));
        p.setProperty("searchSteps", String.valueOf(searchSteps));
        return p;
    }

    // returns the trimmed text, or null if the value is missing and not required
    private static String readText(Properties p, String key, boolean required) {
        String s = p.getProperty(key);
        if (s != null) s = s.trim();
        if (s == null || s.isEmpty()) {
            if (required) throw new IllegalArgumentException("Missing required setting '" + key + "'.");
            return null;
        }
        return s;
    }

    private static double readDouble(Properties p, String key, boolean required, double def) {
        String s = readText(p, key, required);
        if (s == null) return def;
        try {
            double d = Double.parseDouble(s);
            if (Double.isNaN(d) || Double.isInfinite(d)) throw new NumberFormatException();
            return d;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Setting '" + key + "' must be a number, found '" + s + "'.");
        }
    }

    private static int readInt(Properties p, String key, boolean required, int def) {
        String s = readText(p, key, required);
        if (s == null) return def;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Setting '" + key + "' must be a whole number, found '" + s + "'.");
        }
    }

    private static long readLong(Properties p, String key, boolean required, long def) {
        String s = readText(p, key, required);
        if (s == null) return def;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Setting '" + key + "' must be a whole number, found '" + s + "'.");
        }
    }

    // true/false setting, a missing value means false
    private static boolean readFlag(Properties p, String key) {
        String s = readText(p, key, false);
        if (s == null || s.equalsIgnoreCase("false")) return false;
        if (s.equalsIgnoreCase("true")) return true;
        throw new IllegalArgumentException("Setting '" + key + "' must be true or false, found '" + s + "'.");
    }

    private static <T extends Enum<T>> T readEnum(Properties p, String key, Class<T> type) {
        String s = readText(p, key, true);
        for (T value : type.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(s)) return value;
        }
        throw new IllegalArgumentException("Setting '" + key + "' must be one of "
                + Arrays.toString(type.getEnumConstants()) + ", found '" + s + "'.");
    }
}
