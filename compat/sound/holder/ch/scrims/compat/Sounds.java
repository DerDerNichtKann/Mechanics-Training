package ch.scrims.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;

public final class Sounds {
	private Sounds() {
	}

	public static void success() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvents.EXPERIENCE_ORB_PICKUP), 1.4f, 0.5f));
	}
}
