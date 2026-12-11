package universalcoins.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import universalcoins.tileentity.TileUCSign;

public class UCSignServerMessage implements IMessage, IMessageHandler<UCSignServerMessage, IMessage> {
    private static final int MAX_LINE_LENGTH = 180;
    private int x, y, z;
    private final String[] lines = new String[4];

    public UCSignServerMessage() {
    }

    public UCSignServerMessage(int x, int y, int z, ITextComponent[] text) {
        this.x = x;
        this.y = y;
        this.z = z;
        for (int line = 0; line < lines.length; line++) {
            lines[line] = text[line].getUnformattedText();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        for (String line : lines) {
            ByteBufUtils.writeUTF8String(buf, line);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        for (int line = 0; line < lines.length; line++) {
            lines[line] = ByteBufUtils.readUTF8String(buf);
        }
    }

    @Override
    public IMessage onMessage(UCSignServerMessage message, MessageContext context) {
        MachineMessages.onServer(context, player -> {
            BlockPos pos = new BlockPos(message.x, message.y, message.z);
            if (player.getDistanceSqToCenter(pos) > 64 || !player.world.isBlockLoaded(pos)) {
                return;
            }
            TileEntity tile = player.world.getTileEntity(pos);
            if (!(tile instanceof TileUCSign) || !player.getName().equals(((TileUCSign) tile).blockOwner)) {
                return;
            }
            for (String line : message.lines) {
                if (line.length() > MAX_LINE_LENGTH) {
                    return;
                }
            }
            TileUCSign sign = (TileUCSign) tile;
            for (int line = 0; line < message.lines.length; line++) {
                sign.signText[line] = new TextComponentString(message.lines[line]);
            }
            sign.updateSign();
            sign.markDirty();
        });
        return null;
    }
}
