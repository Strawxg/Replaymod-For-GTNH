package com.gtnh.replaycompat.mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.gtnh.replaycompat.util.CraftingStationChestLayout;

/**
 * Defensive guard for the Tinkers' Construct crafting station gui that crashed a replay on
 * 2026-12-06 09:31:20.
 *
 * <h3>Crash</h3>
 *
 * <pre>
 * java.lang.NullPointerException: Cannot read field "lShaped" because "x0" is null
 *     at tconstruct.tools.gui.CraftingStationGui$ChestLayout.access$100(CraftingStationGui.java:912)
 *     at tconstruct.tools.gui.CraftingStationGui.drawChest(CraftingStationGui.java:546)
 *     at tconstruct.tools.gui.CraftingStationGui.func_146976_a(CraftingStationGui.java:323)
 * </pre>
 *
 * <h3>Mechanism (verified with javap -c on TConstruct-1.14.124-GTNH.jar)</h3>
 *
 * {@code func_146976_a} (drawGuiContainerBackgroundLayer) calls {@code drawChest()} whenever
 * {@code hasChest()} is true, and {@code hasChest()} only checks {@code logic.chest != null}.
 * The first bytecode of {@code drawChest()} reads the private {@code chestLayout} field and calls
 * {@code ChestLayout.access$100}, which dereferences it. {@code chestLayout} is only computed by
 * {@code updateChest()}, whose only caller is {@code func_73866_w_()} (initGui), and only when the
 * chest reference is already attached at that moment. In a replay the screen can be created before
 * that reference exists, so the field stays null and the first frame dies.
 *
 * <p>This is the same class of defect as the AE2 Waila NPE handled by
 * {@code MixinAe2PartAccessorNullMop}: the mod dereferences state that a replay can legitimately
 * leave absent. It is not caused by this compatibility layer.
 *
 * <h3>Fix</h3>
 *
 * At the head of {@code func_146976_a}, stations without a chest are left completely alone
 * ({@code hasChest()} false means the gui is supposed to draw without the chest section and the
 * layout is expected to be null). For a station with a chest, if {@code chestLayout} is null,
 * run the gui's own {@code updateChest()} once (the state initGui would have built). If the
 * layout is still null afterwards, cancel the background draw. Both branches are render-only:
 * no container, packet or save state is touched. The reflection lives in
 * {@link CraftingStationChestLayout}; a missing field or method makes the whole patch a no-op
 * instead of a hard failure.
 *
 * <p>Version history: the first cut cancelled on every frame whose layout was null, which made
 * chest-less stations (layout null by design, see {@code hasChest()} in {@code CraftingStationGui})
 * lose their background within one frame and go transparent. The chest-less early return fixes
 * that regression without touching the chest-present path.
 *
 * <p>{@code remap = false} because TConstruct is a normal Forge mod (never remapped) and the
 * method keeps its SRG name, {@code func_146976_a}. {@code require = 0} keeps the patch harmless
 * if a future TConstruct changes the method name. Client-only, registered in the client section.
 */
@Mixin(targets = "tconstruct.tools.gui.CraftingStationGui")
public abstract class MixinCraftingStationChestLayoutGuard {

    @Unique
    private boolean replaycompat$chestLayoutRepairTried;

    @Inject(method = "func_146976_a", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void replaycompat$guardNullChestLayout(float partialTicks, int mouseX, int mouseY,
                                                   CallbackInfo ci) {
        Object gui = this;
        // No chest: the layout is supposed to stay null, the gui draws fine without the chest
        // section. Never repair and never cancel here.
        if (!CraftingStationChestLayout.hasChest(gui)) {
            return;
        }
        if (!CraftingStationChestLayout.isNull(gui)) {
            return;
        }
        boolean repaired = false;
        if (!replaycompat$chestLayoutRepairTried) {
            replaycompat$chestLayoutRepairTried = true;
            repaired = CraftingStationChestLayout.tryUpdateChest(gui);
            if (repaired) {
                System.out.println("[replaycompat] rebuilt missing CraftingStation chest layout");
            }
        }
        if (!repaired && CraftingStationChestLayout.isNull(gui)) {
            ci.cancel();
        }
    }
}
