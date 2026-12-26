package za.co.neroland.neroarcade.item;

import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21.5 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.block.Block;

import za.co.neroland.neroarcade.registry.ModDataComponents;

/** A Champion's Cup as an item: its tooltip reads out the engraving. */
public class ChampionsCupItem extends ArcadeBlockItem {

    public ChampionsCupItem(Block block, Item.Properties properties, String tooltipKey) {
        super(block, properties, tooltipKey);
    }

    @Override
    //? if >=1.21.5 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
    //?} else {
    /*// Before 1.21.5 the tooltip is a mutable list instead of a consumer.
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> lines,
            TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        Consumer<Component> tooltip = lines::add;
    *///?}
        CupEngraving engraving = ModDataComponents.readCup(stack);
        if (!engraving.name().isEmpty()) {
            tooltip.accept(Component.translatable("neroarcade.cup.name", engraving.name()).withStyle(ChatFormatting.GOLD));
        }
        if (!engraving.game().isEmpty()) {
            tooltip.accept(Component.translatable("neroarcade.cup.game", engraving.game()).withStyle(ChatFormatting.GRAY));
        }
    }
}
