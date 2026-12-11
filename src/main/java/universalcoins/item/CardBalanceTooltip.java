package universalcoins.item;

import java.lang.ref.WeakReference;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.INetHandler;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import universalcoins.UniversalCoins;
import universalcoins.net.CardBalanceMessage;

@SideOnly(Side.CLIENT)
public final class CardBalanceTooltip {
    private static final long REQUEST_INTERVAL = TimeUnit.SECONDS.toNanos(1);
    private static final long MAX_AGE = TimeUnit.SECONDS.toNanos(3);
    private static WeakReference<NetHandlerPlayClient> connection = new WeakReference<>(null);
    private static String account = "";
    private static String amount = "";
    private static boolean requested;
    private static long lastRequest;
    private static long received;

    private CardBalanceTooltip() {}

    static void append(String cardAccount, String owner, List<String> tooltip) {
        Minecraft client = Minecraft.getMinecraft();
        NetHandlerPlayClient current = client.getConnection();
        if (current == null || cardAccount.isEmpty()) {
            return;
        }
        useConnection(current);

        long now = System.nanoTime();
        if (!requested || now - lastRequest >= REQUEST_INTERVAL) {
            requested = true;
            lastRequest = now;
            UniversalCoins.snw.sendToServer(new CardBalanceMessage.Request());
        }
        boolean fresh = received != 0 && now - received <= MAX_AGE;
        if (fresh && account.equals(cardAccount) && !amount.isEmpty()) {
            tooltip.add(TextFormatting.GOLD + I18n.format("item.card.hover_balance", amount));
        } else if (client.player != null && owner.equals(client.player.getCachedUniqueIdString())) {
            String status = fresh ? "item.card.hover_unavailable" : "item.card.hover_loading";
            tooltip.add(TextFormatting.GRAY + I18n.format(status));
        }
    }

    public static void receive(INetHandler source, String playerAccount, long balance) {
        NetHandlerPlayClient current = Minecraft.getMinecraft().getConnection();
        if (current != source) {
            return;
        }
        useConnection(current);
        account = playerAccount;
        amount = balance < 0 ? "" : NumberFormat.getIntegerInstance(Locale.US).format(balance);
        received = System.nanoTime();
    }

    private static void useConnection(NetHandlerPlayClient current) {
        if (connection.get() != current) {
            connection = new WeakReference<>(current);
            account = "";
            amount = "";
            requested = false;
            received = 0;
        }
    }
}
