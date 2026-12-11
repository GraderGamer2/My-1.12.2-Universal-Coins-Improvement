package universalcoins.research;

enum ResearchBanner {
    WEAPONS("weapons"),
    ABILITIES("abilities"),
    ROCKETRY("rocketry"),
    MODDED("modded"),
    RELICS("relics"),
    EXPEDITION("expedition"),
    LEGACY_BUILDER("builder");

    static final ResearchBanner[] PLAYABLE = {WEAPONS, ABILITIES, ROCKETRY, MODDED, RELICS, EXPEDITION};
    static final ResearchBanner[] HISTORY = values();

    final String id;

    ResearchBanner(String id) {
        this.id = id;
    }

    String text(String part) {
        return "research.banner." + id + "." + part;
    }

    String progressKey() {
        return this == RELICS ? LEGACY_BUILDER.id : id;
    }

    boolean allowsEnhancedGear() {
        return this == MODDED || this == RELICS;
    }
}
