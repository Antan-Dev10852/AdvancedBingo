package antan.advancedbingo.client;

import antan.advancedbingo.client.gui.BingoButton;
import antan.advancedbingo.client.gui.BingoHud;
import antan.advancedbingo.client.gui.BingoScreen;
import antan.advancedbingo.client.gui.CardScreen;
import antan.advancedbingo.client.gui.ChallengeScreen;
import antan.advancedbingo.client.gui.MenuScreen;
import antan.advancedbingo.config.BingoConfigs;
import antan.advancedbingo.network.ActionPayload;
import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

public final class ClientInterface {
    private ClientInterface() {
    }

    public static void init() {
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> BingoHud.render(graphics));
        ClientGuiEvent.INIT_POST.register((screen, access) -> {
            if (screen instanceof InventoryScreen) {
                access.addRenderableWidget(new BingoButton(4, 4, 72, Component.translatable("screen.advancedbingo.card"), () -> open(new CardScreen())));
                access.addRenderableWidget(new BingoButton(4, 28, 72, Component.translatable("screen.advancedbingo.menu"), () -> open(new MenuScreen())));
            }
        });
        ClientTickEvent.CLIENT_POST.register(ClientInterface::handleKeys);
    }

    private static void open(Screen screen) {
        BingoScreen.send(ActionPayload.Action.REQUEST_SYNC, "", 0);
        Minecraft.getInstance().setScreen(screen);
    }

    private static void handleKeys(Minecraft minecraft) {
        if (minecraft.player == null) {
            return;
        }
        while (BingoKeyMappings.OPEN_CARD.consumeClick()) {
            open(new CardScreen());
        }
        while (BingoKeyMappings.OPEN_LOBBY.consumeClick()) {
            open(new MenuScreen());
        }
        while (BingoKeyMappings.PING.consumeClick()) {
            BingoScreen.send(ActionPayload.Action.PING, "", 0);
        }
        while (BingoKeyMappings.BACKPACK.consumeClick()) {
            BingoScreen.send(ActionPayload.Action.BACKPACK, "", 0);
        }
        while (BingoKeyMappings.OPEN_MENU.consumeClick()) {
            open(new ChallengeScreen());
        }
        while (BingoKeyMappings.TOGGLE_HUD.consumeClick()) {
            BingoConfigs.CLIENT.get().visual.showHud = !BingoConfigs.CLIENT.get().visual.showHud;
            BingoConfigs.CLIENT.update();
        }
        while (BingoKeyMappings.ENLARGE_HUD.consumeClick()) {
            BingoHud.toggleSize();
        }
    }
}
