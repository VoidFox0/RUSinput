package RUSinput;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.EnumSet;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.ChatAllowedCharacters;

import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.TickType;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.registry.TickRegistry;
import cpw.mods.fml.relauncher.Side;

@Mod(modid = "rusinput", name = "RUSinput 1.5.2", version = "0.4")
public class RUSinput {

    @Mod.Init
    public void init(FMLInitializationEvent event) {
        patchAllowedCharacters();
        TickRegistry.registerTickHandler(new UnicodeTickHandler(), Side.CLIENT);
        System.out.println("[RUSinput] Mod initialized!");
    }

    private static void patchAllowedCharacters() {
        try {
            Field target = null;
            for (Field f : ChatAllowedCharacters.class.getDeclaredFields()) {
                if (f.getType() == String.class && Modifier.isStatic(f.getModifiers())) {
                    if ("allowedCharacters".equals(f.getName()) || f.getName().startsWith("field_")) {
                        target = f;
                        break;
                    }
                }
            }
            if (target == null) {
                for (Field f : ChatAllowedCharacters.class.getDeclaredFields()) {
                    if (f.getType() == String.class && Modifier.isStatic(f.getModifiers())) {
                        target = f;
                        break;
                    }
                }
            }
            if (target == null) {
                System.out.println("[RUSinput] ERROR: allowedCharacters field not found!");
                return;
            }

            target.setAccessible(true);
            Field modifiersField = Field.class.getDeclaredField("modifiers");
            modifiersField.setAccessible(true);
            modifiersField.setInt(target, target.getModifiers() & ~Modifier.FINAL);

            StringBuilder sb = new StringBuilder(200);
            for (int c = 32; c <= 126; c++) {
                sb.append((char) c);
            }
            sb.append('\u0401');
            sb.append('\u0451');
            for (int c = 1040; c <= 1103; c++) {
                sb.append((char) c);
            }
            int[] extra = new int[] { 1028, 1112, 1030, 1110, 1031, 1111, 1168, 1169, 1038, 1118 };
            for (int c : extra) {
                sb.append((char) c);
            }

            target.set(null, sb.toString());
            System.out.println("[RUSinput] Allowed characters patched! Length: " + sb.length());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static class UnicodeTickHandler implements ITickHandler {
        private boolean signRendererPatched = false;

        @Override
        public void tickStart(EnumSet<TickType> type, Object... tickData) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.fontRenderer != null && !mc.fontRenderer.getUnicodeFlag()) {
                mc.fontRenderer.setUnicodeFlag(true);
            }
            if (!signRendererPatched) {
                patchSignRenderer();
            }
        }

        private void patchSignRenderer() {
            try {
                Class<?> terClass = Class.forName("net.minecraft.client.renderer.tileentity.TileEntityRenderer");
                Object ter = null;

                for (Field f : terClass.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers()) && terClass.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        ter = f.get(null);
                        if (ter != null) break;
                    }
                }
                if (ter == null) return;

                for (Field f : terClass.getDeclaredFields()) {
                    if (Map.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        Map<?, ?> map = (Map<?, ?>) f.get(ter);
                        if (map != null) {
                            for (Object renderer : map.values()) {
                                if (renderer != null && renderer.getClass().getSimpleName().contains("SignRenderer")) {
                                    for (Field rf : renderer.getClass().getDeclaredFields()) {
                                        if (FontRenderer.class.isAssignableFrom(rf.getType())) {
                                            rf.setAccessible(true);
                                            FontRenderer fr = (FontRenderer) rf.get(renderer);
                                            if (fr != null) {
                                                fr.setUnicodeFlag(true);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                signRendererPatched = true;
                System.out.println("[RUSinput] Sign renderer patched!");
            } catch (Exception e) {
            }
        }

        @Override
        public void tickEnd(EnumSet<TickType> type, Object... tickData) {}

        @Override
        public EnumSet<TickType> ticks() {
            return EnumSet.of(TickType.CLIENT);
        }

        @Override
        public String getLabel() {
            return "RUSinputUnicodeTickHandler";
        }
    }
}