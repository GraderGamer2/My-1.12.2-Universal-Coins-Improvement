package universalcoins.net;

import static org.junit.Assert.assertEquals;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import org.junit.Test;

public class CardBalanceMessageTest {
    @Test
    public void responseKeepsTheAccountAndFullLongBalance() {
        ByteBuf wire = Unpooled.buffer();
        try {
            new CardBalanceMessage("12345678", 9_342_090_015L).toBytes(wire);
            CardBalanceMessage received = new CardBalanceMessage();
            received.fromBytes(wire);

            wire.clear();
            received.toBytes(wire);
            assertEquals("12345678", ByteBufUtils.readUTF8String(wire));
            assertEquals(9_342_090_015L, wire.readLong());
            assertEquals(0, wire.readableBytes());
        } finally {
            wire.release();
        }
    }
}
