package universalcoins.research;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants.NBT;
import universalcoins.research.ResearchOdds.Rank;

final class ResearchPlayerData {
    private static final String DATA = "universalcoins:research";
    private final NBTTagCompound entityData;

    ResearchPlayerData(EntityPlayer player) {
        entityData = player.getEntityData();
    }

    ItemStack card() {
        return new ItemStack(read().getCompoundTag("card"));
    }

    void setCard(ItemStack card) {
        NBTTagCompound data = writeable();
        if (card.isEmpty()) {
            data.removeTag("card");
        } else {
            data.setTag("card", card.writeToNBT(new NBTTagCompound()));
        }
    }

    Progress progress(ResearchBanner banner, ResearchOdds odds) {
        NBTTagCompound pity = read().getCompoundTag(banner.progressKey());
        return new Progress(clampPity(pity.getInteger("sinceS"), odds.sPity),
                clampPity(pity.getInteger("sinceA"), odds.aPity));
    }

    long purchaseSeed(ResearchBanner banner, Random rng) {
        NBTTagCompound tag = read().getCompoundTag(banner.progressKey());
        return tag.hasKey("pendingSeed", NBT.TAG_LONG) ? tag.getLong("pendingSeed") : rng.nextLong();
    }

    void keepSeed(ResearchBanner banner, long seed) {
        NBTTagCompound data = writeable();
        NBTTagCompound tag = data.getCompoundTag(banner.progressKey());
        tag.setLong("pendingSeed", seed);
        data.setTag(banner.progressKey(), tag);
    }

    NBTTagList planHistory(List<Award> awards, int limit) {
        NBTTagList previous = read().getTagList("history", NBT.TAG_COMPOUND);
        NBTTagList history = new NBTTagList();
        for (int i = awards.size() - 1; i >= 0 && history.tagCount() < limit; i--) {
            history.appendTag(awards.get(i).toNBT());
        }
        for (int i = 0; i < previous.tagCount() && history.tagCount() < limit; i++) {
            history.appendTag(previous.getCompoundTagAt(i));
        }
        return history;
    }

    void record(ResearchBanner banner, Progress progress, NBTTagList history) {
        NBTTagCompound data = writeable();
        NBTTagCompound pity = new NBTTagCompound();
        pity.setInteger("sinceS", progress.sinceS);
        pity.setInteger("sinceA", progress.sinceA);
        data.setTag(banner.progressKey(), pity);
        data.setTag("history", history);
    }

    List<Award> history(int limit) {
        NBTTagList tags = read().getTagList("history", NBT.TAG_COMPOUND);
        List<Award> awards = new ArrayList<>();
        for (int i = 0; i < Math.min(tags.tagCount(), limit); i++) {
            Award award = Award.fromNBT(tags.getCompoundTagAt(i));
            if (award != null) {
                awards.add(award);
            }
        }
        return awards;
    }

    private NBTTagCompound read() {
        return entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG).getCompoundTag(DATA);
    }

    private NBTTagCompound writeable() {
        NBTTagCompound persisted = entityData.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        NBTTagCompound data = persisted.getCompoundTag(DATA);
        persisted.setTag(DATA, data);
        entityData.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        return data;
    }

    private static int clampPity(int pulls, int threshold) {
        return Math.max(0, Math.min(pulls, threshold - 1));
    }

    static final class Progress {
        int sinceS;
        int sinceA;

        Progress(int sinceS, int sinceA) {
            this.sinceS = sinceS;
            this.sinceA = sinceA;
        }

        void advance(Rank rank) {
            sinceS = rank == Rank.S ? 0 : sinceS + 1;
            sinceA = rank == Rank.B ? sinceA + 1 : 0;
        }
    }

    static final class Award {
        final ResearchBanner banner;
        final Rank rank;
        final List<ItemStack> items;
        final int cost;
        final long time;

        Award(ResearchBanner banner, Rank rank, List<ItemStack> items, int cost, long time) {
            this.banner = banner;
            this.rank = rank;
            this.items = Collections.unmodifiableList(new ArrayList<>(items));
            this.cost = cost;
            this.time = time;
        }

        NBTTagCompound toNBT() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("banner", banner.id);
            tag.setString("rank", rank.name());
            tag.setInteger("cost", cost);
            tag.setLong("time", time);
            NBTTagList stacks = new NBTTagList();
            for (ItemStack stack : items) {
                stacks.appendTag(stack.writeToNBT(new NBTTagCompound()));
            }
            tag.setTag("items", stacks);
            return tag;
        }

        static Award fromNBT(NBTTagCompound tag) {
            String id = tag.getString("banner");
            Rank rank;
            try {
                rank = Rank.valueOf(tag.getString("rank"));
            } catch (IllegalArgumentException invalid) {
                return null;
            }
            for (ResearchBanner banner : ResearchBanner.HISTORY) {
                if (banner.id.equals(id)) {
                    return new Award(banner, rank, readStacks(tag), tag.getInteger("cost"), tag.getLong("time"));
                }
            }
            return null;
        }

        private static List<ItemStack> readStacks(NBTTagCompound tag) {
            NBTTagList list = tag.getTagList("items", NBT.TAG_COMPOUND);
            List<ItemStack> stacks = new ArrayList<>();
            for (int i = 0; i < Math.min(ResearchRewards.MAX_BUNDLE, list.tagCount()); i++) {
                stacks.add(new ItemStack(list.getCompoundTagAt(i)));
            }
            return stacks;
        }
    }
}
