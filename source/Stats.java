package pharmasim;

// mean and standard deviation for the population results. NaN values are skipped.
public class Stats {

    // returns {count, mean, sd, min, max}
    public static double[] summary(double[] values) {
        int n = 0;
        double sum = 0;
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (double v : values) {
            if (Double.isNaN(v)) continue;
            n++;
            sum += v;
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (n == 0) return new double[] { 0, Double.NaN, Double.NaN, Double.NaN, Double.NaN };

        double mean = sum / n;
        double squares = 0;
        for (double v : values) {
            if (!Double.isNaN(v)) squares += (v - mean) * (v - mean);
        }
        double sd = (n > 1) ? Math.sqrt(squares / (n - 1)) : 0;
        return new double[] { n, mean, sd, min, max };
    }
}
