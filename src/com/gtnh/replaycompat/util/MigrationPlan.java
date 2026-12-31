package com.gtnh.replaycompat.util;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the original 1.7.10 handshake without opening ReplayStudio's recovery directory. */
public final class MigrationPlan {
    private static final String STREAM = "recording.tmcpr";
    private static final int HEADER_LIMIT = 4 * 1024 * 1024;
    private static final byte[] CHANNEL = {63, 6, 'F', 'M', 'L', '|', 'H', 'S'};
    private static final byte[] ENDER_CORE = "EnderCore".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WAILA_PLUGIN = "wailaplugins".getBytes(StandardCharsets.US_ASCII);
    private final Map<String, String> versions = new LinkedHashMap<>();
    private final Set<String> names = new HashSet<>();
    private final byte[] recordedList;
    private final long streamCrc;
    private MigrationCopyName copyName;
    private byte[] adaptedList;
    private boolean useLocalWailaConfig;
    private int changes;

    private MigrationPlan(byte[] list, long crc) throws IOException {
        recordedList = list;
        streamCrc = crc;
        DataInputStream in = payload(list);
        int size = varInt(in, 2);
        for (int i = 0; i < size; i++) {
            if (versions.put(string(in), string(in)) != null) throw new IOException("duplicate mod");
        }
        if (in.available() != 0) throw new IOException("trailing mod data");
    }

