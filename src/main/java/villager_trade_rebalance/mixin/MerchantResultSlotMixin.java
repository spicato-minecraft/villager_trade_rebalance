package villager_trade_rebalance.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villager_trade_rebalance.cartographer.CartographerPurchase;
import villager_trade_rebalance.map.LocateDecision;

import java.util.Optional;

/**
 * Stamps a located map onto a normal click before payment is taken.
 * Shift-click is stamped earlier, in {@link MerchantMenuMixin}, because this method then
 * receives the empty remainder after the map has already moved.
 */
@Mixin(MerchantResultSlot.class)
public abstract class MerchantResultSlotMixin {

	@Shadow
	@Final
	private MerchantContainer slots;

	@Shadow
	@Final
	private Merchant merchant;

	@Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
	private void villager_trade_rebalance$stampTreasureMap(Player player, ItemStack delivered, CallbackInfo ci) {
		// Shift-click empties this stack while moving a copy into the inventory. Charging still
		// has to run; locking here is what exhausted the lane without taking payment.
		if (delivered == null || delivered.isEmpty()) {
			return;
		}
		MerchantOffer stored = slots.getActiveOffer();
		Optional<LocateDecision> decision = CartographerPurchase.stampLane(player, merchant, stored, delivered);
		if (decision.isEmpty() || decision.get() != LocateDecision.ABORT_AND_LOCK) {
			return;
		}
		delivered.setCount(0);
		stored.setToOutOfStock();
		ci.cancel();
	}
}
