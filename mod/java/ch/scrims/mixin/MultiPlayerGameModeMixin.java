package ch.scrims.mixin;

import ch.scrims.MechanicsTraining;
import ch.scrims.Tracker;
import ch.scrims.core.Block;
import ch.scrims.core.Item;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {
	@Unique
	private Item mechanicstraining$used = Item.OTHER;
	@Unique
	private Block mechanicstraining$clicked = Block.OTHER;

	@Inject(method = "attack", at = @At("HEAD"))
	private void mechanicstraining$attack(Player player, Entity target, CallbackInfo info) {
		MechanicsTraining.tracker().attack(player, target);
	}

	@Inject(method = "useItem", at = @At("HEAD"))
	private void mechanicstraining$beforeUse(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> info) {
		mechanicstraining$used = Tracker.kind(player.getItemInHand(hand));
	}

	@Inject(method = "useItem", at = @At("RETURN"))
	private void mechanicstraining$afterUse(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> info) {
		if (info.getReturnValue().consumesAction()) {
			MechanicsTraining.tracker().useItem(mechanicstraining$used);
		}
	}

	@Inject(method = "useItemOn", at = @At("HEAD"))
	private void mechanicstraining$beforeUseOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> info) {
		mechanicstraining$used = Tracker.kind(player.getItemInHand(hand));
		mechanicstraining$clicked = MechanicsTraining.tracker().blockAt(hit.getBlockPos());
	}

	@Inject(method = "useItemOn", at = @At("RETURN"))
	private void mechanicstraining$afterUseOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> info) {
		if (info.getReturnValue().consumesAction()) {
			MechanicsTraining.tracker().useBlock(mechanicstraining$used, mechanicstraining$clicked);
		}
	}
}
