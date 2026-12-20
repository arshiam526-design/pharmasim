package pharmasim;

// creates the model, solver and effect model chosen in the settings
public class SimulationFactory {

    public static CompartmentModel model(SimulationConfig c, Patient p) {
        boolean ce = c.delayedEffect;
        if (c.modelType == ModelType.ONE_COMP) {
            return new OneCompartmentModel(p.cl, p.v, 0, 0, 0, c.f, c.ke0, ce);
        }
        if (c.modelType == ModelType.TWO_COMP) {
            return new TwoCompartmentModel(p.cl, p.v, c.k12, c.k21, 0, c.f, c.ke0, ce);
        }
        return new OralTwoCompartmentModel(p.cl, p.v, c.k12, c.k21, c.ka, c.f, c.ke0, ce);
    }

    public static ODESolver solver(SimulationConfig c) {
        if (c.solverType == SolverType.EULER) return new EulerSolver(c.stepSizeHours);
        if (c.solverType == SolverType.RK4) return new RK4Solver(c.stepSizeHours);
        return new RK45Solver(c.tol, c.hmin, c.hmax, c.stepSizeHours);
    }

    // returns null if there is no effect model
    public static EffectModel effect(SimulationConfig c) {
        if (c.effectType == EffectType.EMAX) return new EmaxModel(c.e0, c.emax, c.ec50, c.gamma);
        if (c.effectType == EffectType.LINEAR) return new LinearModel(c.e0, c.slope);
        return null;
    }
}
