package ch.scrims.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;

public final class Keys {
	private Keys() {
	}

	public static KeyMapping register(String name, int key) {
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("mechanicstraining", "main"));
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, key, category));
	}
}