    /** Inspect registry names even for packs older than the supported migration profile. */
    public static MigrationPlan inspect(Path path) throws IOException {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            ZipEntry meta = zip.getEntry("metaData.json");
            ZipEntry stream = zip.getEntry(STREAM);
            if (meta == null || stream == null || meta.getSize() < 0 || meta.getSize() > 1048576) return null;
            try (InputStreamReader reader = new InputStreamReader(zip.getInputStream(meta), StandardCharsets.UTF_8)) {
                JsonObject json = new JsonParser().parse(reader).getAsJsonObject();
                if (json.get("protocol").getAsInt() != 5 || json.get("fileFormatVersion").getAsInt() != 14
                        || !"1.7.10".equals(json.get("mcversion").getAsString())) return null;
            }
            try (DataInputStream in = new DataInputStream(zip.getInputStream(stream))) {
                int budget = HEADER_LIMIT;
                MigrationPlan plan = null;
                for (int i = 0; i < 64; i++) {
                    in.readInt();
                    int n = in.readInt();
                    if (n <= 0 || n > budget) break;
                    budget -= n;
                    byte[] packet = new byte[n];
                    in.readFully(packet);
                    if (packet[0] == 1) break;
                    int type = handshakeType(packet);
                    if (type == 2) {
                        if (plan != null) throw new IOException("multiple mod lists");
                        plan = new MigrationPlan(packet, stream.getCrc());
                        if (!plan.versions.containsKey("dreamcraft") && !plan.versions.containsKey("gregtech")) return null;
                    } else if (type == 3 && plan != null) {
                        plan.readMappings(payload(packet));
                        return plan;
                    }
                }
                if (plan != null) throw new IOException("missing registry snapshot");
                return null;
            }
        }
    }

    public static int handshakeType(byte[] packet) {
        if (packet.length < 11) return -1;
        for (int i = 0; i < CHANNEL.length; i++) {
            if (packet[i] != CHANNEL[i]) return -1;
        }
        int index = packet[8] < 0 ? 11 : 10;
        return packet.length > index ? packet[index] & 255 : -1;
    }

    private static DataInputStream payload(byte[] b) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b, CHANNEL.length, b.length - CHANNEL.length));
        int size = in.readUnsignedShort();
        if (size >= 32768) size = (size & 32767) | (in.readUnsignedByte() << 15);
        if (size != in.available()) throw new IOException("FML payload length");
        in.readUnsignedByte();
        return in;
    }

    private static int varInt(DataInputStream in, int bytes) throws IOException {
        int value = 0;
        for (int i = 0; i < bytes; i++) {
            int b = in.readUnsignedByte();
            value |= (b & 127) << (7 * i);
            if (b < 128) return value;
        }
        throw new IOException("invalid varint");
    }

    private static String string(DataInputStream in) throws IOException {
        byte[] bytes = new byte[varInt(in, 2)];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private void readMappings(DataInputStream in) throws IOException {
        int count = varInt(in, 3);
        if (count < 1 || count > 100000) throw new IOException("unsupported registry size");
        for (int i = 0; i < count; i++) {
            String name = string(in);
            if (name.length() < 2 || (name.charAt(0) != 1 && name.charAt(0) != 2) || !names.add(name)) {
                throw new IOException("invalid registry key");
            }
            varInt(in, 3); // Forge owns numeric remapping, including extended IDs.
        }
        if (in.available() > 0 && (varInt(in, 3) != 0 || varInt(in, 3) != 0 || in.available() != 0)) {
            throw new IOException("unsupported registry substitutions");
        }
    }

    public String missingBlock(Set<String> registry) {
        for (String name : names) {
            if (name.charAt(0) == 1 && !registry.contains(name)) return name.substring(1);
        }
        return null;
    }

    public boolean needsMigration(Map<String, String> local) {
        return "2.9.106".equals(versions.get("dreamcraft")) && "2.9.108".equals(local.get("dreamcraft"));
    }

    // Machine variants share one block ID. Presence of the block alone cannot prove a safe upgrade.
    public boolean unknownMachines(Map<String, String> local) {
        return names.contains("\u0001gregtech:gt.blockmachines") && !needsMigration(local)
                && !java.util.Objects.equals(versions.get("dreamcraft"), local.get("dreamcraft"))
                && !java.util.Objects.equals(versions.get("gregtech"), local.get("gregtech"));
    }

    public void prepare(Map<String, String> local, Set<String> registry, Path config) throws IOException {
        for (String id : new String[] {"Forge", "FML", "chunkapi", "endlessids", "endlessids_blockitem"}) {
            if (!versions.containsKey(id) || !versions.get(id).equals(local.get(id))) {
                throw new IOException("incompatible " + id);
            }
        }
        if (!"2.9.108".equals(local.get("dreamcraft"))) throw new IOException("unsupported GTNH version");
        for (String name : names) {
            if (!registry.contains(name)) throw new IOException("missing: " + name.substring(1));
        }
        Map<String, String> view = new LinkedHashMap<>(versions);
        InputStream resource = MigrationPlan.class.getResourceAsStream("/replaycompat/versions-292-293.tsv");
        if (resource == null) throw new IOException("missing version table");
        int count = 0;
        try (BufferedReader rows = new BufferedReader(new InputStreamReader(resource, StandardCharsets.UTF_8))) {
            String row;
            while ((row = rows.readLine()) != null) {
                String[] pair = row.split("\t");
                String id = pair[0];
                if (!versions.containsKey(id) || versions.get(id).equals(local.get(id))) continue;
                if (!pair[1].equals(versions.get(id)) || !pair[2].equals(local.get(id))) {
                    throw new IOException("unsupported version: " + id);
                }
                view.put(id, pair[2]);
                count++;
            }
        }
        if (!"2.9.108".equals(view.get("dreamcraft"))) throw new IOException("missing GTNH rule");
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(buf);
        out.write(CHANNEL);
        out.writeShort(0);
        out.writeByte(2);
        writeInt(out, view.size());
        for (Map.Entry<String, String> entry : view.entrySet()) {
            writeString(out, entry.getKey());
            writeString(out, entry.getValue());
        }
        int length = buf.size() - 10;
        if (length >= 32768) throw new IOException("oversized mod list");
        byte[] result = buf.toByteArray();
        result[8] = (byte) (length >>> 8);
        result[9] = (byte) length;
        copyName = new MigrationCopyName(config, streamCrc, "2.9.3");
        adaptedList = result;
        useLocalWailaConfig = "0.7.2".equals(versions.get("wailaplugins"))
                && "0.7.3".equals(view.get("wailaplugins"))
                && "0.5.15".equals(versions.get("endercore"))
                && "0.5.16".equals(view.get("endercore"));
        changes = count;
    }

    /**
     * §126: PacketConfigSync for WAILAPlugins 0.7.2 contains removed fields (seerBenefit,
     * sigilRequirement). Forge disconnects before the first bulk chunk. Keep local tooltip
     * settings for this version pair without deserializing the recorded Java object stream.
     */
    public boolean skipLegacyConfig(byte[] packet) {
        // S3F channel, short payload length, discriminator 0, short gzip length, gzip, UTF-8 mod id.
        if (!useLocalWailaConfig || packet.length < 16 + 18 + 1 + WAILA_PLUGIN.length
                || packet[0] != 63 || packet[1] != ENDER_CORE.length || packet[13] != 0) return false;
        for (int i = 0; i < ENDER_CORE.length; i++) {
            if (packet[2 + i] != ENDER_CORE[i]) return false;
        }
        int payload = (packet[11] << 8) | (packet[12] & 255);
        int compressed = (packet[14] << 8) | (packet[15] & 255);
        if (payload != packet.length - 13 || compressed != payload - 4 - WAILA_PLUGIN.length
                || packet[16 + compressed] != WAILA_PLUGIN.length
                || packet[16] != 0x1f || packet[17] != (byte) 0x8b || packet[18] != 8) return false;
        for (int i = 0; i < WAILA_PLUGIN.length; i++) {
            if (packet[17 + compressed + i] != WAILA_PLUGIN[i]) return false;
        }
        return true;
    }

    private static void writeInt(DataOutputStream out, int value) throws IOException {
        while (value >= 128) {
            out.writeByte((value & 127) | 128);
            value >>>= 7;
        }
        out.writeByte(value);
    }

    private static void writeString(DataOutputStream out, String text) throws IOException {
        byte[] b = text.getBytes(StandardCharsets.UTF_8);
        writeInt(out, b.length);
        out.write(b);
    }

    public int changes() {
        return changes;
    }

    public byte[] adapt(byte[] packet) {
        return adaptedList != null && Arrays.equals(packet, recordedList) ? adaptedList.clone() : packet;
    }

    public boolean isCopy(Path path) {
        return copyName != null && copyName.matches(path);
    }

    public static void ensureClean(Path path) throws IOException {
        if (Files.isSymbolicLink(path) || !Files.notExists(path.resolveSibling(path.getFileName() + ".tmp"),
                LinkOption.NOFOLLOW_LINKS)) throw new IOException("check recovery files: " + path.getFileName());
    }

    public Path createCopy(Path source) throws IOException {
        if (adaptedList == null || isCopy(source)) throw new IOException("not an original recording");
        ensureClean(source);
        Path dest = copyName.destination(source);
        ensureClean(dest);
        if (Files.exists(dest)) throw new java.nio.file.FileAlreadyExistsException(dest.toString());
        Path temp = Files.createTempFile(source.getParent(), ".replaycompat-", ".part");
        try {
            Files.copy(source, temp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            MigrationPlan check = inspect(temp);
            if (check == null || check.streamCrc != streamCrc || !Arrays.equals(check.recordedList, recordedList)
                    || !check.names.equals(names) || Files.size(source) != Files.size(temp)) {
                throw new IOException("recording changed during copy");
            }
            ensureClean(dest);
            return Files.move(temp, dest);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
