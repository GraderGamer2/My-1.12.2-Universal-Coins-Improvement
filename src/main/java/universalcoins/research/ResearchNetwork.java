package universalcoins.research;

import java.util.ArrayList;
import java.util.List;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import universalcoins.research.ResearchOdds.Rank;
import universalcoins.research.ResearchView.BannerInfo;
import universalcoins.research.ResearchView.Notice;
import universalcoins.research.ResearchView.Page;
import universalcoins.research.ResearchView.PageType;
import universalcoins.research.ResearchView.Row;
import universalcoins.research.ResearchView.StackPreview;

public final class ResearchNetwork {
    private ResearchNetwork() {}

    enum Action {
        HELLO, POOL, HISTORY, PULL;

        static final Action[] ALL = values();
    }

    public static void register(SimpleNetworkWrapper channel) {
        channel.registerMessage(RequestHandler.class, Request.class, 6, Side.SERVER);
        channel.registerMessage(UpdateHandler.class, Update.class, 7, Side.CLIENT);
    }

    public static final class Request implements IMessage {
        private static final int SIZE = 21;
        int windowId;
        long session;
        int sequence;
        Action action;
        ResearchBanner banner;
        int value;
        int page;
        boolean useCard;

        public Request() {}

        Request(int windowId, long session, int sequence, Action action, ResearchBanner banner,
                int value, int page, boolean useCard) {
            this.windowId = windowId;
            this.session = session;
            this.sequence = sequence;
            this.action = action;
            this.banner = banner;
            this.value = value;
            this.page = page;
            this.useCard = useCard;
        }

        @Override
        public void fromBytes(ByteBuf bytes) {
            if (bytes.readableBytes() != SIZE) {
                bytes.skipBytes(bytes.readableBytes());
                return;
            }
            windowId = bytes.readUnsignedByte();
            session = bytes.readLong();
            sequence = bytes.readInt();
            int kind = bytes.readUnsignedByte();
            int selected = bytes.readUnsignedByte();
            value = bytes.readUnsignedByte();
            page = bytes.readInt();
            useCard = bytes.readBoolean();
            if (kind < Action.ALL.length && selected < ResearchBanner.PLAYABLE.length) {
                action = Action.ALL[kind];
                banner = ResearchBanner.PLAYABLE[selected];
            }
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeByte(windowId).writeLong(session).writeInt(sequence);
            bytes.writeByte(action.ordinal()).writeByte(banner.ordinal()).writeByte(value);
            bytes.writeInt(page).writeBoolean(useCard);
        }
    }

    public static final class RequestHandler implements IMessageHandler<Request, IMessage> {
        @Override
        public IMessage onMessage(Request request, MessageContext context) {
            if (request.action != null) {
                EntityPlayerMP player = context.getServerHandler().player;
                player.getServerWorld().addScheduledTask(() -> {
                    Container container = player.openContainer;
                    if (container instanceof ResearchMenu && container.windowId == request.windowId) {
                        ((ResearchMenu) container).handle(request);
                    }
                });
            }
            return null;
        }
    }

    public static final class Update implements IMessage {
        int windowId;
        long session;
        int sequence;
        ResearchView view;
        Notice notice;
        Page page;

        public Update() {}

        Update(int windowId, long session, int sequence, ResearchView view, Notice notice, Page page) {
            this.windowId = windowId;
            this.session = session;
            this.sequence = sequence;
            this.view = view;
            this.notice = notice;
            this.page = page;
        }

        @Override
        public void toBytes(ByteBuf bytes) {
            bytes.writeByte(windowId).writeLong(session).writeInt(sequence).writeByte(notice.ordinal());
            bytes.writeLong(view.coins).writeLong(view.card).writeBoolean(view.hasCard);
            for (BannerInfo banner : view.banners) {
                bytes.writeInt(banner.price).writeShort(banner.odds.sRate).writeShort(banner.odds.aRate)
                        .writeShort(banner.odds.sPity).writeShort(banner.odds.aPity)
                        .writeShort(banner.sinceS).writeShort(banner.sinceA);
                ByteBufUtils.writeUTF8String(bytes, banner.unavailable);
            }
            bytes.writeBoolean(page != null);
            if (page != null) {
                bytes.writeByte(page.type.ordinal()).writeInt(page.page).writeInt(page.total).writeByte(page.rows.size());
                for (Row row : page.rows) {
                    writeRow(bytes, row);
                }
            }
        }

        @Override
        public void fromBytes(ByteBuf bytes) {
            windowId = bytes.readUnsignedByte();
            session = bytes.readLong();
            sequence = bytes.readInt();
            notice = Notice.values()[bytes.readUnsignedByte()];
            long coins = bytes.readLong();
            long card = bytes.readLong();
            boolean hasCard = bytes.readBoolean();
            BannerInfo[] banners = new BannerInfo[ResearchBanner.PLAYABLE.length];
            for (int i = 0; i < banners.length; i++) {
                int price = bytes.readInt();
                ResearchOdds odds = new ResearchOdds(bytes.readUnsignedShort(), bytes.readUnsignedShort(),
                        bytes.readUnsignedShort(), bytes.readUnsignedShort());
                int sinceS = bytes.readUnsignedShort();
                int sinceA = bytes.readUnsignedShort();
                banners[i] = new BannerInfo(price, odds, sinceS, sinceA, ByteBufUtils.readUTF8String(bytes));
            }
            view = new ResearchView(coins, card, hasCard, banners);
            if (bytes.readBoolean()) {
                PageType type = PageType.values()[bytes.readUnsignedByte()];
                int index = bytes.readInt();
                int total = bytes.readInt();
                int count = bytes.readUnsignedByte();
                if (count > ResearchView.PAGE_SIZE) {
                    throw new IllegalArgumentException("Oversized research page");
                }
                List<Row> rows = new ArrayList<>(count);
                for (int i = 0; i < count; i++) {
                    rows.add(readRow(bytes));
                }
                page = new Page(type, index, total, rows);
            }
        }

        private static void writeRow(ByteBuf bytes, Row row) {
            bytes.writeByte(row.banner.ordinal()).writeByte(row.rank.ordinal());
            bytes.writeInt(row.weight).writeInt(row.totalWeight).writeInt(row.cost).writeLong(row.time);
            bytes.writeByte(row.items.size());
            for (StackPreview item : row.items) {
                ByteBufUtils.writeItemStack(bytes, item.stack);
                bytes.writeByte(item.min);
            }
        }

        private static Row readRow(ByteBuf bytes) {
            ResearchBanner banner = ResearchBanner.HISTORY[bytes.readUnsignedByte()];
            Rank rank = Rank.ALL[bytes.readUnsignedByte()];
            int weight = bytes.readInt();
            int totalWeight = bytes.readInt();
            int cost = bytes.readInt();
            long time = bytes.readLong();
            int count = bytes.readUnsignedByte();
            if (count > ResearchRewards.MAX_BUNDLE) {
                throw new IllegalArgumentException("Oversized research bundle");
            }
            List<StackPreview> items = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ItemStack stack = ByteBufUtils.readItemStack(bytes);
                items.add(new StackPreview(stack, bytes.readUnsignedByte()));
            }
            return new Row(banner, rank, items, weight, totalWeight, cost, time);
        }
    }

    public static final class UpdateHandler implements IMessageHandler<Update, IMessage> {
        @Override
        public IMessage onMessage(Update update, MessageContext context) {
            FMLCommonHandler.instance().getWorldThread(context.netHandler)
                    .addScheduledTask(() -> ResearchScreen.receive(update));
            return null;
        }
    }
}
