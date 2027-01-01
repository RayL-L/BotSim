package com.qualcomm.robotcore.eventloop.opmode;

/**
 * Standard FTC SDK LinearOpMode implementation for the desktop simulator.
 */
public abstract class LinearOpMode extends OpMode {

    private volatile boolean isStarted = false;
    private volatile boolean stopRequested = false;
    private volatile boolean isFinished = false;
    private volatile Throwable failure = null;
    private Thread runThread = null;

    public abstract void runOpMode() throws InterruptedException;

    public synchronized void waitForStart() {
        while (!isStarted && !stopRequested && !Thread.currentThread().isInterrupted()) {
            try {
                this.wait(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public final void idle() {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public final void sleep(long milliseconds) {
        if (milliseconds <= 0 || stopRequested || Thread.currentThread().isInterrupted()) return;
        long deadline = System.nanoTime() + milliseconds * 1_000_000L;
        while (!stopRequested && !Thread.currentThread().isInterrupted()) {
            long remMs = (deadline - System.nanoTime()) / 1_000_000L;
            if (remMs <= 0) break;
            try {
                Thread.sleep(Math.min(remMs, 20));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public final boolean opModeIsActive() {
        boolean active = !isStopRequested() && isStarted();
        if (active) {
            Thread.yield();
        }
        return active;
    }

    public final boolean opModeInInit() {
        return !isStarted && !isStopRequested();
    }

    public final boolean isStarted() {
        return this.isStarted;
    }

    public final boolean isStopRequested() {
        return this.stopRequested || Thread.currentThread().isInterrupted();
    }

    public final boolean internalIsFinished() {
        return isFinished;
    }

    public final Throwable internalGetFailure() {
        return failure;
    }

    @Override
    public final void init() {
        this.isStarted = false;
        this.stopRequested = false;
        this.isFinished = false;
        this.failure = null;
        this.runThread = new Thread(() -> {
            try {
                runOpMode();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            } catch (Throwable t) {
                this.failure = t;
                t.printStackTrace(System.err);
            } finally {
                this.isFinished = true;
            }
        }, "LinearOpMode-" + getClass().getSimpleName());
        this.runThread.setDaemon(true);
        this.runThread.start();
    }

    @Override
    public final void init_loop() {
        // LinearOpMode executes on its dedicated thread; nothing extra required here.
    }

    @Override
    public final void start() {
        this.stopRequested = false;
        this.isStarted = true;
        synchronized (this) {
            this.notifyAll();
        }
    }

    @Override
    public final void loop() {
        // LinearOpMode executes on its dedicated thread.
    }

    @Override
    public final void stop() {
        this.stopRequested = true;
        synchronized (this) {
            this.notifyAll();
        }
        Thread t = this.runThread;
        if (t != null) {
            t.interrupt();
            try {
                t.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            this.runThread = null;
        }
    }

    @Override
    public final void internalPostInitLoop() {}

    @Override
    public final void internalPostLoop() {}
}
