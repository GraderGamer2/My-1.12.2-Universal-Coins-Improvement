package universalcoins.net;

import java.util.function.Consumer;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import universalcoins.container.ContainerMachine;
import universalcoins.tileentity.TileProtected;

final class MachineMessages {
    private MachineMessages() {
    }

    static void onServer(MessageContext context, Consumer<EntityPlayerMP> action) {
        if (context.side == Side.SERVER) {
            EntityPlayerMP player = context.getServerHandler().player;
            if (player != null) {
                player.getServerWorld().addScheduledTask(() -> action.accept(player));
            }
        }
    }

    static TileProtected openMachine(EntityPlayerMP player, int x, int y, int z) {
        Container menu = player.openContainer;
        return menu instanceof ContainerMachine
                ? ((ContainerMachine<?>) menu).machineAt(player, new BlockPos(x, y, z)) : null;
    }
}
