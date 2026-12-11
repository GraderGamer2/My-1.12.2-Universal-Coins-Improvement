package universalcoins.net;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import universalcoins.tileentity.TileVendor;
import universalcoins.tileentity.TileProtected;
import universalcoins.container.ContainerVendor;
import universalcoins.container.ContainerVendorWrench;

public class UCVendorServerMessage implements IMessage, IMessageHandler<UCVendorServerMessage, IMessage> {
	private int x, y, z, itemPrice;
	private String blockOwner;
	private boolean infinite;

	public UCVendorServerMessage() {
	}

	public UCVendorServerMessage(int x, int y, int z, int price, String blockOwner, boolean infinite) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.itemPrice = price;
		this.blockOwner = blockOwner;
		this.infinite = infinite;
	}

	@Override
	public void toBytes(ByteBuf buf) {
		buf.writeInt(x);
		buf.writeInt(y);
		buf.writeInt(z);
		buf.writeInt(itemPrice);
		ByteBufUtils.writeUTF8String(buf, blockOwner);
		buf.writeBoolean(infinite);
	}

	@Override
	public void fromBytes(ByteBuf buf) {
		this.x = buf.readInt();
		this.y = buf.readInt();
		this.z = buf.readInt();
		this.itemPrice = buf.readInt();
		this.blockOwner = ByteBufUtils.readUTF8String(buf);
		this.infinite = buf.readBoolean();
	}

	@Override
	public IMessage onMessage(UCVendorServerMessage message, MessageContext context) {
		MachineMessages.onServer(context, player -> {
			TileProtected tile = MachineMessages.openMachine(player, message.x, message.y, message.z);
			if (!(tile instanceof TileVendor) || message.itemPrice < 0) {
				return;
			}
			TileVendor vendor = (TileVendor) tile;
			if (player.openContainer instanceof ContainerVendorWrench && vendor.canUseWrench(player)) {
				if (message.blockOwner.length() > 100) {
					return;
				}
				vendor.blockOwner = message.blockOwner.isEmpty() ? "none" : message.blockOwner;
				vendor.infiniteMode = message.infinite;
			} else if (player.openContainer instanceof ContainerVendor && player.getName().equals(vendor.blockOwner)) {
				vendor.itemPrice = message.itemPrice;
			} else {
				return;
			}
			vendor.updateVendor();
			vendor.updateSigns();
			vendor.markDirty();
			vendor.updateTE();
		});
		return null;
	}
}
