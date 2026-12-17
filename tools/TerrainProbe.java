import com.gtnh.replaycompat.util.TerrainSnapshotFilter;
import com.replaymod.lib.com.github.steveice10.netty.buffer.Unpooled;
import com.replaymod.replaystudio.PacketData;
import com.replaymod.replaystudio.filter.SquashFilter;
import com.replaymod.replaystudio.filter.StreamFilter;
import com.replaymod.replaystudio.io.ReplayInputStream;
import com.replaymod.replaystudio.io.ReplayOutputStream;
import com.replaymod.replaystudio.protocol.*;
import com.replaymod.replaystudio.stream.IteratorStream;
import com.replaymod.replaystudio.us.myles.ViaVersion.api.protocol.ProtocolVersion;
import com.replaymod.replaystudio.us.myles.ViaVersion.packets.State;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Read-only protocol 5 probe. Args: archive, split, snapshot, last dimension change (ms, 0 if none). */
public class TerrainProbe {
    static final PacketTypeRegistry PLAY = PacketTypeRegistry.get(ProtocolVersion.getProtocol(5), State.PLAY);
    static final PacketTypeRegistry LOGIN = PacketTypeRegistry.get(ProtocolVersion.getProtocol(5), State.LOGIN);
    static boolean terrain(int id) { return id==33 || id==34 || id==35 || id==38; }
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static List<PacketData> end(SquashFilter f, long t) throws Exception {
        List<PacketData> out = new ArrayList<>();
        f.onEnd(new IteratorStream(out.listIterator(), (StreamFilter)null), t);
        return out;
    }
    static void feed(SquashFilter f, int id, byte... bytes) throws Exception {
        Packet p = new Packet(PLAY,id,Unpooled.wrappedBuffer(bytes));
        try { f.onPacket(null,new PacketData(0,p)); check(p.getBuf().readerIndex()==0); }
        finally { p.release(); }
    }
    static void snapshot(SquashFilter filter,int... expected) throws Exception {
        List<PacketData> packets=end(filter,700);
        int i=0;
        try {
            for(PacketData d:packets) {
                Packet p=d.getPacket();
                if(!terrain(p.getId())) continue;
                check(d.getTime()==700 && i<expected.length && p.getBuf().readUnsignedByte()==expected[i++]);
            }
            check(i==expected.length);
        } finally { for(PacketData d:packets) d.release(); }
    }
    static void abort(SquashFilter filter,String reason) throws Exception {
        List<PacketData> packets=new ArrayList<>();
        try {
            filter.onEnd(new IteratorStream(packets.listIterator(),(StreamFilter)null),700);
            throw new AssertionError("expected abort: "+reason);
        } catch(IOException expected) {
            Throwable cause=expected.getCause()==null?expected:expected.getCause();
            check(cause.toString().contains(reason) && packets.isEmpty());
        } finally { filter.release(); }
    }
    static void branches() throws Exception {
        SquashFilter root=new TerrainSnapshotFilter();
        feed(root,1,new byte[13]); feed(root,33,(byte)10);
        snapshot(root.copy(),10);
        feed(root,34,(byte)20);
        SquashFilter window=root.copy();
        feed(window,35,(byte)30);
        feed(root,38,(byte)40);
        snapshot(root.copy(),10,20,40);
        feed(root,7,new byte[]{0,0,0,7,0,0,0,0}); feed(root,33,(byte)50);
        snapshot(root.copy(),50);
        root.release();
        snapshot(window,10,20,30);
        SquashFilter fresh=new TerrainSnapshotFilter();
        feed(fresh,33,(byte)10);
        abort(fresh.copy(),"split without JoinGame");
        feed(fresh,7,new byte[8]);
        abort(fresh,"ambiguous dimension change inside cut");
        System.out.println("PASS divergent snapshots, parent release, zero output on unsafe boundaries");
    }
    static void synthetic() throws Exception {
        branches();
        SquashFilter cut = new TerrainSnapshotFilter();
        for(int id : new int[]{33,34,35,38}) feed(cut,id,(byte)id);
        List<PacketData> out=end(cut,123);
        check(out.size()==4);
        for(PacketData p:out) {
            check(p.getTime()==123 && p.getPacket().getBuf().readByte()==p.getPacket().getId());
            p.release();
        }
        for(int dim:new int[]{0,1}) {
            SquashFilter f=new TerrainSnapshotFilter();
            byte[] join=new byte[13]; join[5]=join[12]=(byte)180;
            feed(f,1,join); feed(f,33,(byte)42);
            feed(f,7,new byte[]{0,0,0,(byte)(180+dim),0,0,0,0}); feed(f,34,(byte)43);
            for(int n=0;n<2;n++) {
                out=end(f.copy(),0);
                check(out.size()==4-dim && out.get(0).getPacket().getId()==1 && out.get(1).getPacket().getId()==7);
                check(out.get(out.size()-1).getPacket().getId()==34);
                for(PacketData p:out) p.release();
            }
            f.release();
        }
        SquashFilter broken=new TerrainSnapshotFilter();
        feed(broken,7,new byte[0]);
        try { end(broken,0); throw new AssertionError(); } catch(IOException expected) { check(expected.getCause()!=null); }
        System.out.println("PASS cut, dimensions, repeated copies, malformed respawn");
    }
    public static void main(String[] args) throws Exception {
        synthetic();
        if(args.length==0) return;
        int split=Integer.parseInt(args[1]), stop=Integer.parseInt(args[2]);
        int worldStart=Integer.parseInt(args[3]); // independently inspected raw boundary
        try(ZipFile zip=new ZipFile(args[0])) {
            ZipEntry entry=zip.getEntry("recording.tmcpr");
            SquashFilter root=new TerrainSnapshotFilter(), window=null;
            int skipped=0;
            Map<Integer,Integer> skips=new TreeMap<>();
            try(ReplayInputStream in=new ReplayInputStream(LOGIN,new BufferedInputStream(zip.getInputStream(entry)),14,5)) {
                PacketData d;
                while((d=in.readPacket())!=null) {
                    try {
                        if(d.getTime()>=split && window==null) window=root.copy();
                        if(d.getTime()>=stop) break;
                        try { (window==null?root:window).onPacket(null,d); }
                        catch(Exception e) {
                            int id=d.getPacket().getId();
                            if(terrain(id) || id==1 || id==7) throw e;
                            skips.merge(id,1,Integer::sum);
                            skipped++;
                        }
                    } finally { d.release(); }
                }
            }
            check(window!=null);
            List<PacketData> out=end(window,stop);
            root.release();
            ByteArrayOutputStream buffer=new ByteArrayOutputStream();
            try(ReplayOutputStream writer=new ReplayOutputStream(buffer)) {
                for(PacketData d:out) writer.write(0,d.getPacket());
            }
            // Compare serialized bytes against the archive independently of ReplayStudio decoding.
            try(DataInputStream raw=new DataInputStream(new BufferedInputStream(zip.getInputStream(entry)));
                DataInputStream actual=new DataInputStream(new ByteArrayInputStream(buffer.toByteArray()))) {
                int count=0, multi=0;
                boolean loggedIn=false, joined=false, respawned=false;
                while(actual.available()>0) {
                    check(actual.readInt()==0);
                    byte[] got=new byte[actual.readInt()]; actual.readFully(got);
                    if(!loggedIn) {
                        check(!terrain(got[0]));
                        loggedIn=got[0]==2;
                        continue;
                    }
                    if(got[0]==1) joined=true;
                    if(got[0]==7) respawned=true;
                    if(!terrain(got[0])) continue;
                    check(joined && (worldStart==0 || respawned));
                    byte[] want;
                    int at;
                    do { at=raw.readInt(); check(at<stop); want=new byte[raw.readInt()]; raw.readFully(want); }
                    while(at<worldStart || !terrain(want[0]));
                    check(Arrays.equals(want,got)); count++; if(got[0]==34) multi++;
                }
                while(raw.readInt()<stop) {
                    byte[] tail=new byte[raw.readInt()]; raw.readFully(tail); check(!terrain(tail[0]));
                }
                check(count>0);
                System.out.println("PASS serialized terrain="+count+" multi="+multi+" legacySkipped="+skipped+" ids="+skips+" snapshotBytes="+buffer.size());
            }
        }
        System.exit(0); // ViaVersion starts background mapping workers in this standalone JVM.
    }
}
