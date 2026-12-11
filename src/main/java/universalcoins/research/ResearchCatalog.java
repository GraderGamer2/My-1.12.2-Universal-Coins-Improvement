package universalcoins.research;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemFishingRod;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import universalcoins.UniversalCoins;
import universalcoins.research.ResearchOdds.Rank;
import universalcoins.research.ResearchRewards.Entry;
import universalcoins.research.ResearchRewards.StackReward;

final class ResearchCatalog {
    static final ResourceLocation ABILITY_TOTEM = new ResourceLocation("everlastingabilities", "ability_totem");
    private static final int MAX_VARIANTS_PER_ITEM = 256;

    private final Map<Rank, List<Entry>> gear = emptyTiers();
    private final Map<Rank, List<Entry>> misc = emptyTiers();
    private final Map<Rank, List<Entry>> abilities = emptyTiers();
    private final Set<String> excluded;

    ResearchCatalog(Set<String> excluded, boolean includeGear, boolean includeMisc, boolean includeAbilities) {
        this.excluded = new HashSet<>(excluded);
        if (includeAbilities && !isExcluded(ABILITY_TOTEM)) {
            addTotems();
        }
        if (!includeGear && !includeMisc) {
            return;
        }
        List<Item> items = new ArrayList<>(ForgeRegistries.ITEMS.getValuesCollection());
        items.sort(Comparator.comparing(item -> item.getRegistryName().toString()));
        for (Item item : items) {
            ResourceLocation id = item.getRegistryName();
            String namespace = id.getResourceDomain();
            if (!namespace.equals("minecraft") && !namespace.equals(UniversalCoins.MODID)
                    && !id.equals(ABILITY_TOTEM) && !isExcluded(id) && !reserved(id)) {
                addInstalled(item, id, includeGear, includeMisc);
            }
        }
    }

    List<Entry> entries(ResearchBanner banner, Rank rank) {
        switch (banner) {
            case WEAPONS: return gear.get(rank);
            case ABILITIES: return abilities.get(rank);
            case MODDED: return misc.get(rank);
            default: return Collections.emptyList();
        }
    }

    boolean isExcluded(ResourceLocation id) {
        return excluded.contains(id.toString()) || excluded.contains(id.getResourceDomain() + ":*");
    }

    private static Map<Rank, List<Entry>> emptyTiers() {
        Map<Rank, List<Entry>> result = new EnumMap<>(Rank.class);
        for (Rank rank : Rank.ALL) {
            result.put(rank, new ArrayList<>());
        }
        return result;
    }

    private void addTotems() {
        Item item = ForgeRegistries.ITEMS.getValue(ABILITY_TOTEM);
        if (item == null) {
            return;
        }
        List<ItemStack> stacks = variants(item);
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty() || stack.getItem() != item) {
                continue;
            }
            try {
                Rank rank = rarityRank(stack);
                abilities.get(rank).add(entry(ABILITY_TOTEM, i, stack, 1));
            } catch (RuntimeException | LinkageError ignored) {
                // A totem without its native ability data cannot be delivered.
            }
        }
    }

    private void addInstalled(Item item, ResourceLocation id, boolean includeGear, boolean includeMisc) {
        List<ItemStack> stacks = variants(item);
        Set<NBTTagCompound> seen = new HashSet<>();
        for (int i = 0; i < Math.min(stacks.size(), MAX_VARIANTS_PER_ITEM); i++) {
            ItemStack stack = stacks.get(i);
            if (stack.isEmpty() || stack.getItem() != item) {
                continue;
            }
            try {
                if (!safeStack(stack) || !seen.add(stack.serializeNBT())) {
                    continue;
                }

                boolean equipment = isWeaponOrTool(stack);
                Rank rank = rarityRank(stack);
                if (includeGear && equipment && normalGear(stack)) {
                    Rank gearRank = stack.getMaxDamage() >= 1000 ? Rank.S
                            : stack.getMaxDamage() >= 180 || rank != Rank.B ? Rank.A : Rank.B;
                    gear.get(gearRank).add(entry(id, i, stack, 1));
                }
                if (includeMisc && (!(equipment || item instanceof ItemArmor) || stack.isItemStackDamageable())) {
                    int max = 1;
                    if (item instanceof ItemBlock) {
                        max = Math.min(8, stack.getMaxStackSize());
                    }
                    misc.get(rank).add(entry(id, i, stack, max));
                }
            } catch (RuntimeException | LinkageError ignored) {
                // A third-party variant can depend on a client-only API or invalid state.
            }
        }
    }

    private static Entry entry(ResourceLocation id, int variant, ItemStack stack, int max) {
        return new Entry(id + "/" + variant, 1, Collections.singletonList(new StackReward(stack, 1, max)));
    }

    private static List<ItemStack> variants(Item item) {
        NonNullList<ItemStack> stacks = NonNullList.create();
        try {
            item.getSubItems(CreativeTabs.SEARCH, stacks);
            return stacks;
        } catch (RuntimeException | LinkageError ignored) {
            return Collections.emptyList();
        }
    }

    private static Rank rarityRank(ItemStack stack) {
        int rarity = stack.getRarity().ordinal();
        return rarity >= 2 ? Rank.S : rarity == 1 ? Rank.A : Rank.B;
    }

    private static boolean isWeaponOrTool(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ItemSword || item instanceof ItemTool || item instanceof ItemBow
                || item instanceof ItemFishingRod || item instanceof ItemShears
                || !item.getToolClasses(stack).isEmpty()
                || item.getAttributeModifiers(EntityEquipmentSlot.MAINHAND, stack)
                        .containsKey(SharedMonsterAttributes.ATTACK_DAMAGE.getName());
    }

    static boolean normalGear(ItemStack stack) {
        return stack.isItemStackDamageable() && !stack.isItemDamaged()
                && !stack.isItemEnchanted() && !stack.hasDisplayName() && isWeaponOrTool(stack);
    }

    static boolean safeStack(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && (tag.getBoolean("Unbreakable") || tag.hasKey("BlockEntityTag")
                || tag.hasKey("EntityTag") || tag.hasKey("BlockEntityData"))) {
            return false;
        }
        return !reserved(stack.getItem().getRegistryName());
    }

    private static boolean reserved(ResourceLocation id) {
        String path = id.getResourcePath();
        return path.contains("creative") || path.contains("unbreakable") || path.contains("infinite")
                || path.contains("command_block") || path.equals("barrier") || path.equals("structure_block")
                || path.equals("structure_void") || path.equals("knowledge_book") || path.equals("debug_stick");
    }
}
