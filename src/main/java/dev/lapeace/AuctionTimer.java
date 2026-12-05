package dev.lapeace;

/** A countdown you start yourself. It does not read the server's auction house. */
public final class AuctionTimer {
    public static void start(long seconds) {
        Config c = LapeaceClient.config;
        c.auctionLength = seconds * 1000;
        c.auctionEnd = System.currentTimeMillis() + c.auctionLength;
        c.save();
    }

    public static void stop() {
        LapeaceClient.config.auctionEnd = 0;
        LapeaceClient.config.save();
    }

    public static boolean running() {
        return LapeaceClient.config.auctionEnd > 0;
    }

    public static long remainingMs() {
        return Math.max(0, LapeaceClient.config.auctionEnd - System.currentTimeMillis());
    }

    public static String text() {
        if (!running()) return "--:--";
        long s = (remainingMs() + 999) / 1000;
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    public static void tick() {
        if (running() && remainingMs() == 0) {
            stop();
            Sounds.play("timer");
        }
    }
}
