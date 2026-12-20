package pharmasim;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;

// test program for the solvers, models and PKAnalyzer
public class Demo {

    static int failures = 0;

    static void check(String what, boolean ok) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + what);
        if (!ok) failures++;
    }


    // small engine used by the tests: the solver is stopped at every dose time
    // and at the end of every infusion, so it never steps over a dose.
    // returns rows {time, concentration, isPostDoseRow(1/0)}
    static List<double[]> runRegimen(CompartmentModel m, ODESolver s, Route route,
                                     double d, double tau, int n, double tinf,
                                     double tend, double rowStep) {
        TreeSet<Double> special = new TreeSet<>();
        for (int k = 0; k < n; k++) {
            special.add(k * tau);
            if (route == Route.INFUSION) special.add(k * tau + tinf);
        }
        special.add(tend);
        double r0 = (route == Route.INFUSION) ? d / tinf : 0;

        double[] x = new double[m.stateSize()];
        List<double[]> rows = new ArrayList<>();
        double t = 0;
        for (double sp : special) {
            while (sp - t > 1e-12) {                       // move toward the next special time
                double nt = Math.min(sp, t + rowStep);
                double rin = 0;
                for (int k = 0; k < n; k++) {              // is an infusion running during [t, nt)?
                    if (route == Route.INFUSION && t >= k * tau - 1e-9 && t < k * tau + tinf - 1e-9) rin = r0;
                }
                x = s.integrate(m, t, x, nt, rin);
                t = nt;
                rows.add(new double[]{t, m.concentration(x), 0});   // before any dose at this time
            }
            t = sp;
            boolean doseHere = false;
            for (int k = 0; k < n; k++) if (Math.abs(sp - k * tau) < 1e-9) doseHere = true;
            if (doseHere) {
                m.applyDose(x, d, route);                   // bolus -> central, oral -> gut, infusion -> nothing
                rows.add(new double[]{t, m.concentration(x), 1});   // row AFTER the dose
            }
        }
        return rows;
    }

    // exact curve: add up shifted single-dose curves (the model is linear)
    static double exactMulti(Route route, double d, double f, double ka, double v, double kel,
                             double tau, int n, double tinf, double t, boolean includeDoseAtT) {
        double sum = 0;
        for (int k = 0; k < n; k++) {
            double tk = k * tau;
            if (tk > t + 1e-9) continue;
            if (!includeDoseAtT && Math.abs(tk - t) < 1e-9) continue;
            double tt = t - tk;
            if (route == Route.BOLUS)         sum += AnalyticalReference.bolus(d, v, kel, tt);
            else if (route == Route.ORAL)     sum += AnalyticalReference.oral(d, f, ka, v, kel, tt);
            else                              sum += AnalyticalReference.infusion(d / tinf, tinf, v, kel, tt);
        }
        return sum;
    }

    static double worstError(List<double[]> rows, Route route, double d, double f, double ka,
                             double v, double kel, double tau, int n, double tinf) {
        double worst = 0;
        for (double[] r : rows) {
            double ex = exactMulti(route, d, f, ka, v, kel, tau, n, tinf, r[0], r[2] == 1);
            worst = Math.max(worst, Math.abs(r[1] - ex));
        }
        return worst;
    }

    public static void main(String[] args) {
        if (args.length > 0 && "--browser-console".equals(args[0])) {
            try {
                System.setOut(new PrintStream(new FileOutputStream("/files/demo-console.txt"), true, "UTF-8"));
            } catch (IOException e) {
                throw new IllegalStateException("Could not create the browser console output file.", e);
            }
        }
        // Example drug: CL = 5 L/h, V = 40 L  ->  kel = 0.125 /h
        double cl = 5, v = 40, kel = cl / v;

        // 1. one-compartment IV bolus, three solvers vs exact
        System.out.println("1) One-compartment IV bolus, 100 mg, 24 h (readings every 1 h)");
        CompartmentModel one = new OneCompartmentModel(cl, v, 0, 0, 0, 1, 0, false);
        ODESolver[] solvers = {
            new EulerSolver(0.5), new RK4Solver(0.5), new RK45Solver(1e-6, 1e-4, 1.0, 0.1)
        };
        double[] errs = new double[3];
        for (int s = 0; s < 3; s++) {
            double[] x = new double[one.stateSize()];
            one.applyDose(x, 100, Route.BOLUS);
            double[] sim = new double[25], exact = new double[25];
            sim[0] = one.concentration(x);
            exact[0] = AnalyticalReference.bolus(100, v, kel, 0);
            for (int h = 1; h <= 24; h++) {
                x = solvers[s].integrate(one, h - 1, x, h, 0);
                sim[h] = one.concentration(x);
                exact[h] = AnalyticalReference.bolus(100, v, kel, h);
            }
            errs[s] = AnalyticalReference.maxError(sim, exact);
            System.out.printf("  %-6s max error = %.3e mg/L%n", solvers[s].name(), errs[s]);
        }
        check("RK4 and RK45 are both very close to exact", errs[1] < 1e-4 && errs[2] < 1e-4);
        check("Euler is a bit off (worse than RK4 and RK45)", errs[0] > errs[1] && errs[0] > errs[2]);
        check("Euler is still close (< 0.1 mg/L)", errs[0] < 0.1);

        // 2. infusion with rin, one-compartment
        System.out.println("2) One-compartment infusion, 100 mg over 4 h, then 20 h decline");
        double r0 = 100.0 / 4.0;
        ODESolver rk45 = new RK45Solver(1e-8, 1e-6, 1.0, 0.1);
        double[] x = new double[1];
        x = rk45.integrate(one, 0, x, 4, r0);     // infusion on
        x = rk45.integrate(one, 4, x, 24, 0);     // infusion off
        double exactInf = AnalyticalReference.infusion(r0, 4, v, kel, 24);
        System.out.printf("  C(24) sim = %.8f, exact = %.8f%n", one.concentration(x), exactInf);
        check("infusion matches exact", Math.abs(one.concentration(x) - exactInf) < 1e-6);

        // 3. oral model with k12 = k21 = 0 vs analytical oral
        System.out.println("3) Oral model (no peripheral exchange) vs exact oral formula");
        double ka = 1.2, f = 0.9;
        CompartmentModel oral = new OralTwoCompartmentModel(cl, v, 0, 0, ka, f, 0, false);
        double[] xo = new double[oral.stateSize()];
        check("state size is 3 and hasGut() is true", oral.stateSize() == 3 && oral.hasGut());
        oral.applyDose(xo, 100, Route.ORAL);
        double[] xr = new RK4Solver(0.01).integrate(oral, 0, xo, 6, 0);
        double exactOral = AnalyticalReference.oral(100, f, ka, v, kel, 6);
        System.out.printf("  C(6) sim = %.8f, exact = %.8f%n", oral.concentration(xr), exactOral);
        check("oral matches exact", Math.abs(oral.concentration(xr) - exactOral) < 1e-6);

        boolean rejected = false;
        try { one.applyDose(new double[1], 100, Route.ORAL); }
        catch (IllegalArgumentException e) { rejected = true; }
        check("ORAL dose on a model without gut is rejected", rejected);

        // 4. two-compartment: RK4 vs RK45, mass check
        System.out.println("4) Two-compartment bolus (k12 = 0.3, k21 = 0.2)");
        CompartmentModel two = new TwoCompartmentModel(cl, v, 0.3, 0.2, 0, 1, 0, false);
        double[] x2 = new double[2];
        two.applyDose(x2, 100, Route.BOLUS);
        double[] a = new RK4Solver(0.01).integrate(two, 0, x2, 12, 0);
        double[] b = new RK45Solver(1e-8, 1e-6, 1.0, 0.1).integrate(two, 0, x2, 12, 0);
        double[] c = new EulerSolver(0.5).integrate(two, 0, x2, 12, 0);
        System.out.printf("  C(12): RK4=%.6f  RK45=%.6f  Euler(h=0.5)=%.6f%n",
                two.concentration(a), two.concentration(b), two.concentration(c));
        check("RK4 and RK45 agree", Math.abs(two.concentration(a) - two.concentration(b)) < 1e-6);
        check("input array was not modified", x2[0] == 100 && x2[1] == 0);

        // 5. delayed effect Ce
        System.out.println("5) Delayed effect Ce (ke0 = 0.5)");
        CompartmentModel ceModel = new OneCompartmentModel(cl, v, 0, 0, 0, 1, 0.5, true);
        double[] xc = new double[ceModel.stateSize()];
        ceModel.applyDose(xc, 100, Route.BOLUS);
        check("state size is 2 (A + Ce) and Ce is last", ceModel.stateSize() == 2 && ceModel.ceIndex() == 1);
        double[] xc1 = new RK45Solver(1e-8, 1e-6, 1.0, 0.1).integrate(ceModel, 0, xc, 3, 0);
        // exact: Ce(t) = C0 * ke0/(ke0-kel) * (e^-kel t - e^-ke0 t)
        double exactCe = 2.5 * 0.5 / (0.5 - kel) * (Math.exp(-kel * 3) - Math.exp(-0.5 * 3));
        System.out.printf("  Ce(3) sim = %.8f, exact = %.8f%n", xc1[1], exactCe);
        check("Ce matches exact", Math.abs(xc1[1] - exactCe) < 1e-6);

        // 6. effect models
        System.out.println("6) Effect models");
        EffectModel emax = new EmaxModel(1, 10, 2, 2);
        check("Emax at C = EC50 gives E0 + Emax/2 = 6", Math.abs(emax.effect(2) - 6) < 1e-12);
        check("Emax at C = 0 gives E0", emax.effect(0) == 1);
        check("Linear 1 + 3 * 2 = 7", new LinearModel(1, 3).effect(2) == 7);

        // 7. PKAnalyzer
        System.out.println("7) PKAnalyzer");
        double[] t = new double[25], cc = new double[25];
        for (int i = 0; i <= 24; i++) { t[i] = i; cc[i] = AnalyticalReference.bolus(100, v, kel, i); }
        check("cmax = 2.5, tmax = 0", PKAnalyzer.cmax(cc) == 2.5 && PKAnalyzer.tmax(t, cc) == 0);
        double exactAuc = 2.5 / kel * (1 - Math.exp(-kel * 24));
        System.out.printf("  AUC trapezoid = %.4f, exact = %.4f%n", PKAnalyzer.auc(t, cc), exactAuc);
        check("AUC close to exact", Math.abs(PKAnalyzer.auc(t, cc) - exactAuc) < 0.1);
        double hl = PKAnalyzer.halfLife(t, cc, 0);
        System.out.printf("  half-life = %.6f, exact ln2/kel = %.6f%n", hl, Math.log(2) / kel);
        check("half-life matches ln2/kel", Math.abs(hl - Math.log(2) / kel) < 1e-9);
        check("half-life NaN if tLast is after the last 5 points", Double.isNaN(PKAnalyzer.halfLife(t, cc, 22)));
        check("half-life NaN if fewer than 5 points",
                Double.isNaN(PKAnalyzer.halfLife(new double[]{0, 1, 2}, new double[]{3, 2, 1}, 0)));
        check("half-life NaN if curve is not falling",
                Double.isNaN(PKAnalyzer.halfLife(new double[]{0,1,2,3,4}, new double[]{1,2,3,4,5}, 0)));

        // window: line from 0 to 10 over 10 h, window [2, 6] -> below 2, inside 4, above 4
        double[] w = PKAnalyzer.windowTimes(new double[]{0, 10}, new double[]{0, 10}, 2, 6);
        System.out.printf("  window times = [%.3f, %.3f, %.3f]%n", w[0], w[1], w[2]);
        check("window: 2 h below, 4 h inside, 4 h above",
                Math.abs(w[0] - 2) < 1e-12 && Math.abs(w[1] - 4) < 1e-12 && Math.abs(w[2] - 4) < 1e-12);
        double[] w2 = PKAnalyzer.windowTimes(t, cc, 0.3, 1.5);
        check("window parts add up to total time 24",
                Math.abs(w2[0] + w2[1] + w2[2] - 24) < 1e-9);

        // accumulation: 3 doses every 8 h, 100 mg bolus, rows every 0.5 h (RK4)
        CompartmentModel acc = new OneCompartmentModel(cl, v, 0, 0, 0, 1, 0, false);
        ODESolver r4 = new RK4Solver(0.05);
        double[] xa = new double[1];
        int rows = 8 * 3 * 2 + 1;
        double[] ta = new double[rows], ca = new double[rows];
        int idx = 0;
        double tNow = 0;
        for (int dose = 0; dose < 3; dose++) {
            acc.applyDose(xa, 100, Route.BOLUS);
            for (int s = 0; s < 16; s++) {
                ta[idx] = tNow; ca[idx] = acc.concentration(xa); idx++;
                xa = r4.integrate(acc, tNow, xa, tNow + 0.5, 0);
                tNow += 0.5;
            }
        }
        ta[idx] = tNow; ca[idx] = acc.concentration(xa);
        double racc = PKAnalyzer.accumulationRatio(ta, ca, 8, 16);
        double expected = 1 + Math.exp(-kel * 8) + Math.exp(-kel * 16);
        System.out.printf("  Racc = %.6f, exact = %.6f%n", racc, expected);
        check("accumulation ratio matches 1 + e^-8k + e^-16k", Math.abs(racc - expected) < 1e-6);

        check("Css,avg = 0.9 * 100 / (5 * 8) = 2.25", Math.abs(PKAnalyzer.cssAvg(0.9, 100, 5, 8) - 2.25) < 1e-12);

        // 8. RK45 never goes past t1 and handles zero-length span
        System.out.println("8) Edge cases");
        double[] same = rk45.integrate(one, 5, new double[]{7}, 5, 0);
        check("t0 == t1 returns the same state", same[0] == 7);

        // 9. safety checks (manual: clear errors, no silent defaults, no endless loops)
        System.out.println("9) Safety checks");
        double[] xt = {10, 4, 1};
        double[] d1 = oral.derivatives(0, xt, 0);
        double[] d2 = new double[3];
        oral.derivatives(0, xt, 0, d2);
        check("derivatives(...) and the no-new-array version agree",
                d1[0] == d2[0] && d1[1] == d2[1] && d1[2] == d2[2]);
        check("rate check: Ag' = -ka*Ag = -12", Math.abs(d1[0] + 12) < 1e-12);

        boolean badKe0 = false;
        try { new OneCompartmentModel(5, 40, 0, 0, 0, 1, 0, true); }
        catch (IllegalArgumentException e) { badKe0 = true; }
        check("delayed effect with ke0 = 0 is rejected", badKe0);

        boolean badF = false;
        try { new OralTwoCompartmentModel(5, 40, 0, 0, 1.2, 1.5, 0, false); }
        catch (IllegalArgumentException e) { badF = true; }
        check("oral model with F = 1.5 is rejected", badF);

        boolean threw = false;
        try { rk45.integrate(one, 0, new double[]{1}, 10, Double.NaN); }
        catch (IllegalStateException e) { threw = true; }
        check("RK45 stops with an error on NaN instead of looping forever", threw);

        // window with both limits crossed inside ONE interval: C goes 0 -> 10, window [2,6]
        // and a falling line 10 -> 0 gives the mirror image
        double[] wd = PKAnalyzer.windowTimes(new double[]{0, 10}, new double[]{10, 0}, 2, 6);
        check("falling line: 4 h above, 4 h inside, 2 h below",
                Math.abs(wd[0] - 2) < 1e-12 && Math.abs(wd[1] - 4) < 1e-12 && Math.abs(wd[2] - 4) < 1e-12);

        // 10. engine-style multi-dose runs 
        System.out.println("10) Five doses every 8 h, 24 h follow-up, RK45, rows every 0.5 h");
        ODESolver rkx = new RK45Solver(1e-8, 1e-4, 1.0, 0.1);
        double tauM = 8, tendM = 4 * tauM + 24;
        int nM = 5;

        CompartmentModel mB = new OneCompartmentModel(cl, v, 0, 0, 0, 1, 0, false);
        List<double[]> rowsB = runRegimen(mB, rkx, Route.BOLUS, 100, tauM, nM, 0, tendM, 0.5);
        double eB = worstError(rowsB, Route.BOLUS, 100, 1, 0, v, kel, tauM, nM, 0);
        System.out.printf("  bolus    worst error vs exact = %.2e%n", eB);
        check("multi-dose bolus matches exact (solver stops at every dose)", eB < 1e-6);

        CompartmentModel mO = new OralTwoCompartmentModel(cl, v, 0, 0, 1.2, 0.9, 0, false);
        List<double[]> rowsO = runRegimen(mO, rkx, Route.ORAL, 100, tauM, nM, 0, tendM, 0.5);
        double eO = worstError(rowsO, Route.ORAL, 100, 0.9, 1.2, v, kel, tauM, nM, 0);
        System.out.printf("  oral     worst error vs exact = %.2e%n", eO);
        check("multi-dose oral matches exact", eO < 1e-6);

        CompartmentModel mI = new OneCompartmentModel(cl, v, 0, 0, 0, 1, 0, false);
        List<double[]> rowsI = runRegimen(mI, rkx, Route.INFUSION, 100, tauM, nM, 2, tendM + 2, 0.5);
        double eI = worstError(rowsI, Route.INFUSION, 100, 1, 0, v, kel, tauM, nM, 2);
        System.out.printf("  infusion worst error vs exact = %.2e%n", eI);
        check("multi-dose infusion matches exact (solver stops at start and end of each infusion)", eI < 1e-6);

        // measurements on the multi-dose bolus table
        int rn = rowsB.size();
        double[] tt = new double[rn], cc2 = new double[rn];
        for (int i = 0; i < rn; i++) { tt[i] = rowsB.get(i)[0]; cc2[i] = rowsB.get(i)[1]; }
        double lastStart = (nM - 1) * tauM;
        double expRacc = 0;
        for (int k = 0; k < nM; k++) expRacc += Math.exp(-kel * k * tauM);
        double raccM = PKAnalyzer.accumulationRatio(tt, cc2, tauM, lastStart);
        System.out.printf("  Racc = %.6f (exact %.6f)%n", raccM, expRacc);
        check("Racc on the multi-dose table is correct (rows duplicated at dose times are handled)",
                Math.abs(raccM - expRacc) < 1e-6);
        double hlM = PKAnalyzer.halfLife(tt, cc2, lastStart);
        check("half-life on the multi-dose table is correct", Math.abs(hlM - Math.log(2) / kel) < 1e-6);
        double[] wM = PKAnalyzer.windowTimes(tt, cc2, 0.5, 2.0);
        System.out.printf("  window: below %.2f h, inside %.2f h, above %.2f h (total %.2f)%n",
                wM[0], wM[1], wM[2], wM[0] + wM[1] + wM[2]);
        check("window times add up to the simulated time", Math.abs(wM[0] + wM[1] + wM[2] - tendM) < 1e-9);

        // speed: one patient with all three solvers, then 1000 patients with RK45
        long t0 = System.nanoTime();
        for (int p = 0; p < 1000; p++) {
            runRegimen(new OneCompartmentModel(cl * (0.8 + 0.0004 * p), v, 0, 0, 0, 1, 0, false),
                       new RK45Solver(1e-6, 1e-4, 1.0, 0.1), Route.BOLUS, 100, tauM, nM, 0, tendM, 0.5);
        }
        double ms = (System.nanoTime() - t0) / 1e6;
        System.out.printf("  1000 patients, RK45: %.0f ms%n", ms);
        check("1000-patient population run is fast (< 5 s)", ms < 5000);

        System.out.println();
        System.out.println(failures == 0 ? "ALL CHECKS PASSED" : failures + " CHECK(S) FAILED");
    }
}
