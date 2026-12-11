package universalcoins.research;

enum ResearchBanner {
    WEAPONS("weapons"),
    ABILITIES("abilities"),
    ROCKETRY("rocketry"),
    MODDED("modded"),
    BUILDER("builder"),
    EXPEDITION("expedition");

    static final ResearchBanner[] ALL = values();

    final String id;

    ResearchBanner(String id) {
        this.id = id;
    }

    String text(String part) {
        return "research.banner." + id + "." + part;
    }
}
