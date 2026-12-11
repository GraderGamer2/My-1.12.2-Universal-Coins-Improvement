package universalcoins.research;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import universalcoins.research.ResearchOdds.Rank;
import universalcoins.research.ResearchPlayerData.Award;
import universalcoins.research.ResearchPlayerData.Progress;
import universalcoins.research.ResearchRewards.Entry;
import universalcoins.research.ResearchRewards.Pool;
import universalcoins.research.ResearchRewards.StackReward;
import universalcoins.research.ResearchRewards.Tier;

final class ResearchView {
    static final int PAGE_SIZE = 10;

    enum Notice {
        NONE, AWARDED, UNAVAILABLE, INVALID_CARD, NO_FUNDS, NO_CHANGE_SPACE, NO_REWARD_SPACE, WAIT
    }

    enum PageType {
        POOL, HISTORY, RESULTS
    }

    final long coins;
    final long card;
    final boolean hasCard;
    final BannerInfo[] banners;

    ResearchView(long coins, long card, boolean hasCard, BannerInfo[] banners) {
        this.coins = coins;
        this.card = card;
        this.hasCard = hasCard;
        this.banners = banners;
    }

    static final class BannerInfo {
        final int price;
        final ResearchOdds odds;
        final int sinceS;
        final int sinceA;
        final String unavailable;

        BannerInfo(Pool pool, Progress progress) {
            this(pool.price, pool.odds, progress.sinceS, progress.sinceA, pool.unavailable);
        }

        BannerInfo(int price, ResearchOdds odds, int sinceS, int sinceA, String unavailable) {
            this.price = price;
            this.odds = odds;
            this.sinceS = sinceS;
            this.sinceA = sinceA;
            this.unavailable = unavailable;
        }
    }

    static final class Page {
        final PageType type;
        final int page;
        final int total;
        final List<Row> rows;

        Page(PageType type, int page, int total, List<Row> rows) {
            this.type = type;
            this.page = page;
            this.total = total;
            this.rows = rows;
        }

        static Page pool(ResearchBanner banner, Rank rank, Pool pool, int requested) {
            if (!pool.available()) {
                return new Page(PageType.POOL, 0, 0, Collections.emptyList());
            }
            Tier tier = pool.tier(rank);
            int page = clampPage(tier.entries.size(), requested);
            int from = page * PAGE_SIZE;
            int to = Math.min(from + PAGE_SIZE, tier.entries.size());
            List<Row> rows = new ArrayList<>(to - from);
            for (Entry entry : tier.entries.subList(from, to)) {
                List<StackPreview> stacks = new ArrayList<>(entry.items.size());
                for (StackReward item : entry.items) {
                    stacks.add(new StackPreview(item.preview(), item.min));
                }
                rows.add(new Row(banner, rank, stacks, entry.weight, tier.totalWeight, 0, 0));
            }
            return new Page(PageType.POOL, page, tier.entries.size(), rows);
        }

        static Page awards(PageType type, List<Award> awards, int requested) {
            int page = clampPage(awards.size(), requested);
            int from = page * PAGE_SIZE;
            int to = Math.min(from + PAGE_SIZE, awards.size());
            List<Row> rows = new ArrayList<>(to - from);
            for (Award award : awards.subList(from, to)) {
                List<StackPreview> stacks = new ArrayList<>(award.items.size());
                for (ItemStack item : award.items) {
                    stacks.add(new StackPreview(item, item.getCount()));
                }
                rows.add(new Row(award.banner, award.rank, stacks, 0, 0, award.cost, award.time));
            }
            return new Page(type, page, awards.size(), rows);
        }

        private static int clampPage(int entries, int requested) {
            return Math.max(0, Math.min(requested, (entries - 1) / PAGE_SIZE));
        }
    }

    static final class Row {
        final ResearchBanner banner;
        final Rank rank;
        final List<StackPreview> items;
        final int weight;
        final int totalWeight;
        final int cost;
        final long time;

        Row(ResearchBanner banner, Rank rank, List<StackPreview> items, int weight, int totalWeight,
                int cost, long time) {
            this.banner = banner;
            this.rank = rank;
            this.items = items;
            this.weight = weight;
            this.totalWeight = totalWeight;
            this.cost = cost;
            this.time = time;
        }
    }

    static final class StackPreview {
        final ItemStack stack;
        final int min;

        StackPreview(ItemStack stack, int min) {
            this.stack = stack;
            this.min = min;
        }
    }
}
