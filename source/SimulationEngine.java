package pharmasim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Runs the dosing schedule of one patient (spec 5 and 6).
// The solver is stopped at every dose time and at the start and end of every infusion,
// so the input rate is constant during a solver call and no dose is skipped.
public class SimulationEngine {

    private final SimulationConfig cfg;
    private final Patient patient;
    private final boolean keepSeries;
    private final CompartmentModel model;
    private final ODESolver solver;
    private final EffectModel effectModel;
    private final double firstDose;

    private double[] x;
    private double maxEffect = Double.NaN;
    private final List<Double> times = new ArrayList<Double>();
    private final List<Double> concs = new ArrayList<Double>();
    private final List<Boolean> pre = new ArrayList<Boolean>();
    private final List<Double> effects = new ArrayList<Double>();
    private final List<Double> ces = new ArrayList<Double>();
    private final List<double[]> amounts = new ArrayList<double[]>();

    private SimulationEngine(SimulationConfig cfg, Patient patient, boolean keepSeries) {
        this.cfg = cfg;
        this.patient = patient;
        this.keepSeries = keepSeries;
        this.model = SimulationFactory.model(cfg, patient);
        this.solver = SimulationFactory.solver(cfg);
        this.effectModel = SimulationFactory.effect(cfg);
        this.firstDose = cfg.useLoadingDose ? loadingDose(cfg, patient) : cfg.doseMg;
        this.x = new double[model.stateSize()];   // every compartment starts empty
    }

    // simulates one patient. If keepSeries is false only times and concentrations are kept.
    public static SimulationResult simulate(SimulationConfig cfg, Patient patient, boolean keepSeries) {
        return new SimulationEngine(cfg, patient, keepSeries).run();
    }

    // loading dose (spec 5.3): Ctarget * V1 / F for oral, Ctarget * V1 for intravenous
    public static double loadingDose(SimulationConfig c, Patient p) {
        double f = (c.route == Route.ORAL) ? c.f : 1.0;
        return c.cTarget * p.v / f;
    }

    private SimulationResult run() {
        int n = cfg.numDoses;
        double tau = cfg.tauHours;
        double h = cfg.stepSizeHours;
        double t = 0;
        int nextDose = 0;

        for (double eventTime : eventTimes()) {
            // move to the next event in steps of h
            while (eventTime - t > 1e-12) {
                double nt = (eventTime - t <= h + 1e-9) ? eventTime : t + h;
                x = solver.integrate(model, t, x, nt, infusionRate(t));
                t = nt;
                boolean doseFollows = cfg.route != Route.INFUSION && nextDose < n
                        && nextDose * tau <= eventTime + 1e-9 && t >= eventTime;
                record(t, doseFollows);
            }
            t = eventTime;

            // give every dose that is due now. Earlier drug stays in the body.
            int given = 0;
            while (nextDose < n && nextDose * tau <= eventTime + 1e-9) {
                double dose = (nextDose == 0) ? firstDose : cfg.doseMg;
                model.applyDose(x, dose, cfg.route);
                nextDose++;
                given++;
            }
            // row after the dose. For an infusion only the row at t = 0 is needed.
            if (given > 0 && (cfg.route != Route.INFUSION || t == 0)) {
                record(t, false);
            }
        }
        return buildResult();
    }

    // times where the solver must stop: doses, infusion ends and the end of the simulation
    private double[] eventTimes() {
        List<Double> list = new ArrayList<Double>();
        for (int k = 0; k < cfg.numDoses; k++) {
            list.add(k * cfg.tauHours);
            if (cfg.route == Route.INFUSION) list.add(k * cfg.tauHours + cfg.infusionTimeHours);
        }
        list.add(cfg.tEnd());

        double[] all = new double[list.size()];
        for (int i = 0; i < all.length; i++) all[i] = list.get(i);
        Arrays.sort(all);

        // remove times that are the same (rounding)
        double[] result = new double[all.length];
        int count = 0;
        for (double v : all) {
            if (count == 0 || v - result[count - 1] > 1e-9) result[count++] = v;
        }
        return Arrays.copyOf(result, count);
    }

    // total infusion rate at time t in mg/h (spec 5.1). Overlapping infusions add up.
    private double infusionRate(double t) {
        if (cfg.route != Route.INFUSION) return 0;
        double rate = 0;
        int k = (int) Math.min(cfg.numDoses - 1, Math.floor((t + 1e-9) / cfg.tauHours));
        while (k >= 0) {
            double end = k * cfg.tauHours + cfg.infusionTimeHours;
            if (end <= t + 1e-9) break;   // this infusion and all earlier ones are finished
            double dose = (k == 0) ? firstDose : cfg.doseMg;
            rate += dose / cfg.infusionTimeHours;
            k--;
        }
        return rate;
    }

    // stores one row of the results
    private void record(double t, boolean beforeDose) {
        double c = model.concentration(x);
        times.add(t);
        concs.add(c);
        pre.add(beforeDose);

        // effect uses Ce if the delayed response is on (spec 7.3)
        double effect = Double.NaN;
        if (effectModel != null) {
            double input = model.usesEffectSite() ? x[model.ceIndex()] : c;
            effect = effectModel.effect(input);
            if (Double.isNaN(maxEffect) || effect > maxEffect) maxEffect = effect;
        }
        if (keepSeries) {
            effects.add(effect);
            if (model.usesEffectSite()) ces.add(x[model.ceIndex()]);
            int amountCount = model.stateSize() - (model.usesEffectSite() ? 1 : 0);
            amounts.add(Arrays.copyOf(x, amountCount));
        }
    }

    private SimulationResult buildResult() {
        SimulationResult r = new SimulationResult();
        r.patient = patient;
        r.solverName = solver.name();
        r.times = toArray(times);
        r.conc = toArray(concs);
        r.preDose = new boolean[pre.size()];
        for (int i = 0; i < r.preDose.length; i++) r.preDose[i] = pre.get(i);
        r.maxEffect = maxEffect;
        r.firstDose = firstDose;
        r.cLow = cfg.cLow;
        r.cHigh = cfg.cHigh;
        r.amountCount = model.stateSize() - (model.usesEffectSite() ? 1 : 0);
        if (keepSeries) {
            r.amounts = amounts.toArray(new double[0][]);
            if (effectModel != null) r.effect = toArray(effects);
            if (model.usesEffectSite()) r.ce = toArray(ces);
        }
        return r;
    }

    private static double[] toArray(List<Double> list) {
        double[] a = new double[list.size()];
        for (int i = 0; i < a.length; i++) a[i] = list.get(i);
        return a;
    }
}
