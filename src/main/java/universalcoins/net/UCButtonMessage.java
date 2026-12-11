package universalcoins.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import universalcoins.tileentity.TileATM;
import universalcoins.tileentity.TilePackager;
import universalcoins.tileentity.TilePowerReceiver;
import universalcoins.tileentity.TilePowerTransmitter;
import universalcoins.tileentity.TileSignal;
import universalcoins.tileentity.TileTradeStation;
import universalcoins.tileentity.TileVendor;
import universalcoins.tileentity.TileProtected;
import net.minecraft.inventory.Container;
import universalcoins.container.ContainerVendor;
import universalcoins.container.ContainerVendorBuy;
import universalcoins.container.ContainerVendorSell;
import universalcoins.gui.VendorBuyGUI;
import universalcoins.gui.VendorGUI;
import universalcoins.gui.VendorSellGUI;

public class UCButtonMessage implements IMessage, IMessageHandler<UCButtonMessage, IMessage> {
	private int x, y, z, buttonId;
	private boolean shiftPressed;

	public UCButtonMessage() {
	}

	public UCButtonMessage(int x, int y, int z, int button, boolean shift) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.buttonId = button;
		this.shiftPressed = shift;
	}

	@Override
	public void toBytes(ByteBuf buf) {
		buf.writeInt(x);
		buf.writeInt(y);
		buf.writeInt(z);
		buf.writeInt(buttonId);
		buf.writeBoolean(shiftPressed);
	}

	@Override
	public void fromBytes(ByteBuf buf) {
		this.x = buf.readInt();
		this.y = buf.readInt();
		this.z = buf.readInt();
		this.buttonId = buf.readInt();
		this.shiftPressed = buf.readBoolean();
	}

	@Override
	public IMessage onMessage(UCButtonMessage message, MessageContext context) {
		MachineMessages.onServer(context, player -> {
			TileProtected tile = MachineMessages.openMachine(player, message.x, message.y, message.z);
			int button = message.buttonId;
			boolean shift = message.shiftPressed;
			if (tile instanceof TileTradeStation) {
				((TileTradeStation) tile).onButtonPressed(button, shift);
			} else if (tile instanceof TileATM) {
				((TileATM) tile).onButtonPressed(button);
			} else if (tile instanceof TileSignal) {
				((TileSignal) tile).onButtonPressed(button, shift);
			} else if (tile instanceof TilePackager) {
				((TilePackager) tile).onButtonPressed(button, shift);
			} else if (tile instanceof TileVendor && canUseVendorButton(player, (TileVendor) tile, button)) {
				((TileVendor) tile).onButtonPressed(button, shift);
			} else if (tile instanceof TilePowerReceiver) {
				((TilePowerReceiver) tile).onButtonPressed(button, shift);
			} else if (tile instanceof TilePowerTransmitter) {
				((TilePowerTransmitter) tile).onButtonPressed(button, shift);
			}
		});
		return null;
	}

	private static boolean canUseVendorButton(EntityPlayerMP player, TileVendor vendor, int button) {
		Container menu = player.openContainer;
		if (menu instanceof ContainerVendor) {
			return player.getName().equals(vendor.blockOwner)
					&& (button == VendorGUI.idModeButton
						|| button >= VendorGUI.idIronCoinBtn && button <= VendorGUI.idtcpButton);
		}
		boolean coinButton = button >= VendorBuyGUI.idIronCoinBtn && button <= VendorBuyGUI.idObsidianCoinBtn;
		return vendor.sellMode && menu instanceof ContainerVendorSell && (coinButton || button == VendorSellGUI.idBuyButton)
				|| !vendor.sellMode && menu instanceof ContainerVendorBuy && (coinButton || button == VendorBuyGUI.idSellButton);
	}
}
