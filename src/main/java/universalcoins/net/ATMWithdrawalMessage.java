package universalcoins.net;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import universalcoins.tileentity.TileATM;
import universalcoins.tileentity.TileProtected;

public class ATMWithdrawalMessage implements IMessage, IMessageHandler<ATMWithdrawalMessage, IMessage> {
	private int x, y, z, withdrawalAmount;

	public ATMWithdrawalMessage() {
	}

	public ATMWithdrawalMessage(int x, int y, int z, int withdrawalAmount) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.withdrawalAmount = withdrawalAmount;
	}

	@Override
	public void toBytes(ByteBuf buf) {
		buf.writeInt(x);
		buf.writeInt(y);
		buf.writeInt(z);
		buf.writeInt(withdrawalAmount);
	}

	@Override
	public void fromBytes(ByteBuf buf) {
		this.x = buf.readInt();
		this.y = buf.readInt();
		this.z = buf.readInt();
		this.withdrawalAmount = buf.readInt();
	}

	@Override
	public IMessage onMessage(ATMWithdrawalMessage message, MessageContext context) {
		MachineMessages.onServer(context, player -> {
			TileProtected tile = MachineMessages.openMachine(player, message.x, message.y, message.z);
			if (tile instanceof TileATM) {
				((TileATM) tile).startCoinWithdrawal(message.withdrawalAmount);
			}
		});
		return null;
	}
}
