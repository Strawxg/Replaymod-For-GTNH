package com.gtnh.replaycompat.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.replaymod.lib.com.github.steveice10.netty.buffer.Unpooled;
import com.replaymod.lib.com.github.steveice10.netty.buffer.ByteBuf;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Repairs only the initial snapshot of a saved segment. Never opens either input for writing. */
public final class ReplayRecovery {
    private static final String DATA = "recording.tmcpr";
    private static final long LIMIT = Math.min(512L << 20, Runtime.getRuntime().maxMemory() / 8);
    private final List<byte[]> history = new ArrayList<>();
    private final MessageDigest terrain = digest(), boundary = digest(), body = digest();
    private int sameTime, samples, dimension, snapshotEnd;
    private long budget;

    private static MessageDigest digest() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static void number(MessageDigest d, int n) {
        for (int shift = 24; shift >= 0; shift -= 8) d.update((byte)(n >>> shift));
    }

    private static void hash(MessageDigest d, int time, byte[] p) {
        number(d, time); number(d, p.length); d.update(p);
    }

    private static ZipEntry entry(ZipFile z, String name) throws IOException {
        ZipEntry e = z.getEntry(name);
        if (e == null) throw new IOException("Missing " + name);
        return e;
    }

    private static JsonElement json(ZipFile z, String name) throws IOException {
        ZipEntry e = entry(z, name);
        if (e.getSize() < 0 || e.getSize() > 4194304) throw new IOException("Invalid " + name);
        try (Reader r = new InputStreamReader(z.getInputStream(e), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(r);
        }
    }

    private static long date(ZipFile z) throws IOException {
        JsonObject m = json(z, "metaData.json").getAsJsonObject();
        if (m.get("protocol").getAsInt() != 5 || m.get("fileFormatVersion").getAsInt() != 14)
            throw new IOException("Unsupported replay format");
        return m.get("date").getAsLong();
    }

    // Output date uses SPLIT, but a split inside a pause resumes at END_CUT.
    private static int offset(ZipFile raw, long segmentDate) throws IOException {
        long split = segmentDate - date(raw);
        TreeMap<Integer,String> events = new TreeMap<>();
        for (JsonElement element : json(raw, "markers.json").getAsJsonArray()) {
            JsonObject marker = element.getAsJsonObject();
            JsonElement label = marker.getAsJsonObject("value").get("name");
            if (label == null || label.isJsonNull() || !label.getAsString().startsWith("_RM_")) continue;
            if (events.put(marker.get("realTimestamp").getAsInt(), label.getAsString()) != null)
                throw new IOException("Ambiguous markers");
        }
        boolean cut = false, waiting = false;
        for (Map.Entry<Integer,String> e : events.entrySet()) {
            int t = e.getKey();
            switch (e.getValue()) {
                case "_RM_START_CUT": cut = true; break;
                case "_RM_END_CUT": if (waiting) return t; cut = false; break;
                case "_RM_SPLIT":
                    if (waiting) return -1;
                    if (t == split) { if (!cut) return t; waiting = true; }
                    break;
                default: throw new IOException("Unsupported marker");
            }
        }
        return -1;
    }

    private static DataInputStream stream(ZipFile z) throws IOException {
        return new DataInputStream(new BufferedInputStream(z.getInputStream(entry(z, DATA))));
    }

    private static byte[] packet(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 1 || length > 32 << 20) throw new IOException("Invalid packet length");
        byte[] p = new byte[length]; in.readFully(p); return p;
    }

    private static boolean chunk(int id) { return id == 33 || id == 34 || id == 35 || id == 38; }

    private static int world(byte[] p) throws IOException {
        if (p[0] == 7) return new DataInputStream(new ByteArrayInputStream(p, 1, p.length-1)).readInt();
        ByteBuf join = Unpooled.wrappedBuffer(p, 1, p.length-1);
        try { return Integer.parseInt(TerrainSnapshotFilter.joinDimension(join)); }
        finally { join.release(); }
    }

