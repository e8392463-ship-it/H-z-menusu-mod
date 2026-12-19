package com.example.speedmenu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class SpeedMenuClientMod implements ClientModInitializer {
    public static double speedMultiplier = 1.0;
    public static boolean menuOpen = false;
    public static int hudX = 12;
    public static int hudY = 12;

    private static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.speed-menu-mod.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.speed-menu-mod.main"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new SpeedMenuScreen());
                }
            }

            if (client.player != null && speedMultiplier > 1.0) {
                Vec3d vel = client.player.getVelocity();
                double extra = Math.min(speedMultiplier - 1.0, 99.0) * 0.08;
                double forward = client.player.input.movementForward;
                double strafe = client.player.input.movementSideways;

                if (forward != 0.0 || strafe != 0.0) {
                    float yawRad = (float) Math.toRadians(client.player.getYaw());
                    double dirX = (-Math.sin(yawRad) * forward + Math.cos(yawRad) * strafe);
                    double dirZ = (Math.cos(yawRad) * forward + Math.sin(yawRad) * strafe);
                    double len = Math.hypot(dirX, dirZ);
                    if (len > 0) {
                        dirX /= len;
                        dirZ /= len;
                        client.player.setVelocity(
                                vel.x + dirX * extra,
                                vel.y,
                                vel.z + dirZ * extra
                        );
                    }
                }
            }
        });

        HudRenderCallback.EVENT.register((DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;
            String label = String.format("Speed: %.1fx (RShift)", speedMultiplier);
            context.fill(hudX - 2, hudY - 2, hudX + 128, hudY + 14, 0x88000000);
            context.drawTextWithShadow(client.textRenderer, label, hudX, hudY + 2, 0x55FFFF);
        });
    }

    public static class SpeedMenuScreen extends Screen {
        private boolean draggingPanel = false;
        private int dragOffsetX = 0;
        private int dragOffsetY = 0;

        protected SpeedMenuScreen() {
            super(Text.literal("Speed Menu"));
        }

        @Override
        protected void init() {
            int widthBox = 180;
            int heightBox = 20;
            int x = Math.max(10, Math.min(this.width - widthBox - 10, hudX));
            int y = Math.max(10, Math.min(this.height - 70, hudY + 24));

            this.addDrawableChild(new SliderWidget(x, y, widthBox, heightBox,
                    Text.literal(String.format("Speed: %.1fx", speedMultiplier)),
                    (speedMultiplier - 1.0) / 99.0) {
                @Override
                protected void updateMessage() {
                    this.setMessage(Text.literal(String.format("Speed: %.1fx", speedMultiplier)));
                }

                @Override
                protected void applyValue() {
                    speedMultiplier = 1.0 + (this.value * 99.0);
                    updateMessage();
                }
            });
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && mouseX >= hudX - 2 && mouseX <= hudX + 128 && mouseY >= hudY - 2 && mouseY <= hudY + 14) {
                draggingPanel = true;
                dragOffsetX = (int) mouseX - hudX;
                dragOffsetY = (int) mouseY - hudY;
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
            if (draggingPanel && button == 0) {
                hudX = (int) mouseX - dragOffsetX;
                hudY = (int) mouseY - dragOffsetY;
                return true;
            }
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            draggingPanel = false;
            return super.mouseReleased(mouseX, mouseY, button);
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            context.fill(hudX - 6, hudY - 6, hudX + 196, hudY + 56, 0xAA101010);
            context.drawTextWithShadow(this.textRenderer, "Hız Menüsü (Sürükle)", hudX, hudY - 2, 0xFFFFFF);
            super.render(context, mouseX, mouseY, delta);
        }
    }
}
