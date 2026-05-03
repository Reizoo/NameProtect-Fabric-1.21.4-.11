package ru.nameprotect;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NameProtectClient implements ClientModInitializer {
    public static final String MOD_ID = "nameprotect";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        ProtectConfig.load();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                ProtectCommand.register(dispatcher));

        LOGGER.info("[NameProtect] client loaded, {} rule(s)", ProtectConfig.all().size());
    }
}
