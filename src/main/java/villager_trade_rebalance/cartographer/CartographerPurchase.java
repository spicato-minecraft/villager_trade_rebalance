package villager_trade_rebalance.cartographer;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import villager_trade_rebalance.VillagerTradeRebalance;
import villager_trade_rebalance.map.LocateDecision;

import java.util.Optional;

/**
 * Purchase-time locate shared by the result-slot click and the shift-click move.
 */
public final class CartographerPurchase {

	private CartographerPurchase() {
	}

	/**
	 * Locates a lane map onto {@code delivered}. Empty when this take is not a server-side lane purchase.
	 */
	public static Optional<LocateDecision> stampLane(Player player, Merchant merchant, MerchantOffer stored, ItemStack delivered) {
		if (player == null || player.level().isClientSide() || !(player.level() instanceof ServerLevel level)) {
			return Optional.empty();
		}
		if (delivered == null || delivered.isEmpty()) {
			return Optional.empty();
		}
		if (VillagerTradeRebalance.CONFIG == null
				|| !VillagerTradeRebalance.CONFIG.enabled()
				|| !VillagerTradeRebalance.CONFIG.cartographerMaps().enabled()) {
			return Optional.empty();
		}
		if (!(merchant instanceof Villager villager)) {
			return Optional.empty();
		}
		if (stored == null || TreasureMapLocator.laneOf(stored).isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(TreasureMapLocator.stampDelivered(level, villager, stored, delivered));
	}
}
