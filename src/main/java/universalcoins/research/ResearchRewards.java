package universalcoins.research;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import universalcoins.research.ResearchOdds.Rank;

final class ResearchRewards {
    static final int MAX_BUNDLE = 4;

    private ResearchRewards() {}

    static final class StackReward {
        private final ItemStack template;
        final int min;
        final int max;

        StackReward(ItemStack stack, int min, int max) {
            if (stack.isEmpty() || min < 1 || max < min || max > stack.getMaxStackSize()) {
                throw new IllegalArgumentException("Invalid reward quantity");
            }
            this.template = stack.copy();
            this.min = min;
            this.max = max;
        }

        ItemStack roll(Random random) {
            return stack(min + (min == max ? 0 : random.nextInt(max - min + 1)));
        }

        ItemStack preview() {
            return stack(max);
        }

        private ItemStack stack(int count) {
            ItemStack stack = template.copy();
            stack.setCount(count);
            return stack;
        }
    }

    static final class Entry {
        final String id;
        final int weight;
        final List<StackReward> items;

        Entry(String id, int weight, List<StackReward> items) {
            if (weight < 1 || weight > 10_000 || items.isEmpty() || items.size() > MAX_BUNDLE) {
                throw new IllegalArgumentException("Invalid weight or bundle");
            }
            this.id = id;
            this.weight = weight;
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
        }

        List<ItemStack> roll(Random random) {
            List<ItemStack> result = new ArrayList<>(items.size());
            for (StackReward item : items) {
                result.add(item.roll(random));
            }
            return result;
        }
    }

    static final class Tier {
        final List<Entry> entries;
        final int totalWeight;
        private final int[] cumulativeWeights;

        Tier(List<Entry> entries) {
            this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
            cumulativeWeights = new int[entries.size()];
            int total = 0;
            for (int i = 0; i < entries.size(); i++) {
                total = Math.addExact(total, entries.get(i).weight);
                cumulativeWeights[i] = total;
            }
            totalWeight = total;
        }

        Entry roll(Random random) {
            int ticket = random.nextInt(totalWeight) + 1;
            int match = Arrays.binarySearch(cumulativeWeights, ticket);
            return entries.get(match >= 0 ? match : -match - 1);
        }
    }

    static final class Pool {
        final int price;
        final ResearchOdds odds;
        final String unavailable;
        private final Tier[] tiers;

        Pool(int price, ResearchOdds odds, Tier[] tiers, String unavailable) {
            this.price = price;
            this.odds = odds;
            this.tiers = tiers;
            this.unavailable = unavailable;
        }

        Tier tier(Rank rank) {
            return tiers[rank.ordinal()];
        }

        boolean available() {
            return unavailable.isEmpty();
        }
    }
}
