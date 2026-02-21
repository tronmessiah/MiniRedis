import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MiniRedis {

    private static class Entry implements Serializable {
        String value;
        long expiresAt; // -1 = no expiry

        Entry(String value, long ttlMillis) {
            this.value = value;
            this.expiresAt = ttlMillis > 0
                    ? System.currentTimeMillis() + ttlMillis
                    : -1;
        }

        boolean expired() {
            return expiresAt != -1 && System.currentTimeMillis() > expiresAt;
        }
    }

    private final ConcurrentHashMap<String, Entry> db = new ConcurrentHashMap<>();
    private final String snapshotFile = "mini_redis_snapshot.dat";

    public MiniRedis() {
        restore();
        startReaper();
    }

    // ----------------------------
    // Commands
    // ----------------------------

    public void set(String key, String value, long ttlMillis) {
        db.put(key, new Entry(value, ttlMillis));
    }

    public String get(String key) {
        Entry e = db.get(key);
        if (e == null) return null;

        if (e.expired()) {
            db.remove(key);
            return null;
        }
        return e.value;
    }

    public void del(String key) {
        db.remove(key);
    }

    public long incr(String key) {
        Entry e = db.get(key);

        if (e == null || e.expired()) {
            set(key, "1", -1);
            return 1;
        }

        long num = Long.parseLong(e.value);
        num++;
        e.value = String.valueOf(num);
        return num;
    }

    // ----------------------------
    // Expiry Cleanup Thread
    // ----------------------------

    private void startReaper() {
        Thread cleaner = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(4000);
                    sweep();
                } catch (InterruptedException ignored) {}
            }
        });
        cleaner.setDaemon(true);
        cleaner.start();
    }

    private void sweep() {
        for (Map.Entry<String, Entry> entry : db.entrySet()) {
            if (entry.getValue().expired()) {
                db.remove(entry.getKey());
            }
        }
    }

    // ----------------------------
    // Persistence (Snapshot)
    // ----------------------------

    public void snapshot() {
        try (ObjectOutputStream out =
                     new ObjectOutputStream(new FileOutputStream(snapshotFile))) {
            out.writeObject(db);
        } catch (IOException e) {
            System.out.println("Snapshot failed.");
        }
    }

    @SuppressWarnings("unchecked")
    private void restore() {
        File f = new File(snapshotFile);
        if (!f.exists()) return;

        try (ObjectInputStream in =
                     new ObjectInputStream(new FileInputStream(f))) {
            ConcurrentHashMap<String, Entry> loaded =
                    (ConcurrentHashMap<String, Entry>) in.readObject();
            db.putAll(loaded);
        } catch (Exception ignored) {}
    }

    // ----------------------------
    // CLI
    // ----------------------------

    public static void main(String[] args) {
        MiniRedis redis = new MiniRedis();
        Scanner sc = new Scanner(System.in);

        System.out.println("mini-redis ready.");

        while (true) {
            System.out.print("> ");
            String input = sc.nextLine();
            String[] cmd = input.split(" ");
            if (cmd.length == 0) continue;

            String op = cmd[0].toUpperCase();

            try {
                switch (op) {
                    case "SET":
                        long ttl = -1;
                        if (cmd.length == 4) {
                            ttl = Long.parseLong(cmd[3]) * 1000;
                        }
                        redis.set(cmd[1], cmd[2], ttl);
                        System.out.println("OK");
                        break;

                    case "GET":
                        System.out.println(redis.get(cmd[1]));
                        break;

                    case "DEL":
                        redis.del(cmd[1]);
                        System.out.println("OK");
                        break;

                    case "INCR":
                        System.out.println(redis.incr(cmd[1]));
                        break;

                    case "SAVE":
                        redis.snapshot();
                        System.out.println("snapshot saved");
                        break;

                    case "EXIT":
                        redis.snapshot();
                        return;

                    default:
                        System.out.println("unknown command");
                }
            } catch (Exception e) {
                System.out.println("error: " + e.getMessage());
            }
        }
    }
}
