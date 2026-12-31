import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;

import com.gtnh.replaycompat.util.MigrationPlan;
import com.replaymod.replaystudio.data.Marker;
import com.replaymod.replaystudio.replay.ZipReplayFile;
import com.replaymod.replaystudio.studio.ReplayStudio;
import com.replaymod.simplepathing.SPTimeline;

/** Run with the unmodified sample and a scratch folder containing the registry and version fixtures. */
public final class MigrationProbe {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static Map<String, String> versions(Path path) throws IOException {
        Map<String, String> result = new HashMap<>();
        for (String line : Files.readAllLines(path)) {
            String[] pair = line.split("\t");
            result.put(pair[0], pair[1]);
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        Path fixtures = Paths.get(args[1]);
        Path work = Files.createTempDirectory(fixtures, "case-");
        Path config = Paths.get(args[0]).toAbsolutePath().getParent().getParent().resolve("config");
        Path input = Files.copy(Paths.get(args[0]), work.resolve("source.mcpr"));
        Map<String, String> target = versions(fixtures.resolve("target.tsv"));
        Set<String> registry = new HashSet<>(Files.readAllLines(fixtures.resolve("registry.txt")));
        MigrationPlan plan = MigrationPlan.inspect(input);
        check(plan != null && plan.needsMigration(target));
        check(!plan.needsMigration(versions(fixtures.resolve("recorded.tsv"))));
        Map<String, String> unknown = new HashMap<>(target);
        unknown.put("dreamcraft", "unverified");
        check(plan.unknownMachines(unknown));
        check(plan.missingBlock(registry) == null);
        registry.remove("\u0001gregtech:gt.blockmachines");
        check("gregtech:gt.blockmachines".equals(plan.missingBlock(registry)));
        try {
            plan.prepare(target, registry, config);
            throw new AssertionError("missing machine allowed");
        } catch (IOException expected) {
            check(expected.getMessage().contains("gt.blockmachines"));
        }
        registry.add("\u0001gregtech:gt.blockmachines");
        plan.prepare(target, registry, config);
        check(plan.changes() == 83);
        MigrationPlan unchanged = MigrationPlan.inspect(input);
        Map<String, String> sameWaila = new HashMap<>(target);
        sameWaila.put("wailaplugins", "0.7.2");
        unchanged.prepare(sameWaila, registry, config);
        int skipped = 0;
        int chunks = 0;
        try (ZipFile zip = new ZipFile(input.toFile());
                DataInputStream in = new DataInputStream(zip.getInputStream(zip.getEntry("recording.tmcpr")))) {
            for (int i = 0; in.available() > 0; i++) {
                int time = in.readInt();
                if (time == -1) break;
                byte[] packet = new byte[in.readInt()];
                in.readFully(packet);
                check(!unchanged.skipLegacyConfig(packet));
                if (plan.skipLegacyConfig(packet)) {
                    // This sample has 6,500 EnderCore packets, including an earlier sync for EnderCore itself.
                    check(i == 126 && time == 5543 && packet.length == 264);
                    skipped++;
                    for (int offset : new int[] {0, 2, 12, 13, 15, 16, 251, 263}) {
                        byte[] other = packet.clone();
                        other[offset] ^= 1;
                        check(!plan.skipLegacyConfig(other));
                    }
                    for (int n = 0; n < packet.length; n++) {
                        check(!plan.skipLegacyConfig(Arrays.copyOf(packet, n)));
                    }
                }
                if (packet.length > 0 && (packet[0] == 33 || packet[0] == 38)) chunks++;
                byte[] result = plan.adapt(packet);
                if (i == 3) {
                    check(!Arrays.equals(packet, result) && Arrays.equals(result, plan.adapt(packet)));
                    Files.write(fixtures.resolve("adapted.bin"), result);
                } else {
                    check(result == packet);
                }
            }
        }
        check(skipped == 1 && chunks == 3900);
        System.out.println("PASS: only 1 legacy WAILAPlugins sync filtered; 3900 terrain packets preserved");
        Path recovery = Files.createDirectory(work.resolve("source.mcpr.tmp"));
        try {
            plan.createCopy(input);
            throw new AssertionError("recovery data ignored");
        } catch (IOException expected) {
            check(Files.isDirectory(recovery));
        }
        Files.delete(recovery);
        Path output = plan.createCopy(input);
        check(output.equals(work.resolve("source-GT New Horizons 2.9.3-compat.mcpr")));
        Path legacy = work.resolve("source-GTNH293-7a878e20.mcpr");
        check(plan.isCopy(legacy) && !plan.isCopy(work.resolve("source-GTNH293-12345678.mcpr")));
        check(Arrays.equals(Files.readAllBytes(input), Files.readAllBytes(output)));
        try {
            plan.createCopy(input);
            throw new AssertionError("copy overwritten");
        } catch (FileAlreadyExistsException expected) {
            System.out.println("PASS: missing block, recovery, versions, handshake, copy isolation");
        }
        System.out.println(output);
        try (ZipReplayFile file = new ZipReplayFile(new ReplayStudio(), output.toFile())) {
            Marker marker = new Marker();
            marker.setName("migration125");
            marker.setTime(6123);
            file.writeMarkers(Collections.singleton(marker));
            SPTimeline sp = new SPTimeline();
            sp.addTimeKeyframe(0L, 5000);
            sp.addPositionKeyframe(100L, 2, 70, 5, 20, 10, 0, -1);
            file.writeTimelines(sp, Collections.singletonMap("migration125", sp.getTimeline()));
            file.save();
        }
        MigrationPlan reopened = MigrationPlan.inspect(output);
        reopened.prepare(target, registry, config);
        check(reopened.isCopy(output));
        try (ZipReplayFile file = new ZipReplayFile(new ReplayStudio(), output.toFile())) {
            check(file.getMarkers().get().iterator().next().getTime() == 6123);
            SPTimeline sp = new SPTimeline(file.getTimelines(new SPTimeline()).get("migration125"));
            check(sp.isPositionKeyframe(100L) && sp.isTimeKeyframe(0L));
        }
        System.out.println("PASS: ReplayStudio marker and camera/time keyframes saved and reopened");

        // Simulate only the displayed pack version; the validated protocol profile stays unchanged.
        Path cfg = Files.createDirectories(work.resolve("GTNewHorizons")).resolve("dreamcraft.cfg");
        Files.write(cfg, Collections.singletonList("    S:ModPackVersion=2.9.4"));
        reopened.prepare(target, registry, work);
        check(!reopened.isCopy(output) && !reopened.isCopy(legacy));
        Path next = reopened.createCopy(output);
        check(next.equals(work.resolve("source-GT New Horizons 2.9.4-compat.mcpr")));
        check(reopened.isCopy(next) && Arrays.equals(Files.readAllBytes(output), Files.readAllBytes(next)));
        Files.copy(input, legacy);
        try {
            reopened.createCopy(legacy);
            throw new AssertionError("legacy name stacked or edited copy overwritten");
        } catch (FileAlreadyExistsException expected) {
            check(Arrays.equals(Files.readAllBytes(output), Files.readAllBytes(next)));
        }
        Files.write(cfg, Collections.singletonList("S:ModPackVersion=../../invalid"));
        Path menu = Files.createDirectories(work.resolve("txloader/load/mainmenu")).resolve("version.txt");
        Files.write(menu, Collections.singletonList("GTNH 2.9.4 (test)"));
        reopened.prepare(target, registry, work);
        check(reopened.isCopy(next));
        System.out.println("PASS: legacy CRC, pack suffix replacement, collision protection and menu fallback");
    }
}
