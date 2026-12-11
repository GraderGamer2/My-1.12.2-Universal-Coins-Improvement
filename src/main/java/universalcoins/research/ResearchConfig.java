package universalcoins.research;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import universalcoins.UniversalCoins;
import universalcoins.research.ResearchOdds.Rank;
import universalcoins.research.ResearchRewards.Entry;
import universalcoins.research.ResearchRewards.Pool;
import universalcoins.research.ResearchRewards.StackReward;
import universalcoins.research.ResearchRewards.Tier;

final class ResearchConfig {
    static final int MAX_HISTORY = 100;
    private static final int MAX_CONFIG_ENTRIES = 2048;
    private static final int PRICE_REVISION = 1;
    private static final Logger LOGGER = LogManager.getLogger("Universal Coins Research");
    private static final String DEFAULTS = "/assets/universalcoins/research/defaults.json";
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static ResearchConfig active;

    private final Map<ResearchBanner, Pool> pools = new EnumMap<>(ResearchBanner.class);
    final int historyLimit;

    static ResearchConfig active() {
        return active;
    }

    static void load(Path configDirectory) {
        Path path = configDirectory.resolve("universalcoins-research.json");
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(configDirectory);
                try (InputStream defaults = ResearchConfig.class.getResourceAsStream(DEFAULTS)) {
                    Files.copy(defaults, path);
                }
            }
            if (Files.size(path) > 1_048_576L) {
                throw new IllegalArgumentException("Config exceeds 1 MiB");
            }
            JsonObject document;
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                document = new JsonParser().parse(reader).getAsJsonObject();
            }
            boolean upgraded = addRelicsToLegacyConfig(document);
            upgraded |= upgradePriceDefaults(document);
            active = new ResearchConfig(JSON.fromJson(document, ConfigFile.class));
            if (upgraded) {
                saveUpgradedConfig(path, document);
            }
        } catch (IOException | RuntimeException ex) {
            LOGGER.warn("Unable to load {}. Research is disabled.", path, ex);
            active = new ResearchConfig();
        }
    }

    static void unload() {
        active = null;
    }

    static boolean addRelicsToLegacyConfig(JsonObject document) throws IOException {
        JsonObject banners = document.getAsJsonObject("banners");
        if (banners == null || !banners.has(ResearchBanner.LEGACY_BUILDER.id) || banners.has(ResearchBanner.RELICS.id)) {
            return false;
        }
        try (Reader reader = new InputStreamReader(ResearchConfig.class.getResourceAsStream(DEFAULTS),
                StandardCharsets.UTF_8)) {
            JsonObject defaults = new JsonParser().parse(reader).getAsJsonObject().getAsJsonObject("banners");
            banners.add(ResearchBanner.RELICS.id, defaults.get(ResearchBanner.RELICS.id));
        }
        return true;
    }

    static boolean upgradePriceDefaults(JsonObject document) {
        JsonElement revision = document.get("priceRevision");
        if (revision != null && revision.isJsonPrimitive() && revision.getAsJsonPrimitive().isNumber()
                && revision.getAsDouble() >= PRICE_REVISION) {
            return false;
        }
        JsonObject banners = document.getAsJsonObject("banners");
        if (banners == null) {
            return false;
        }
        replaceOldPrice(banners, ResearchBanner.WEAPONS, 1_500, 3_000);
        replaceOldPrice(banners, ResearchBanner.MODDED, 4_000, 5_000);
        replaceOldPrice(banners, ResearchBanner.RELICS, 2_000, 5_000);
        replaceOldPrice(banners, ResearchBanner.EXPEDITION, 2_750, 4_000);
        document.addProperty("priceRevision", PRICE_REVISION);
        return true;
    }

    private static void replaceOldPrice(JsonObject banners, ResearchBanner banner, int previous, int replacement) {
        JsonElement entry = banners.get(banner.id);
        if (entry != null && entry.isJsonObject()) {
            JsonObject settings = entry.getAsJsonObject();
            if (new JsonPrimitive(previous).equals(settings.get("coins"))) {
                settings.addProperty("coins", replacement);
            }
        }
    }

    private static void saveUpgradedConfig(Path path, JsonObject document) {
        try {
            Path temporary = Files.createTempFile(path.getParent(), "universalcoins-research-", ".tmp");
            try {
                Files.write(temporary, (JSON.toJson(document) + "\n").getBytes(StandardCharsets.UTF_8));
                try {
                    Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException ex) {
            LOGGER.warn("Could not save the research config upgrade to {}. Using it for this session.", path, ex);
        }
    }

    private ResearchConfig() {
        historyLimit = MAX_HISTORY;
        for (ResearchBanner banner : ResearchBanner.PLAYABLE) {
            pools.put(banner, unavailable("invalid_config"));
        }
    }

    private ResearchConfig(ConfigFile file) {
        if (file == null || file.banners == null || file.historyLimit < 1 || file.historyLimit > MAX_HISTORY) {
            throw new IllegalArgumentException("Expected a banners object and a historyLimit from 1 to 100");
        }
        historyLimit = file.historyLimit;
        ResearchCatalog catalog = new ResearchCatalog(file.excludedItems,
                includesRegistry(file, ResearchBanner.WEAPONS),
                includesRegistry(file, ResearchBanner.MODDED), includesRegistry(file, ResearchBanner.ABILITIES));
        for (ResearchBanner banner : ResearchBanner.PLAYABLE) {
            try {
                pools.put(banner, build(banner, file.banners.get(banner.id), catalog));
            } catch (RuntimeException | LinkageError ex) {
                LOGGER.warn("Research banner {} could not load: {}", banner.id, ex.toString());
                pools.put(banner, unavailable("invalid_config"));
            }
        }
    }

    Pool pool(ResearchBanner banner) {
        return pools.get(banner);
    }

    private static boolean includesRegistry(ConfigFile file, ResearchBanner banner) {
        BannerSpec spec = file.banners.get(banner.id);
        return spec != null && spec.enabled && spec.includeRegistry;
    }

    private static Pool build(ResearchBanner banner, BannerSpec spec, ResearchCatalog catalog) {
        if (spec == null || !spec.enabled) {
            return unavailable("disabled");
        }
        if (spec.coins < 1 || spec.coins > Integer.MAX_VALUE / 10) {
            throw new IllegalArgumentException("Invalid price");
        }
        ResearchOdds odds = new ResearchOdds(spec.sRate, spec.aRate, spec.sPity, spec.aPity);
        if (banner == ResearchBanner.ABILITIES && !ForgeRegistries.ITEMS.containsKey(ResearchCatalog.ABILITY_TOTEM)) {
            return unavailable("missing_abilities");
        }
        if (banner == ResearchBanner.ROCKETRY && !Loader.isModLoaded("advancedrocketry")) {
            return unavailable("missing_rocketry");
        }

        Set<String> usedIds = new HashSet<>();
        Tier[] tiers = new Tier[Rank.ALL.length];
        for (Rank rank : Rank.ALL) {
            List<Entry> entries = new ArrayList<>();
            List<EntrySpec> configured = spec.tiers.getOrDefault(rank.name(), Collections.emptyList());
            if (configured.size() > MAX_CONFIG_ENTRIES) {
                throw new IllegalArgumentException("Too many entries for rank " + rank);
            }
            for (EntrySpec reward : configured) {
                if (reward.id == null || reward.id.isEmpty() || !usedIds.add(reward.id)) {
                    throw new IllegalArgumentException("Missing or duplicate reward ID");
                }
                Entry entry = resolve(banner, reward, catalog);
                if (entry != null) {
                    entries.add(entry);
                }
            }
            if (spec.includeRegistry) {
                entries.addAll(catalog.entries(banner, rank));
            }
            if (entries.isEmpty()) {
                return new Pool(spec.coins, odds, null, "empty_pool");
            }
            tiers[rank.ordinal()] = new Tier(entries);
        }
        return new Pool(spec.coins, odds, tiers, "");
    }

    private static Pool unavailable(String reason) {
        return new Pool(0, new ResearchOdds(50, 1395, 60, 10), null, reason);
    }

    private static Entry resolve(ResearchBanner banner, EntrySpec reward, ResearchCatalog catalog) {
        if (reward.items == null || reward.items.isEmpty() || reward.items.size() > ResearchRewards.MAX_BUNDLE) {
            throw new IllegalArgumentException("Invalid bundle for " + reward.id);
        }
        List<StackReward> stacks = new ArrayList<>(reward.items.size());
        for (StackSpec spec : reward.items) {
            ResourceLocation id = registryId(spec.item);
            if (catalog.isExcluded(id)) {
                return null;
            }
            if (!ForgeRegistries.ITEMS.containsKey(id)) {
                if (spec.optional) {
                    return null;
                }
                throw new IllegalArgumentException("Unknown item " + id);
            }

            if (id.getResourceDomain().equals(UniversalCoins.MODID)
                    || id.equals(ResearchCatalog.ABILITY_TOTEM) || spec.meta < 0 || spec.meta >= 32767) {
                throw new IllegalArgumentException("Invalid configured reward " + id);
            }
            Item item = ForgeRegistries.ITEMS.getValue(id);
            ItemStack stack = new ItemStack(item, 1, spec.meta);
            if (stack.isEmpty() || !ResearchCatalog.safeStack(stack)
                    || (banner == ResearchBanner.WEAPONS && !ResearchCatalog.normalGear(stack))) {
                throw new IllegalArgumentException("Invalid reward stack " + id);
            }

            if (spec.name != null || !spec.enchantments.isEmpty()) {
                if (!banner.allowsEnhancedGear() || !stack.isItemStackDamageable()) {
                    throw new IllegalArgumentException("This banner or item does not support enhanced gear");
                }
                enhance(stack, spec);
            }
            stacks.add(new StackReward(stack, spec.min, spec.max == 0 ? spec.min : spec.max));
        }
        return new Entry(reward.id, reward.weight, stacks);
    }

    private static void enhance(ItemStack stack, StackSpec spec) {
        if (spec.name != null) {
            if (spec.name.length() > 80) {
                throw new IllegalArgumentException("Reward name is too long");
            }
            stack.setStackDisplayName(spec.name);
        }

        List<Enchantment> applied = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : spec.enchantments.entrySet()) {
            Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(registryId(entry.getKey()));
            int level = entry.getValue();
            if (enchantment == null || level < 1 || level > 20 || !enchantment.canApply(stack)
                    || applied.stream().anyMatch(previous -> !previous.isCompatibleWith(enchantment))) {
                throw new IllegalArgumentException("Invalid enchantment " + entry.getKey());
            }
            stack.addEnchantment(enchantment, level);
            applied.add(enchantment);
        }
    }

    private static ResourceLocation registryId(String id) {
        if (id == null || !id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
            throw new IllegalArgumentException("Expected a namespaced registry ID");
        }
        return new ResourceLocation(id);
    }

    private static final class ConfigFile {
        int historyLimit = MAX_HISTORY;
        Set<String> excludedItems = Collections.emptySet();
        Map<String, BannerSpec> banners;
    }

    private static final class BannerSpec {
        boolean enabled = true;
        boolean includeRegistry;
        int coins;
        int sRate;
        int aRate;
        int sPity = 60;
        int aPity = 10;
        Map<String, List<EntrySpec>> tiers = Collections.emptyMap();
    }

    private static final class EntrySpec {
        String id;
        int weight = 1;
        List<StackSpec> items;
    }

    private static final class StackSpec {
        String item;
        int meta;
        int min = 1;
        int max;
        boolean optional;
        String name;
        Map<String, Integer> enchantments = Collections.emptyMap();
    }
}
