package villager_trade_rebalance.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import villager_trade_rebalance.cartographer.TreasureMapLocator;

/**
 * Shift-click buys every copy the payment can cover. Each copy is located, and a failed or
 * repeated take must not lock the lane without spending the emeralds.
 */
public class CartographerShiftClickGameTest {

	@GameTest(maxTicks = 200)
	public void shiftClickDoesNotLockLane(GameTestHelper context) {
		Villager villager = VillagerTradeRebalanceGameTestHelper.prepareCartographer(context, 2);
		VillagerTradeRebalanceGameTestHelper.updateTrades(villager);
		MerchantOffers offers = villager.getOffers();
		int laneIndex = -1;
		for (int i = 0; i < offers.size(); i++) {
			if (TreasureMapLocator.laneOf(offers.get(i)).orElse(-1) == 1) {
				laneIndex = i;
			}
		}
		if (laneIndex < 0) {
			throw VillagerTradeRebalanceGameTestHelper.fail("Missing lane-1 offer");
		}
		MerchantOffer lane = offers.get(laneIndex);

		Player player = context.makeMockServerPlayer(GameType.SURVIVAL);
		villager.setTradingPlayer(player);
		MerchantMenu menu = new MerchantMenu(0, player.getInventory(), villager);
		menu.setSelectionHint(laneIndex);
		menu.getSlot(0).set(new ItemStack(Items.EMERALD, lane.getItemCostA().count() * 2));
		menu.getSlot(1).set(new ItemStack(Items.COMPASS, 2));
		menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);

		int located = 0;
		int blank = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (!stack.is(Items.FILLED_MAP) || TreasureMapLocator.laneOf(stack).isEmpty()) {
				continue;
			}
			if (stack.has(DataComponents.MAP_ID)) {
				located++;
			} else {
				blank++;
			}
		}
		int delivered = located;
		int unlocated = blank;
		context.succeedWhen(() -> {
			if (unlocated != 0) {
				throw VillagerTradeRebalanceGameTestHelper.fail(
						"Shift-click put an unlocated map in the inventory");
			}
			if (lane.getResult().has(DataComponents.MAP_ID)) {
				throw VillagerTradeRebalanceGameTestHelper.fail("Shift-click baked map_id onto the stored offer");
			}
			if (delivered == 0) {
				throw VillagerTradeRebalanceGameTestHelper.fail(
						"Shift-click should deliver a located map, uses=" + lane.getUses()
								+ " outOfStock=" + lane.isOutOfStock());
			}
			if (lane.getUses() != delivered) {
				throw VillagerTradeRebalanceGameTestHelper.fail(
						"Expected " + delivered + " completed trades, uses=" + lane.getUses());
			}
			if (lane.isOutOfStock() && delivered < lane.getMaxUses()) {
				throw VillagerTradeRebalanceGameTestHelper.fail(
						"Lane locked after " + delivered + " shift-click purchases");
			}
		});
	}
}
