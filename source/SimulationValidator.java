package pharmasim;

// checks the settings before a simulation starts (spec 11)
public class SimulationValidator {

    public static void validate(SimulationConfig c) {
        if (c == null) throw new IllegalArgumentException("Configuration is missing.");

        // patients
        if (c.populationSize < 1 || c.populationSize > 100000) {
            bad("populationSize", "must be between 1 and 100000, found " + c.populationSize);
        }
        if (c.populationSize == 1) {
            if (c.weightKg < 40 || c.weightKg > 150) {
                bad("weightKg", "must be between 40 and 150 kg, found " + c.weightKg);
            }
        } else {
            if (c.muWT < 40 || c.muWT > 150) bad("muWT", "mean weight must be between 40 and 150 kg, found " + c.muWT);
            if (c.sigmaWT < 0) bad("sigmaWT", "must not be negative, found " + c.sigmaWT);
            if (c.omegaCL < 0) bad("omegaCL", "must not be negative, found " + c.omegaCL);
            if (c.omegaV < 0) bad("omegaV", "must not be negative, found " + c.omegaV);
        }

        // regimen
        if (c.doseMg <= 0) bad("doseMg", "must be greater than 0 mg, found " + c.doseMg);
        if (c.tauHours <= 0) bad("tauHours", "dosing interval must be greater than 0 h, found " + c.tauHours);
        if (c.numDoses < 1) bad("numDoses", "must be at least 1, found " + c.numDoses);
        if (c.followupHours < 0) bad("followupHours", "must not be negative, found " + c.followupHours);
        if (c.stepSizeHours <= 0) bad("stepSizeHours", "must be greater than 0 h, found " + c.stepSizeHours);
        if (c.route == Route.INFUSION && c.infusionTimeHours <= 0) {
            bad("infusionTimeHours", "must be greater than 0 h for an infusion, found " + c.infusionTimeHours);
        }
        if (c.tEnd() / c.stepSizeHours > 2000000) {
            bad("stepSizeHours", "is too small for this simulation length (more than 2 million steps)");
        }

        // drug
        if (c.clStd <= 0) bad("clStd", "clearance must be greater than 0 L/h, found " + c.clStd);
        if (c.vStd <= 0) bad("vStd", "volume must be greater than 0 L, found " + c.vStd);
        if (c.modelType != ModelType.ONE_COMP) {
            if (c.k12 < 0) bad("k12", "must not be negative, found " + c.k12);
            if (c.k21 < 0) bad("k21", "must not be negative, found " + c.k21);
        }
        if (c.route == Route.ORAL && c.modelType != ModelType.ORAL_TWO_COMP) {
            bad("route", "ORAL can only be used with the ORAL_TWO_COMP model because it needs a gut compartment");
        }
        if (c.route == Route.ORAL || c.modelType == ModelType.ORAL_TWO_COMP) {
            if (c.ka <= 0) bad("ka", "must be greater than 0 per hour, found " + c.ka);
            if (c.f <= 0 || c.f > 1) bad("f", "bioavailability must be between 0 and 1, found " + c.f);
        }
        if (c.cLow < 0) bad("cLow", "must not be negative, found " + c.cLow);
        if (c.cLow >= c.cHigh) bad("cHigh", "must be greater than cLow (cLow=" + c.cLow + ", cHigh=" + c.cHigh + ")");
        if (c.useLoadingDose && (c.cTarget < c.cLow || c.cTarget > c.cHigh)) {
            bad("cTarget", "must be inside the therapeutic window, found " + c.cTarget);
        }

        // effect
        if (c.effectType == EffectType.EMAX) {
            if (c.ec50 <= 0) bad("ec50", "must be greater than 0 mg/L, found " + c.ec50);
            if (c.gamma <= 0) bad("gamma", "must be greater than 0, found " + c.gamma);
        }
        if (c.delayedEffect) {
            if (c.effectType == EffectType.NONE) bad("delayedEffect", "needs an effect model, choose EMAX or LINEAR");
            if (c.ke0 <= 0) bad("ke0", "must be greater than 0 per hour, found " + c.ke0);
        }

        // adaptive solver
        if (c.solverType == SolverType.RK45) {
            if (c.tol <= 0) bad("tol", "must be greater than 0, found " + c.tol);
            if (c.hmin <= 0) bad("hmin", "must be greater than 0 h, found " + c.hmin);
            if (c.hmax < c.hmin) bad("hmax", "must not be smaller than hmin");
        }

        // dose search
        if (c.doseSearch) {
            if (c.searchMinDose <= 0) bad("searchMinDose", "must be greater than 0 mg, found " + c.searchMinDose);
            if (c.searchMaxDose <= c.searchMinDose) bad("searchMaxDose", "must be greater than searchMinDose");
            if (c.searchSteps < 2 || c.searchSteps > 200) bad("searchSteps", "must be between 2 and 200, found " + c.searchSteps);
        }
    }

    private static void bad(String setting, String reason) {
        throw new IllegalArgumentException("Invalid setting '" + setting + "': " + reason + ".");
    }
}
