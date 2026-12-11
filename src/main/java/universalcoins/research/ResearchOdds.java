package universalcoins.research;

final class ResearchOdds {
    static final int SCALE = 10_000;

    enum Rank {
        S, A, B;

        static final Rank[] ALL = values();
    }

    final int sRate;
    final int aRate;
    final int sPity;
    final int aPity;

    ResearchOdds(int sRate, int aRate, int sPity, int aPity) {
        if (sRate <= 0 || aRate <= 0 || (long) sRate + aRate >= SCALE
                || sPity < 1 || sPity > 1000 || aPity < 1 || aPity > sPity) {
            throw new IllegalArgumentException("Invalid rates or guarantees");
        }
        this.sRate = sRate;
        this.aRate = aRate;
        this.sPity = sPity;
        this.aPity = aPity;
    }

    Rank roll(int ticket, int sinceS, int sinceA) {
        if (sinceS >= sPity - 1 || ticket < sRate) {
            return Rank.S;
        }
        if (sinceA >= aPity - 1 || ticket < sRate + aRate) {
            return Rank.A;
        }
        return Rank.B;
    }
}
