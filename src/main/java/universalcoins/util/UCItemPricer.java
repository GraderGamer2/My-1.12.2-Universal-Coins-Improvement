package universalcoins.util;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionType;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.FMLLog;
import net.minecraftforge.oredict.OreDictionary;
import universalcoins.UniversalCoins;

public final class UCItemPricer {
    private static final UCItemPricer INSTANCE = new UCItemPricer();

    private final UCPriceFiles files = new UCPriceFiles();
    private final Map<String, Integer> prices = new HashMap<>();
    private final Map<Item, Set<Integer>> variants = new HashMap<>();
    private List<VendorOffer> stock;

    private UCItemPricer() {
    }

    public static UCItemPricer getInstance() {
        return INSTANCE;
    }

    public void loadConfigs() {
        variants.clear();
        stock = null;
        if (files.exists()) {
            try {
                Map<String, Integer> loaded = files.load();
                prices.clear();
                prices.putAll(loaded);
            } catch (IOException error) {
                FMLLog.log.warn("Universal Coins could not read the price lists", error);
            }
            return;
        }

        prices.clear();
        addRegistryPrices();
        resetDefaults();
        priceCoins();
        priceCraftedItems();
        priceSmeltedItems();
        savePriceLists();
    }

    public void updatePriceLists() {
        variants.clear();
        stock = null;
        addRegistryPrices();
        priceCoins();
        priceCraftedItems();
        priceSmeltedItems();
        savePriceLists();
    }

    public boolean savePriceLists() {
        try {
            files.save(prices);
            return true;
        } catch (IOException error) {
            FMLLog.log.warn("Universal Coins could not save the price lists", error);
            return false;
        }
    }

    public boolean resetDefaults() {
        try {
            files.applyDefaults(prices);
            stock = null;
            return true;
        } catch (IOException error) {
            FMLLog.log.warn("Universal Coins could not load the bundled prices", error);
            return false;
        }
    }

