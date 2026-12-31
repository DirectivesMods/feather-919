package net.minecraft.realms;

import java.lang.reflect.Constructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class RealmsBridge extends RealmsScreen {
    private static final Logger LOGGER = LogManager.getLogger();
    private Screen parent;

    public void createMainMenuScreen(Screen parent) {
        this.parent = parent;

        try {
            Class<?> class_ = Class.forName("com.mojang.realmsclient.RealmsMainScreen");
            Constructor<?> constructor = class_.getDeclaredConstructor(RealmsScreen.class);
            constructor.setAccessible(true);
            Object object = constructor.newInstance(this);
            Minecraft.getInstance().openScreen(((RealmsScreen)object).getWrapped());
        } catch (Exception exception) {
            LOGGER.error("Realms module missing", exception);
        }
    }

    public RealmsScreenProxy createNotificationsScreen(Screen parent) {
        try {
            this.parent = parent;
            Class<?> class_ = Class.forName("com.mojang.realmsclient.gui.screens.RealmsNotificationsScreen");
            Constructor<?> constructor = class_.getDeclaredConstructor(RealmsScreen.class);
            constructor.setAccessible(true);
            Object object = constructor.newInstance(this);
            return ((RealmsScreen)object).getWrapped();
        } catch (Exception exception) {
            LOGGER.error("Realms module missing", exception);
            return null;
        }
    }

    @Override
    public void init() {
        Minecraft.getInstance().openScreen(this.parent);
    }
}
