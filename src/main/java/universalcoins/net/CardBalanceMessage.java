package universalcoins.net;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import universalcoins.UniversalCoins;
import universalcoins.item.CardBalanceTooltip;
import universalcoins.util.UniversalAccounts;

public final class CardBalanceMessage implements IMessage {
    private String account;
    private long balance;

    public CardBalanceMessage() {}

    CardBalanceMessage(String account, long balance) {
        this.account = account;
        this.balance = balance;
    }

    public static void register(SimpleNetworkWrapper channel) {
        channel.registerMessage(RequestHandler.class, Request.class, 8, Side.SERVER);
        channel.registerMessage(ResponseHandler.class, CardBalanceMessage.class, 9, Side.CLIENT);
    }

    @Override
    public void fromBytes(ByteBuf bytes) {
        account = ByteBufUtils.readUTF8String(bytes);
        balance = bytes.readLong();
    }

    @Override
    public void toBytes(ByteBuf bytes) {
        ByteBufUtils.writeUTF8String(bytes, account);
        bytes.writeLong(balance);
    }

    public static final class Request implements IMessage {
        @Override
        public void fromBytes(ByteBuf bytes) {}

        @Override
        public void toBytes(ByteBuf bytes) {}
    }

    public static final class RequestHandler implements IMessageHandler<Request, IMessage> {
        private static final long MIN_INTERVAL = TimeUnit.MILLISECONDS.toNanos(500);
        private final Map<EntityPlayerMP, Long> lastRequest = new WeakHashMap<>();

        @Override
        public IMessage onMessage(Request request, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> sendOwnBalance(player));
            return null;
        }

        private void sendOwnBalance(EntityPlayerMP player) {
            long now = System.nanoTime();
            Long last = lastRequest.get(player);
            if (last != null && now - last < MIN_INTERVAL) {
                return;
            }
            lastRequest.put(player, now);

            UniversalAccounts accounts = UniversalAccounts.getInstance();
            String account = accounts.getPlayerAccount(player.getPersistentID().toString());
            long balance = account.isEmpty() ? -1 : accounts.getAccountBalance(account);
            UniversalCoins.snw.sendTo(new CardBalanceMessage(account, balance), player);
        }
    }

    public static final class ResponseHandler implements IMessageHandler<CardBalanceMessage, IMessage> {
        @Override
        public IMessage onMessage(CardBalanceMessage message, MessageContext context) {
            FMLCommonHandler.instance().getWorldThread(context.netHandler)
                    .addScheduledTask(() -> CardBalanceTooltip.receive(context.netHandler, message.account, message.balance));
            return null;
        }
    }
}
