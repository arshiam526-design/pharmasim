package pharmasim;

// turns a concentration into an effect
public interface EffectModel {
    double effect(double c);
}
