package com.arcaneclash.client;

import com.arcaneclash.ArcaneClash;
import com.arcaneclash.block.ModBlocks;
import com.arcaneclash.block.StrongholdAltarBlockEntity;
import com.arcaneclash.client.vfx.SpellVfxRenderer;
import com.arcaneclash.entity.NaginiEntity;
import com.arcaneclash.entity.PlayerDummyEntity;
import com.arcaneclash.entity.vfx.SpellVfxEntity;
import com.arcaneclash.net.AdminSettingsPayload;
import com.arcaneclash.net.CastSpellPayload;
import com.arcaneclash.net.CombatSyncPayload;
import com.arcaneclash.net.MenuStatePayload;
import com.arcaneclash.net.OpenAdminPayload;
import com.arcaneclash.net.OpenCapturePointPayload;
import com.arcaneclash.net.RequestMenuPayload;
import com.arcaneclash.net.SpellUnlockPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

import java.util.ArrayList;
import java.util.List;

public final class ArcaneClashClient implements ClientModInitializer {
    private static final String CATEGORY = "key.categories.arcane_clash";

    private static final List<KeyMapping> SPELL_KEYS = new ArrayList<>();
    private static boolean teamMenuRequested;

    private final List<KeyMapping> spellKeys = List.of(
            register("spell_1", GLFW.GLFW_KEY_Z),
            register("spell_2", GLFW.GLFW_KEY_X),
            register("spell_3", GLFW.GLFW_KEY_C),
            register("spell_4", GLFW.GLFW_KEY_V)
    );

    private final KeyMapping ultimateKey = register("ultimate", GLFW.GLFW_KEY_G);
    private final KeyMapping shieldKey = register("shield", GLFW.GLFW_KEY_R);
    private final KeyMapping menuKey = register("menu", GLFW.GLFW_KEY_K);
    private final KeyMapping teamKey = register("team", GLFW.GLFW_KEY_P);

    private static KeyMapping register(String name, int keyCode) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.arcane_clash." + name,
                keyCode,
                CATEGORY
        ));
    }

    /** Key mapping for the 0-3 regular spell slots (Z / X / C / V by default). */
    public static KeyMapping spellKey(int slot) {
        return slot >= 0 && slot < SPELL_KEYS.size() ? SPELL_KEYS.get(slot) : null;
    }

    public static boolean consumeTeamMenuRequest() {
        boolean requested = teamMenuRequested;
        teamMenuRequested = false;
        return requested;
    }

    public static void clearTeamMenuRequest() {
        teamMenuRequested = false;
    }

    @Override
    public void onInitializeClient() {
        SPELL_KEYS.clear();
        SPELL_KEYS.addAll(spellKeys);
        // Migrate the old R ultimate binding: R is now the shield key.
        if (ultimateKey.saveString().equals("key.keyboard.r")) {
            ultimateKey.setKey(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                    .getOrCreate(GLFW.GLFW_KEY_G));
        }
        ClientTickEvents.END_CLIENT_TICK.register(this::onEndTick);
        HudRenderCallback.EVENT.register((graphics, tickCounter) -> {
            ThemedHotbar.render(graphics);
            CombatHud.render(graphics);
        });
        EntityRendererRegistry.register(PlayerDummyEntity.TYPE, PlayerDummyRenderer::new);
        EntityRendererRegistry.register(NaginiEntity.TYPE, NaginiRenderer::new);
        EntityRendererRegistry.register(SpellVfxEntity.TYPE, SpellVfxRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.STRONGHOLD_ALTAR_ENTITY, context ->
                new GeoBlockRenderer<StrongholdAltarBlockEntity>(
                        new DefaultedBlockGeoModel<>(
                                ArcaneClash.id("cursed_stronghold_altar"))));

        ClientPlayNetworking.registerGlobalReceiver(OpenCapturePointPayload.TYPE, (payload, context) ->
                context.client().execute(() -> context.client().setScreen(
                        new CapturePointScreen(payload.pos(), payload.radius(), payload.circular()))));

        ClientPlayNetworking.registerGlobalReceiver(CombatSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> CombatHud.update(payload)));

        ClientPlayNetworking.registerGlobalReceiver(SpellUnlockPayload.TYPE, (payload, context) ->
                context.client().execute(() -> SpellUnlockState.update(payload)));

        ClientPlayNetworking.registerGlobalReceiver(OpenAdminPayload.TYPE, (payload, context) ->
                context.client().execute(() -> context.client().setScreen(new AdminBackendScreen(null))));

        ClientPlayNetworking.registerGlobalReceiver(AdminSettingsPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    AdminSettingsState.set(payload);
                    Minecraft client = context.client();
                    if (!payload.allowClassMenuBeforeStart()
                            && client.screen instanceof ClassMenuScreen) {
                        client.setScreen(null);
                    }
                    if (client.screen instanceof AdminBackendScreen admin) {
                        admin.refresh(payload);
                    }
                }));

        ClientPlayNetworking.registerGlobalReceiver(MenuStatePayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    Minecraft client = context.client();
                    if (payload.open()) {
                        if (client.screen instanceof ClassMenuScreen menu) {
                            menu.update(payload);
                        } else if (client.screen instanceof TeamMenuScreen menu) {
                            menu.update(payload);
                        } else if (client.screen == null) {
                            boolean team = consumeTeamMenuRequest();
                            client.setScreen(team
                                    ? new TeamMenuScreen(payload)
                                    : new ClassMenuScreen(payload));
                        } else {
                            clearTeamMenuRequest();
                        }
                        return;
                    }
                    clearTeamMenuRequest();
                    if (client.screen instanceof ClassMenuScreen menu) {
                        menu.update(payload);
                    } else if (client.screen instanceof TeamMenuScreen menu) {
                        menu.update(payload);
                    }
                }));
    }

    private void onEndTick(Minecraft client) {
        if (client.player == null) {
            return;
        }
        for (int slot = 0; slot < spellKeys.size(); slot++) {
            while (spellKeys.get(slot).consumeClick()) {
                CombatHud.onSpellKeyPressed(slot);
                if (ClientPlayNetworking.canSend(CastSpellPayload.TYPE)) {
                    ClientPlayNetworking.send(new CastSpellPayload(slot));
                }
            }
        }

        while (ultimateKey.consumeClick()) {
            if (ClientPlayNetworking.canSend(CastSpellPayload.TYPE)) {
                ClientPlayNetworking.send(new CastSpellPayload(4));
            }
        }

        while (shieldKey.consumeClick()) {
            if (client.screen == null && ClientPlayNetworking.canSend(CastSpellPayload.TYPE)) {
                ClientPlayNetworking.send(new CastSpellPayload(5));
            }
        }

        while (menuKey.consumeClick()) {
            if (client.screen == null && ClientPlayNetworking.canSend(RequestMenuPayload.TYPE)) {
                clearTeamMenuRequest();
                ClientPlayNetworking.send(new RequestMenuPayload(true));
            }
        }

        while (teamKey.consumeClick()) {
            if (client.screen == null && ClientPlayNetworking.canSend(RequestMenuPayload.TYPE)) {
                teamMenuRequested = true;
                ClientPlayNetworking.send(new RequestMenuPayload(true));
            }
        }
    }
}
