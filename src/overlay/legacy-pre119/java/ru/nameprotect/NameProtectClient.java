package ru.nameprotect;

import net.fabricmc.api.ClientModInitializer;

import java.util.logging.Logger;

public class NameProtectClient implements ClientModInitializer {
    public static final String MOD_ID = "nameprotect";
    public static final Logger LOGGER = Logger.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        ProtectConfig.load();
        ProtectCommand.register();
        LOGGER.info("[NameProtect] client loaded, " + ProtectConfig.all().size() + " rule(s)");
    }
}
