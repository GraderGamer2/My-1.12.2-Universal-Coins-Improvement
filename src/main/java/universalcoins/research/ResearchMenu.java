package universalcoins.research;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import universalcoins.UniversalCoins;
import universalcoins.container.UCSlotCard;
import universalcoins.research.ResearchNetwork.Request;
import universalcoins.research.ResearchNetwork.Update;
import universalcoins.research.ResearchOdds.Rank;
import universalcoins.research.ResearchPayment.CoinResult;
import universalcoins.research.ResearchPlayerData.Award;
import universalcoins.research.ResearchPlayerData.Progress;
import universalcoins.research.ResearchRewards.Pool;
import universalcoins.research.ResearchView.BannerInfo;
import universalcoins.research.ResearchView.Notice;
import universalcoins.research.ResearchView.Page;
import universalcoins.research.ResearchView.PageType;
import universalcoins.util.UniversalAccounts;

public final class ResearchMenu extends Container {
    static final int CARD_X = 273;
    static final int CARD_Y = 67;
    private static final int CARD_SLOT = 0;

    private final EntityPlayer owner;
    private final World world;
    private final BlockPos pos;
    private final InventoryBasic cardSlot = new InventoryBasic("research.card", false, 1);
    private final ResearchPlayerData data;
    private final long session;
    private boolean connected;
    private int lastSequence;
    private long nextBalanceCheck;
    private long nextPurchase;
    private long sentCoins = -1;
    private long sentCard = -2;
    private boolean sentHasCard;

    public ResearchMenu(EntityPlayer player, World world, BlockPos pos) {
        this.owner = player;
        this.world = world;
        this.pos = pos;
        this.session = world.isRemote ? 0 : ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
        this.data = new ResearchPlayerData(player);
        if (!world.isRemote) {
            cardSlot.setInventorySlotContents(0, data.card());
            cardSlot.addInventoryChangeListener(inventory -> data.setCard(inventory.getStackInSlot(0)));
        }

        addSlotToContainer(new UCSlotCard(cardSlot, 0, CARD_X, CARD_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlotToContainer(new Slot(player.inventory, 9 + 9 * row + column, 69 + 18 * column, 162 + 18 * row));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlotToContainer(new Slot(player.inventory, column, 69 + 18 * column, 220));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return player == owner && player.world == world && world.isBlockLoaded(pos)
                && world.getBlockState(pos).getBlock() == UniversalCoins.Blocks.research_terminal
                && player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!connected || !canInteractWith(owner) || ResearchConfig.active() == null) {
            return;
        }
        long tick = world.getTotalWorldTime();
        if (tick < nextBalanceCheck) {
            return;
        }
        nextBalanceCheck = tick + 8;
        long coins = ResearchPayment.coinBalance(owner);
        long cardBalance = ResearchPayment.cardBalance(ResearchPayment.account(owner, card()));
        boolean hasCard = !card().isEmpty();
        if (coins != sentCoins || cardBalance != sentCard || hasCard != sentHasCard) {
            send(-1, Notice.NONE, null, coins, cardBalance, hasCard);
        }
    }

    void handle(Request request) {
        ResearchConfig config = ResearchConfig.active();
        if (config == null || !canInteractWith(owner)) {
            return;
        }
        if (request.action == ResearchNetwork.Action.HELLO && request.session == 0) {
            connected = true;
            send(lastSequence, Notice.NONE, pool(config, request.banner, Rank.S, 0));
            return;
        }
        if (!connected || request.session != session || request.sequence != lastSequence + 1
                || request.sequence <= 0 || request.action == ResearchNetwork.Action.HELLO) {
            return;
        }
        lastSequence = request.sequence;
        switch (request.action) {
            case POOL:
                if (request.value >= 0 && request.value < Rank.ALL.length) {
                    send(lastSequence, Notice.NONE, pool(config, request.banner, Rank.ALL[request.value], request.page));
                }
                break;
            case HISTORY:
                send(lastSequence, Notice.NONE, Page.awards(PageType.HISTORY,
                        data.history(config.historyLimit), request.page));
                break;
            case PULL:
                if (request.value == 1 || request.value == 10) {
                    purchase(config, request.banner, request.value, request.useCard);
                }
                break;
            default:
                break;
        }
    }

    private void purchase(ResearchConfig config, ResearchBanner banner, int count, boolean useCard) {
        Pool pool = config.pool(banner);
        if (!pool.available()) {
            fail(Notice.UNAVAILABLE);
            return;
        }
        long tick = world.getTotalWorldTime();
        if (tick < nextPurchase) {
            fail(Notice.WAIT);
            return;
        }
        nextPurchase = tick + 2;

        long cost = (long) pool.price * count;
        ResearchInventory inventory = new ResearchInventory(owner.inventory);
        String account = "";
        if (useCard) {
            account = ResearchPayment.account(owner, card());
            long balance = ResearchPayment.cardBalance(account);
            if (balance < 0 || balance < cost) {
                fail(balance < 0 ? Notice.INVALID_CARD : Notice.NO_FUNDS);
                return;
            }
        } else {
            CoinResult payment = ResearchPayment.planCoins(inventory, cost);
            if (payment != CoinResult.PAID) {
                fail(payment == CoinResult.INSUFFICIENT ? Notice.NO_FUNDS : Notice.NO_CHANGE_SPACE);
                return;
            }
        }

        long seed = data.purchaseSeed(banner, owner.getRNG());
        Random random = new Random(seed);
        Progress progress = data.progress(banner, pool.odds);
        List<Award> awards = new ArrayList<>(count);
        long time = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            Rank rank = pool.odds.roll(random.nextInt(ResearchOdds.SCALE), progress.sinceS, progress.sinceA);
            List<ItemStack> items = pool.tier(rank).roll(random).roll(random);
            for (ItemStack stack : items) {
                if (!inventory.insert(stack, stack.getCount())) {
                    // A free retry must face the same rolls, even after reopening the terminal.
                    data.keepSeed(banner, seed);
                    fail(Notice.NO_REWARD_SPACE);
                    return;
                }
            }
            progress.advance(rank);
            awards.add(new Award(banner, rank, items, pool.price, time));
        }
        NBTTagList history = data.planHistory(awards, config.historyLimit);
        if (useCard && !UniversalAccounts.getInstance().debitAccount(account, cost, false)) {
            fail(Notice.NO_FUNDS);
            return;
        }
        inventory.commit();
        data.record(banner, progress, history);
        detectAndSendChanges();
        send(lastSequence, Notice.AWARDED, Page.awards(PageType.RESULTS, awards, 0));
    }

