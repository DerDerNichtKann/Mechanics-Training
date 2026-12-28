package ch.scrims;

import ch.scrims.core.Attempt;
import ch.scrims.core.Block;
import ch.scrims.core.Detector;
import ch.scrims.core.Hit;
import ch.scrims.core.Item;
import ch.scrims.core.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

public class Tracker {
	private final Settings settings;
	private final Detector detector;

	private long tick;
	private LocalPlayer player;
	private Item held = Item.OTHER;
	private int hurtTime;
	private boolean onGround;
	private boolean jumpDown;
	private boolean forwardDown;
	private boolean backDown;
	private boolean gliding;
	private boolean wearingElytra;
	private boolean offhandTotem;

	public Tracker(Settings settings, Consumer<Attempt> sink) {
		this.settings = settings;
		this.detector = new Detector(sink, System::currentTimeMillis);
	}

	public void startTick() {
		tick++;
	}

	public void endTick(Minecraft client) {
		LocalPlayer current = client.player;
		if (current != player) {
			player = current;
			detector.reset();
			if (current != null) {
				remember(client, current);
			}
			return;
		}
		if (current == null || client.level == null || !settings.enabled) {
			return;
		}
		syncHeld(current);
		if (current.hurtTime > hurtTime) {
			detector.hurt(tick);
		}
		if (client.options.keyJump.isDown() && !jumpDown && onGround) {
			detector.jump(tick);
		}
		boolean forward = client.options.keyUp.isDown();
		if (forward != forwardDown) {
			detector.forward(tick, forward);
		}
		if (client.options.keyDown.isDown() && !backDown) {
			detector.backPressed(tick);
		}
		if (gliding && wearingElytra && !wearsElytra(current)) {
			detector.stoppedGlidingByArmorSwap(tick);
		}
		if (current.getOffhandItem().is(Items.TOTEM_OF_UNDYING) && !offhandTotem) {
			detector.offhandTotem(tick);
		}
		for (Player other : client.level.players()) {
			if (other != current && other.distanceToSqr(current) < 64) {
				detector.blocking(tick, other.getId(), other.isBlocking());
			}
		}
		detector.endTick(tick);
		remember(client, current);
	}

	private void remember(Minecraft client, LocalPlayer current) {
		held = kind(current.getMainHandItem());
		hurtTime = current.hurtTime;
		onGround = current.onGround();
		jumpDown = client.options.keyJump.isDown();
		forwardDown = client.options.keyUp.isDown();
		backDown = client.options.keyDown.isDown();
		gliding = current.isFallFlying();
		wearingElytra = wearsElytra(current);
		offhandTotem = current.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
	}

	private void syncHeld(LocalPlayer current) {
		Item now = kind(current.getMainHandItem());
		if (now != held) {
			detector.swap(tick, held, now);
			held = now;
		}
	}

	public void attack(Player attacker, Entity target) {
		if (attacker != player || !settings.enabled) {
			return;
		}
		syncHeld(player);
		LivingEntity living = target instanceof LivingEntity entity ? entity : null;
		detector.attack(tick, new Hit(
				target.getId(),
				held,
				living != null,
				target instanceof EndCrystal,
				living != null && living.isBlocking(),
				player.fallDistance,
				player.getAttackStrengthScale(0.5f),
				player.isSprinting(),
				hasMace(player)));
	}

	public void useItem(Item item) {
		if (settings.enabled) {
			detector.useItem(tick, item);
		}
	}

	public void useBlock(Item item, Block block) {
		if (settings.enabled) {
			detector.useBlock(tick, item, block);
		}
	}

	public void totemPopped(Entity entity) {
		if (entity == player && settings.enabled) {
			offhandTotem = false;
			detector.totemPopped(tick);
		}
	}

	public Block blockAt(BlockPos position) {
		if (player == null) {
			return Block.OTHER;
		}
		BlockState state = player.level().getBlockState(position);
		if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.BEDROCK)) {
			return Block.CRYSTAL_BASE;
		}
		return state.is(Blocks.RESPAWN_ANCHOR) ? Block.ANCHOR : Block.OTHER;
	}

	private static boolean wearsElytra(LocalPlayer current) {
		return current.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
	}

	private static boolean hasMace(LocalPlayer current) {
		for (int slot = 0; slot < 9; slot++) {
			if (current.getInventory().getItem(slot).is(Items.MACE)) {
				return true;
			}
		}
		return false;
	}

	public static Item kind(ItemStack stack) {
		if (stack.is(ItemTags.SWORDS)) {
			return Item.SWORD;
		}
		if (stack.is(ItemTags.AXES)) {
			return Item.AXE;
		}
		if (stack.is(Items.MACE)) {
			return Item.MACE;
		}
		if (stack.is(Items.WIND_CHARGE)) {
			return Item.WIND_CHARGE;
		}
		if (stack.is(Items.ENDER_PEARL)) {
			return Item.ENDER_PEARL;
		}
		if (stack.is(Items.END_CRYSTAL)) {
			return Item.END_CRYSTAL;
		}
		if (stack.is(Items.OBSIDIAN)) {
			return Item.OBSIDIAN;
		}
		if (stack.is(Items.RESPAWN_ANCHOR)) {
			return Item.RESPAWN_ANCHOR;
		}
		if (stack.is(Items.GLOWSTONE)) {
			return Item.GLOWSTONE;
		}
		if (stack.is(Items.WATER_BUCKET)) {
			return Item.WATER_BUCKET;
		}
		if (stack.is(Items.LAVA_BUCKET)) {
			return Item.LAVA_BUCKET;
		}
		if (stack.is(ItemTags.RAILS)) {
			return Item.RAIL;
		}
		if (stack.is(Items.TNT_MINECART)) {
			return Item.TNT_MINECART;
		}
		if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
			return Item.IGNITER;
		}
		if (stack.is(Items.CROSSBOW) && CrossbowItem.isCharged(stack)) {
			return Item.LOADED_CROSSBOW;
		}
		return stack.is(Items.BUCKET) ? Item.EMPTY_BUCKET : Item.OTHER;
	}
}
