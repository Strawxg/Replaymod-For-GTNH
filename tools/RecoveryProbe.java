import com.gtnh.replaycompat.util.ReplayRecovery;
import java.nio.file.*;

/** Run only on copies in a new disposable directory, never in the game instance. */
public class RecoveryProbe {
    public static void main(String[] args) throws Exception {
        for (int i = 0; i < args.length; i += 2) {
            Path source = Paths.get(args[i+1]);
            String status;
            try {
                status = ReplayRecovery.recover(source) == null ? "intact" : "restored";
            } catch (FileAlreadyExistsException e) { status = "exists"; }
            catch (java.io.IOException e) { status = e.getMessage(); }
            if (!args[i].equals(status)) throw new AssertionError(source + " expected " + args[i] + " got " + status);
            System.out.println("PASS " + status + " " + source);
        }
    }
}
