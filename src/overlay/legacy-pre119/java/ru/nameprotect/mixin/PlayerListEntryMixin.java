package ru.nameprotect.mixin;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nameprotect.ProtectConfig;

@Mixin(PlayerListEntry.class)
public abstract class PlayerListEntryMixin {

    @Shadow @Final private GameProfile profile;

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void nameprotect$filterTab(CallbackInfoReturnable<Text> cir) {
        Text current = cir.getReturnValue();
        String source = current != null ? current.getString() : (profile != null ? profile.getName() : null);
        if (source == null) return;
        String filtered = ProtectConfig.filter(source);
        if (!filtered.equals(source)) {
            cir.setReturnValue(new LiteralText(filtered));
        }
    }
}
