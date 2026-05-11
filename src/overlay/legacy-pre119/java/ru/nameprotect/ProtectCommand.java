package ru.nameprotect;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v1.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v1.FabricClientCommandSource;
import net.minecraft.text.LiteralText;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.fabricmc.fabric.api.client.command.v1.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v1.ClientCommandManager.literal;

public final class ProtectCommand {
    private ProtectCommand() {}

    public static void register() {
        ClientCommandManager.DISPATCHER.register(literal("nameprotect")
                .then(literal("set")
                        .then(argument("word", StringArgumentType.word())
                                .then(argument("replacement", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String w = StringArgumentType.getString(ctx, "word");
                                            String r = StringArgumentType.getString(ctx, "replacement");
                                            ProtectConfig.set(w, r);
                                            ctx.getSource().sendFeedback(
                                                    new LiteralText("§a[NameProtect] §f'" + w + "' §7→ §f'" + r + "'"));
                                            return 1;
                                        }))))
                .then(literal("remove")
                        .then(argument("word", StringArgumentType.word())
                                .executes(ctx -> {
                                    String w = StringArgumentType.getString(ctx, "word");
                                    boolean ok = ProtectConfig.remove(w);
                                    ctx.getSource().sendFeedback(new LiteralText(ok
                                            ? "§a[NameProtect] removed §f'" + w + "'"
                                            : "§c[NameProtect] rule not found: §f'" + w + "'"));
                                    return ok ? 1 : 0;
                                })))
                .then(literal("list")
                        .executes(ctx -> {
                            Map<String, String> all = ProtectConfig.all();
                            FabricClientCommandSource src = ctx.getSource();
                            if (all.isEmpty()) {
                                src.sendFeedback(new LiteralText("§e[NameProtect] empty"));
                                return 1;
                            }
                            src.sendFeedback(new LiteralText("§e[NameProtect] " + all.size() + " rule(s):"));
                            all.forEach((k, v) ->
                                    src.sendFeedback(new LiteralText("§7- §f" + k + " §8→ §f" + v)));
                            return all.size();
                        }))
                .then(literal("reload")
                        .executes(ctx -> {
                            ProtectConfig.load();
                            ctx.getSource().sendFeedback(
                                    new LiteralText("§a[NameProtect] reloaded (" + ProtectConfig.all().size() + " rules)"));
                            return 1;
                        }))
                .then(literal("clear")
                        .executes(ctx -> {
                            int n = ProtectConfig.all().size();
                            List<String> keys = new ArrayList<>(ProtectConfig.all().keySet());
                            for (String k : keys) ProtectConfig.remove(k);
                            ctx.getSource().sendFeedback(
                                    new LiteralText("§a[NameProtect] cleared " + n + " rule(s)"));
                            return 1;
                        })));
    }
}