    private void capture(ZipFile raw, int at) throws IOException {
        boolean login = true, joined = false;
        CRC32 check = new CRC32();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new CheckedInputStream(
                raw.getInputStream(entry(raw, DATA)), check)))) {
            while (samples < 64) {
                int t = in.readInt();
                if (t < 0) break;
                byte[] p = packet(in);
                int id = p[0];
                if (t >= at) {
                    if (id == 0) continue; // ReplayStudio filters keepalives
                    if (t == at) { sameTime++; hash(boundary, 0, p); }
                    else { samples++; hash(body, t-at, p); }
                } else if (login) {
                    if (id == 2) login = false;
                } else if (id == 1 || id == 7) {
                    int next = world(p);
                    if (id == 1 || next != dimension) { history.clear(); terrain.reset(); budget = 0; }
                    dimension = next; joined |= id == 1;
                } else if (joined && chunk(id)) {
                    if ((budget += 64L + p.length) > LIMIT) throw new IOException("Terrain budget exceeded");
                    history.add(p); hash(terrain, 0, p);
                }
            }
            byte[] buffer = new byte[65536];
            while (in.read(buffer) != -1) { /* verify the source stream before using any of it */ }
        }
        if (check.getValue() != entry(raw, DATA).getCrc()) throw new IOException("Bad raw CRC");
        if (!joined || samples < 8 || history.isEmpty()) throw new IOException("Insufficient raw evidence");
    }

    // Count zero-time records first: genuine live packets at the exact cut also have time zero.
    private int inspect(ZipFile old) throws IOException {
        int zero = 0;
        try (DataInputStream in = stream(old)) {
            while (in.readInt() == 0) { packet(in); zero++; }
        }
        snapshotEnd = zero - sameTime;
        int insert = -1, dim = 0;
        MessageDigest existing = digest(), tail = digest(), live = digest();
        boolean login = true, joined = false;
        try (DataInputStream in = stream(old)) {
            for (int i = 0; i < zero; i++) {
                in.readInt(); byte[] p = packet(in);
                if (i >= snapshotEnd) { hash(tail, 0, p); continue; }
                if (login) { if (p[0] == 2) login = false; continue; }
                if (p[0] == 1 || p[0] == 7) {
                    joined |= p[0] == 1; dim = world(p); insert = i;
                } else if (chunk(p[0])) hash(existing, 0, p);
            }
            for (int i = 0; i < samples;) {
                int t = in.readInt(); byte[] p = packet(in);
                if (p[0] != 0) { hash(live, t, p); i++; }
            }
        }
        if (!joined || dim != dimension || !Arrays.equals(tail.digest(), boundary.digest())
                || !Arrays.equals(live.digest(), body.digest())) throw new IOException("Segment fingerprint mismatch");
        if (Arrays.equals(existing.digest(), terrain.digest())) return -1;
        return insert;
    }

    private void write(ZipFile old, Path tmp, int insert) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))) {
            byte[] buffer = new byte[65536];
            Enumeration<? extends ZipEntry> entries = old.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement(); String name = e.getName();
                if (name.equals(DATA) || name.equals(DATA+".crc32")) continue;
                zip.putNextEntry(new ZipEntry(name));
                CRC32 check = new CRC32();
                try (InputStream in = old.getInputStream(e)) {
                    for (int n; (n = in.read(buffer)) != -1;) { check.update(buffer,0,n); zip.write(buffer,0,n); }
                }
                if (check.getValue() != e.getCrc()) throw new IOException("Bad archive entry");
                zip.closeEntry();
            }
            ZipEntry data = new ZipEntry(DATA); zip.putNextEntry(data);
            DataOutputStream out = new DataOutputStream(zip);
            CRC32 check = new CRC32();
            try (DataInputStream in = new DataInputStream(new CheckedInputStream(stream(old), check))) {
                boolean play = false;
                for (int i = 0; i < snapshotEnd; i++) {
                    int time = in.readInt(); byte[] p = packet(in);
                    if (play && chunk(p[0])) continue;
                    if (p[0] == 2) play = true;
                    out.writeInt(time); out.writeInt(p.length); out.write(p);
                    if (i == insert) for (byte[] raw : history) {
                        out.writeInt(0); out.writeInt(raw.length); out.write(raw);
                    }
                }
                for (int n; (n = in.read(buffer)) != -1;) out.write(buffer,0,n);
            }
            if (check.getValue() != entry(old,DATA).getCrc()) throw new IOException("Bad segment CRC");
            zip.closeEntry(); zip.putNextEntry(new ZipEntry(DATA+".crc32"));
            zip.write(Long.toString(data.getCrc()).getBytes(StandardCharsets.US_ASCII)); zip.closeEntry();
        }
    }

    public static synchronized Path recover(Path input) throws IOException {
        Path source = input.toAbsolutePath(); String name = source.getFileName().toString();
        if (!name.matches(".+_[1-9][0-9]*\\.mcpr")) throw new IOException("Not a split segment");
        String base = name.substring(0, name.lastIndexOf('_'));
        Path dir = source.getParent(), rawDir = dir.resolve("raw");
        if (!Files.isDirectory(rawDir, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Missing raw directory");
        Path target = dir.resolve(name.substring(0, name.length()-5) + "-recovered.mcpr");
        if (Files.exists(target)) throw new FileAlreadyExistsException(target.toString());
        try (ZipFile old = new ZipFile(source.toFile()); DirectoryStream<Path> files = Files.newDirectoryStream(rawDir)) {
            long date = date(old); Path match = null; int at = -1;
            for (Path path : files) {
                if (!path.getFileName().toString().matches(java.util.regex.Pattern.quote(base)+"(?:\\.[0-9]+)?\\.mcpr")
                        || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) continue;
                try (ZipFile raw = new ZipFile(path.toFile())) {
                    int t = offset(raw,date);
                    if (t < 0) continue;
                    if (match != null) throw new IOException("Ambiguous raw source");
                    match = path; at = t;
                }
            }
            if (match == null) throw new IOException("No matching raw");
            ReplayRecovery job = new ReplayRecovery();
            try (ZipFile raw = new ZipFile(match.toFile())) {
                if (offset(raw,date) != at) throw new IOException("Changed raw");
                job.capture(raw,at);
            }
            int insert = job.inspect(old);
            if (insert < 0) return null;
            Path tmp = Files.createTempFile(dir, ".terrain-", ".tmp");
            try {
                job.write(old,tmp,insert);
                Files.move(tmp,target);
                System.out.println("[replaycompat] restored " + job.history.size() + " terrain packets at " + at + " -> " + target);
                return target;
            } finally { Files.deleteIfExists(tmp); }
        }
    }
}
