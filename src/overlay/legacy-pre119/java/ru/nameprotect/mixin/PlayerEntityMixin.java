package ru.nameprotect.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nameprotect.ProtectConfig;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void nameprotect$filterName(CallbackInfoReturnable<Text> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        String original = self.getGameProfile().getName();
        if (original == null) return;
        String filtered = ProtectConfig.filter(original);
        if (!filtered.equals(original)) {
            cir.setReturnValue(new LiteralText(filtered));
        }
    }
}
