package villager_trade_rebalance.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villager_trade_rebalance.cartographer.CartographerPurchase;
import villager_trade_rebalance.cartographer.TreasureMapLocator;
import villager_trade_rebalance.map.LocateDecision;

import java.util.Optional;

/**
 * Shift-click copies the result slot before {@code onTake}, and that copy is what lands in the
 * inventory. Locate first so each purchased map is already stamped, then let vanilla charge the trade.
 */
@Mixin(MerchantMenu.class)
public abstract class MerchantMenuMixin {

	@Shadow
	@Final
	private Merchant trader;

	@Shadow
	@Final
	private MerchantContainer tradeContainer;

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void villager_trade_rebalance$stampBeforeShiftMove(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
		if (index != 2 || player == null || player.level().isClientSide()) {
			return;
		}
		ItemStack sitting = tradeContainer.getItem(2);
		MerchantOffer stored = tradeContainer.getActiveOffer();
		if (sitting.isEmpty() || stored == null || TreasureMapLocator.laneOf(stored).isEmpty()) {
			return;
		}
		// A located map will not stack. Without a free slot the move cannot finish, and stamping
		// now would burn a map id on a result the player never receives.
		if (player.getInventory().getFreeSlot() == -1) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		Optional<LocateDecision> decision = CartographerPurchase.stampLane(player, trader, stored, sitting);
		if (decision.isEmpty() || decision.get() != LocateDecision.ABORT_AND_LOCK) {
			return;
		}
		sitting.setCount(0);
		stored.setToOutOfStock();
		cir.setReturnValue(ItemStack.EMPTY);
	}
}
