package ru.nameprotect.mixin;

import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.LiteralText;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.nameprotect.ProtectConfig;

@Mixin(Team.class)
public abstract class TeamMixin {

    @Inject(
            method = "decorateName(Lnet/minecraft/scoreboard/AbstractTeam;Lnet/minecraft/text/Text;)Lnet/minecraft/text/MutableText;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void nameprotect$filterDecorated(AbstractTeam team, Text name, CallbackInfoReturnable<MutableText> cir) {
        MutableText result = cir.getReturnValue();
        if (result == null) return;
        String raw = result.getString();
        if (raw == null || raw.isEmpty()) return;
        String filtered = ProtectConfig.filter(raw);
        if (!filtered.equals(raw)) {
            cir.setReturnValue(new LiteralText(filtered).setStyle(result.getStyle()));
        }
    }
}