    public int getItemPrice(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem().getRegistryName() == null) {
            return -1;
        }
        long price = prices.getOrDefault(priceKey(stack), -1);
        if (price == -1) {
            price = oreEquivalentPrice(stack);
        }

        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return (int) price;
        }

        String potion = getPotion(stack);
        if (!potion.isEmpty()) {
            int effectPrice = prices.getOrDefault(potion, -1);
            if (effectPrice < 0) {
                return -1;
            }
            price += effectPrice;
        }
        NBTTagList enchantments = tag.getTagList("StoredEnchantments", Constants.NBT.TAG_COMPOUND);
        if (enchantments.hasNoTags()) {
            enchantments = tag.getTagList("ench", Constants.NBT.TAG_COMPOUND);
        }
        for (int index = 0; index < enchantments.tagCount(); index++) {
            NBTTagCompound entry = enchantments.getCompoundTagAt(index);
            Enchantment enchantment = Enchantment.getEnchantmentByID(entry.getShort("id"));
            if (enchantment == null || enchantment.getRegistryName() == null || entry.getShort("lvl") <= 0) {
                return -1;
            }
            int enchantmentPrice = prices.getOrDefault(enchantment.getRegistryName() + "." + entry.getShort("lvl"), -1);
            if (enchantmentPrice < 0) {
                return -1;
            }
            price += enchantmentPrice;
        }
        return price >= -1 && price <= Integer.MAX_VALUE ? (int) price : -1;
    }

    private int oreEquivalentPrice(ItemStack stack) {
        int[] ids = OreDictionary.getOreIDs(stack);
        if (ids.length == 0) {
            return -1;
        }
        int price = -1;
        for (ItemStack equivalent : OreDictionary.getOres(OreDictionary.getOreName(ids[0]))) {
            int equivalentPrice = prices.getOrDefault(priceKey(equivalent), -1);
            if (equivalentPrice >= 0) {
                price = equivalentPrice;
            }
        }
        return price;
    }

    public boolean setItemPrice(ItemStack stack, int price) {
        if (stack == null || stack.isEmpty() || price <= 0 || hasEnchantment(stack) || hasPotion(stack)) {
            return false;
        }
        prices.put(priceKey(stack), price);
        stock = null;
        return true;
    }

    private static String priceKey(ItemStack stack) {
        return stack.getItem().getRegistryName() + "." + priceMetadata(stack);
    }

    private static int priceMetadata(ItemStack stack) {
        int damage = stack.getItemDamage();
        return stack.getItem().isDamageable() || damage == OreDictionary.WILDCARD_VALUE ? 0 : damage;
    }

    public boolean hasEnchantment(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && (tag.hasKey("ench", Constants.NBT.TAG_LIST) || tag.hasKey("StoredEnchantments"));
    }

    public boolean hasPotion(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasKey("Potion") && !tag.hasKey("CustomPotionEffects");
    }

    public String getPotion(ItemStack stack) {
        return hasPotion(stack) ? stack.getTagCompound().getString("Potion") : "";
    }

    private void addRegistryPrices() {
        for (Item item : Item.REGISTRY) {
            if (item == Items.AIR) {
                continue;
            }
            for (int meta : variants.computeIfAbsent(item, UCItemPricer::discoverVariants)) {
                ItemStack stack = new ItemStack(item, 1, meta);
                prices.computeIfAbsent(priceKey(stack), key -> {
                    int[] ids = OreDictionary.getOreIDs(stack);
                    return ids.length == 0 ? -1 : prices.getOrDefault("oredictionary:" + OreDictionary.getOreName(ids[0]), -1);
                });
            }
        }
        for (String ore : OreDictionary.getOreNames()) {
            int value = -1;
            for (ItemStack stack : OreDictionary.getOres(ore)) {
                int price = getItemPrice(stack);
                if (price > 0) {
                    value = price;
                }
            }
            prices.put("oredictionary:" + ore, value);
        }
        for (PotionType potion : PotionType.REGISTRY) {
            prices.putIfAbsent(potion.getRegistryName().toString(), -1);
        }
        for (Enchantment enchantment : Enchantment.REGISTRY) {
            for (int level = 1; level <= enchantment.getMaxLevel(); level++) {
                prices.putIfAbsent(enchantment.getRegistryName() + "." + level, -1);
            }
        }
    }

    private void priceCoins() {
        for (int tier = 0; tier < UniversalCoins.coinValues.length; tier++) {
            ItemStack coin = CoinUtils.stack(tier, 1);
            prices.put(priceKey(coin), UniversalCoins.coinValues[tier]);
        }
    }

    private void priceCraftedItems() {
        boolean changed;
        do {
            changed = false;
            for (IRecipe recipe : CraftingManager.REGISTRY) {
                ItemStack output = recipe.getRecipeOutput();
                if (output == null || output.isEmpty() || getItemPrice(output) != -1 || hasEnchantment(output) || hasPotion(output)) {
                    continue;
                }
                long totalCost = 0;
                for (Ingredient ingredient : recipe.getIngredients()) {
                    if (ingredient == Ingredient.EMPTY) {
                        continue;
                    }
                    int cost = ingredientCost(ingredient);
                    if (cost <= 0) {
                        totalCost = 0;
                        break;
                    }
                    totalCost += cost;
                }
                long unitCost = totalCost / output.getCount();
                if (unitCost > 0 && unitCost <= Integer.MAX_VALUE) {
                    changed |= setItemPrice(output, (int) unitCost);
                }
            }
        } while (changed);
    }

    private int ingredientCost(Ingredient ingredient) {
        for (ItemStack stack : ingredient.getMatchingStacks()) {
            int price = getItemPrice(stack);
            if (price > 0) {
                return price;
            }
        }
        return -1;
    }

    private void priceSmeltedItems() {
        FurnaceRecipes.instance().getSmeltingList().forEach((input, output) -> {
            int inputPrice = prices.getOrDefault(priceKey(input), -1);
            String outputKey = priceKey(output);
            if (inputPrice >= 0 && inputPrice <= Integer.MAX_VALUE - 2 && prices.getOrDefault(outputKey, -1) == -1) {
                prices.put(outputKey, inputPrice + 2);
            }
        });
    }

    private static Set<Integer> discoverVariants(Item item) {
        if (!item.getHasSubtypes()) {
            return Collections.singleton(0);
        }
        NonNullList<ItemStack> subItems = NonNullList.create();
        try {
            item.getSubItems(CreativeTabs.SEARCH, subItems);
        } catch (RuntimeException | LinkageError unavailable) {
            // Some optional mods only enumerate their creative stacks on the client.
        }
        Set<Integer> valid = new HashSet<>();
        for (ItemStack stack : subItems) {
            int meta = stack.getItemDamage();
            if (stack.getItem() == item && meta >= 0 && meta < OreDictionary.WILDCARD_VALUE) {
                valid.add(meta);
            }
        }
        return valid.isEmpty() ? Collections.singleton(0) : valid;
    }

    boolean isValidNpcStock(ItemStack stack) {
        return !stack.isEmpty() && variants.computeIfAbsent(stack.getItem(), UCItemPricer::discoverVariants)
                .contains(stack.getItemDamage());
    }

    public VendorOffer pickVendorOffer(Random random, Predicate<ItemStack> excluded) {
        if (stock == null) {
            stock = buildVendorStock();
        }
        if (stock.isEmpty()) {
            return null;
        }
        int min = UniversalCoins.shopMinPrice;
        int max = UniversalCoins.shopMaxPrice;
        int multiplier = max > min ? min + random.nextInt(max - min) : min;
        for (int attempt = 0; attempt < 8; attempt++) {
            VendorOffer candidate = stock.get(random.nextInt(stock.size()));
            int price = candidate.adjustedPrice(multiplier);
            if (price > 0 && !excluded.test(candidate.stack)) {
                return new VendorOffer(candidate.stack.copy(), price);
            }
        }
        VendorOffer chosen = null;
        int matches = 0;
        for (VendorOffer candidate : stock) {
            int price = candidate.adjustedPrice(multiplier);
            if (price > 0 && !excluded.test(candidate.stack) && random.nextInt(++matches) == 0) {
                chosen = candidate;
            }
        }
        return chosen == null ? null : new VendorOffer(chosen.stack.copy(), chosen.adjustedPrice(multiplier));
    }

    private List<VendorOffer> buildVendorStock() {
        List<VendorOffer> candidates = new ArrayList<>();
        prices.forEach((key, price) -> {
            if (price <= 0) {
                return;
            }
            ItemStack stack = stackFromKey(key);
            if (isValidNpcStock(stack)) {
                candidates.add(new VendorOffer(stack, price));
            }
        });
        return candidates;
    }

    private static ItemStack stackFromKey(String key) {
        int colon = key.indexOf(':');
        int separator = key.lastIndexOf('.');
        if (colon < 1 || separator <= colon + 1 || key.startsWith("oredictionary:")) {
            return ItemStack.EMPTY;
        }
        try {
            int meta = Integer.parseInt(key.substring(separator + 1));
            if (meta >= 0 && meta < OreDictionary.WILDCARD_VALUE) {
                ResourceLocation id = new ResourceLocation(key.substring(0, separator));
                Item item = Item.REGISTRY.getObject(id);
                if (item != null && item != Items.AIR && id.equals(item.getRegistryName())) {
                    return new ItemStack(item, 1, meta);
                }
            }
        } catch (IllegalArgumentException malformed) {
            // Only registry item IDs followed by a numeric metadata value describe stock.
        }
        return ItemStack.EMPTY;
    }

    public static final class VendorOffer {
        public final ItemStack stack;
        public final int price;

        private VendorOffer(ItemStack stack, int price) {
            this.stack = stack;
            this.price = price;
        }

        private int adjustedPrice(int percentage) {
            long adjusted = (long) price * percentage / 100;
            return adjusted > 0 && adjusted < Integer.MAX_VALUE ? (int) adjusted : -1;
        }
    }
}
