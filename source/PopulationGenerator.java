package pharmasim;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// creates the virtual patients (spec 8)
public class PopulationGenerator {

    public static List<Patient> generate(SimulationConfig cfg) {
        List<Patient> patients = new ArrayList<Patient>();

        if (cfg.populationSize == 1) {
            patients.add(Patient.create(1, cfg.weightKg, cfg.clStd, cfg.vStd, 0, 0));
            return patients;
        }

        Random rng = new Random(cfg.seed);   // one generator for the whole population
        for (int i = 1; i <= cfg.populationSize; i++) {
            // draw the weight again until it is between 40 and 150 kg
            double wt = cfg.muWT + cfg.sigmaWT * rng.nextGaussian();
            int tries = 0;
            while (wt < 40 || wt > 150) {
                if (++tries > 100000) {
                    throw new IllegalStateException("Could not draw a weight between 40 and 150 kg. Check muWT and sigmaWT.");
                }
                wt = cfg.muWT + cfg.sigmaWT * rng.nextGaussian();
            }
            double etaCL = cfg.omegaCL * rng.nextGaussian();
            double etaV = cfg.omegaV * rng.nextGaussian();
            patients.add(Patient.create(i, wt, cfg.clStd, cfg.vStd, etaCL, etaV));
        }
        return patients;
    }
}
