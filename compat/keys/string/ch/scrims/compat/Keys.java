package ch.scrims.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

public final class Keys {
	private Keys() {
	}

	public static KeyMapping register(String name, int key) {
		return KeyBindingHelper.registerKeyBinding(
				new KeyMapping(name, InputConstants.Type.KEYSYM, key, "key.category.mechanicstraining.main"));
	}
}
