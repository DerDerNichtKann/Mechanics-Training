package ch.scrims.mixin;

import ch.scrims.MechanicsTraining;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handleEntityEvent", at = @At("TAIL"))
	private void mechanicstraining$totem(ClientboundEntityEventPacket packet, CallbackInfo info) {
		Minecraft client = Minecraft.getInstance();
		if (packet.getEventId() == 35 && client.level != null) {
			MechanicsTraining.tracker().totemPopped(packet.getEntity(client.level));
		}
	}
}
