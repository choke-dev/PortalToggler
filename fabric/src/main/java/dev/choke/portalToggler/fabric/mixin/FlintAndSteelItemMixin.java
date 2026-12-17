package dev.choke.portalToggler.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.choke.portalToggler.fabric.Igniter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;

/** Records the player lighting a fire, for nether portal creation checks. */
@Mixin(FlintAndSteelItem.class)
public abstract class FlintAndSteelItemMixin {
    @WrapMethod(method = "useOn")
    private InteractionResult portaltoggler$trackIgniter(UseOnContext context, Operation<InteractionResult> original) {
        return Igniter.with(context.getPlayer(), () -> original.call(context));
    }
}