    private void fail(Notice notice) {
        send(lastSequence, notice, null);
    }

    private void send(int sequence, Notice notice, Page page) {
        send(sequence, notice, page, ResearchPayment.coinBalance(owner),
                ResearchPayment.cardBalance(ResearchPayment.account(owner, card())), !card().isEmpty());
    }

    private void send(int sequence, Notice notice, Page page, long coins, long balance, boolean hasCard) {
        ResearchConfig config = ResearchConfig.active();
        BannerInfo[] banners = new BannerInfo[ResearchBanner.PLAYABLE.length];
        for (ResearchBanner banner : ResearchBanner.PLAYABLE) {
            Pool pool = config.pool(banner);
            banners[banner.ordinal()] = new BannerInfo(pool, data.progress(banner, pool.odds));
        }
        ResearchView view = new ResearchView(coins, balance, hasCard, banners);
        UniversalCoins.snw.sendTo(new Update(windowId, session, sequence, view, notice, page), (EntityPlayerMP) owner);
        sentCoins = coins;
        sentCard = balance;
        sentHasCard = hasCard;
    }

    private static Page pool(ResearchConfig config, ResearchBanner banner, Rank rank, int page) {
        return Page.pool(banner, rank, config.pool(banner), page);
    }

    private ItemStack card() {
        return cardSlot.getStackInSlot(0);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index < 0 || index >= inventorySlots.size()) {
            return ItemStack.EMPTY;
        }
        Slot slot = getSlot(index);
        ItemStack stack = slot.getStack();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack original = stack.copy();
        boolean moved = index == CARD_SLOT ? mergeItemStack(stack, 1, inventorySlots.size(), false)
                : ResearchPayment.isCard(stack) && mergeItemStack(stack, CARD_SLOT, CARD_SLOT + 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!world.isRemote && player == owner && player.isEntityAlive() && !card().isEmpty()) {
            ResearchInventory inventory = new ResearchInventory(player.inventory);
            if (inventory.insert(card(), card().getCount())) {
                cardSlot.setInventorySlotContents(0, ItemStack.EMPTY);
                inventory.commit();
            }
        }
    }
}
