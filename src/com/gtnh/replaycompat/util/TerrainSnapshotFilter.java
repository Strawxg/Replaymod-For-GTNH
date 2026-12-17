package com.gtnh.replaycompat.util;

import com.replaymod.lib.com.github.steveice10.netty.buffer.ByteBuf;
import com.replaymod.lib.com.github.steveice10.netty.buffer.Unpooled;
import com.replaymod.replaystudio.PacketData;
import com.replaymod.replaystudio.filter.SquashFilter;
import com.replaymod.replaystudio.filter.StreamFilter;
import com.replaymod.replaystudio.protocol.Packet;
import com.replaymod.replaystudio.protocol.PacketType;
import com.replaymod.replaystudio.protocol.PacketTypeRegistry;
import com.replaymod.replaystudio.protocol.packets.PacketRespawn;
import com.replaymod.replaystudio.stream.IteratorStream;
import com.replaymod.replaystudio.stream.PacketStream;
import com.replaymod.replaystudio.us.myles.ViaVersion.packets.State;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Only allocated by MarkerProcessor. Never parse modded chunks with the vanilla codec. */
public final class TerrainSnapshotFilter extends SquashFilter {
    private static final String TAG = "[replaycompat] terrain snapshot ";
    private static final long LIMIT = Math.min(512L << 20, Runtime.getRuntime().maxMemory() / 8);
    private final SquashFilter vanilla;
    private final List<Raw> history;
    private long bytes;
    private String dimension;
    private boolean joined, copied, respawned;
    private Exception failure;

    public TerrainSnapshotFilter() {
        vanilla = new SquashFilter();
        history = new ArrayList<Raw>();
    }

    private TerrainSnapshotFilter(TerrainSnapshotFilter source) {
        vanilla = source.vanilla.copy();
        history = new ArrayList<Raw>(source.history);
        bytes = source.bytes;
        dimension = source.dimension;
        joined = source.joined;
        respawned = source.respawned;
        copied = true;
        failure = source.failure;
    }

    @Override
    public SquashFilter copy() {
        return new TerrainSnapshotFilter(this);
    }

    private static final class Raw {
        final PacketTypeRegistry registry;
        final int id;
        final byte[] payload;

        Raw(Packet packet) {
            registry = packet.getRegistry();
            id = packet.getId();
            ByteBuf buf = packet.getBuf();
            payload = new byte[buf.readableBytes()];
            buf.getBytes(buf.readerIndex(), payload);
        }

        Packet open() {
            return new Packet(registry, id, Unpooled.wrappedBuffer(payload).asReadOnly());
        }
    }

    private static boolean terrain(Packet packet) {
        int id = packet.getId();
        return (id == 0x21 || id == 0x22 || id == 0x23 || id == 0x26)
                && packet.getRegistry().getState() == State.PLAY
                && packet.getRegistry().getVersion().getVersion() == 5;
    }

    // Forge 1.7.10 appends a full int after the world type string. The legacy
    // signed byte alone aliases dimension 180 with -76 (observed in GTNH raw).
    static String joinDimension(ByteBuf b) throws IOException {
        int start = b.readerIndex();
        int size = b.getUnsignedByte(start + 8);
        if (size > 64) throw new IOException("invalid world type length");
        int extra = b.readableBytes() - 9 - size;
        if (extra == 0) return Integer.toString(b.getByte(start + 5));
        if (extra != 4) throw new IOException("unknown JoinGame extension");
        return Integer.toString(b.getInt(start + 9 + size));
    }

    @Override
    public boolean onPacket(PacketStream stream, PacketData data) throws IOException {
        if (failure != null) return false;
        Packet packet = data.getPacket();
        boolean join = packet.getType() == PacketType.JoinGame;
        boolean respawn = packet.getType() == PacketType.Respawn;
        if (!join && !respawn && !terrain(packet)) return vanilla.onPacket(stream, data);
        try {
            if (join || respawn) {
                String next = join ? joinDimension(packet.getBuf()) : PacketRespawn.getDimension(packet);
                if (next == null) throw new IOException("unknown dimension");
                if (join || (dimension != null && !dimension.equals(next))) clearHistory();
                if (respawn && dimension == null && !history.isEmpty()) {
                    throw new IOException("ambiguous dimension change inside cut");
                }
                dimension = next;
                joined |= join;
                respawned = respawn;
                return vanilla.onPacket(stream, data);
            }
            long cost = 96L + packet.getBuf().readableBytes();
            if (bytes + cost > LIMIT) throw new IOException("terrain history exceeds " + LIMIT);
            history.add(new Raw(packet));
            bytes += cost;
        } catch (Exception e) {
            // The legacy onPacket guard drops errors. Surface critical failures at onEnd instead.
            failure = e;
            clearHistory();
            System.err.println(TAG + "capture failed; preserve raw recording: " + e);
        }
        return false;
    }

    @Override
    public void onEnd(PacketStream output, long time) throws IOException {
        if (failure != null) throw new IOException(TAG + "aborted; preserve raw recording", failure);
        if (copied && !joined) throw new IOException(TAG + "split without JoinGame");
        List<PacketData> packets = new ArrayList<PacketData>();
        int sent = 0;
        try {
            vanilla.onEnd(new IteratorStream(packets.listIterator(), (StreamFilter) null), time);
            int afterJoin = 0, afterRespawn = 0;
            for (int i = 0; i < packets.size(); i++) {
                Packet packet = packets.get(i).getPacket();
                if (packet.getType() == PacketType.JoinGame) afterJoin = i + 1;
                if (packet.getType() == PacketType.Respawn) afterRespawn = i + 1;
                if (terrain(packet)) throw new IOException(TAG + "unexpected re-encoded terrain");
            }
            if ((joined && afterJoin == 0) || (respawned && afterRespawn == 0)) {
                throw new IOException(TAG + "missing world initialization");
            }
            int boundary = Math.max(afterJoin, afterRespawn);
            while (sent < boundary) {
                output.insert(packets.get(sent));
                sent++;
            }
            for (Raw raw : history) {
                Packet packet = raw.open();
                try {
                    output.insert(time, packet);
                } catch (RuntimeException e) {
                    packet.release();
                    throw e;
                }
            }
            while (sent < packets.size()) {
                output.insert(packets.get(sent));
                sent++;
            }
            System.out.println(TAG + "time=" + time + " packets=" + history.size() + " budgetBytes=" + bytes);
        } finally {
            while (sent < packets.size()) packets.get(sent++).release();
            clearHistory();
        }
    }

    private void clearHistory() {
        history.clear();
        bytes = 0;
    }

    @Override
    public void release() {
        clearHistory();
        vanilla.release();
    }
}
