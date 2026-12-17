package dev.choke.portalToggler.fabric.mixin;

import dev.choke.portalToggler.fabric.PortalHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Portal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Portal entry: called every tick an entity stands in a portal block. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "setAsInsidePortal", at = @At("HEAD"), cancellable = true)
    private void portaltoggler$checkPortalEntry(Portal portal, BlockPos pos, CallbackInfo ci) {
        if (!PortalHooks.allowPortal((Entity) (Object) this, portal)) {
            ci.cancel();
        }
    }
}
