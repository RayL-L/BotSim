package org.firstinspires.ftc.vision;

import android.util.Size;
import org.firstinspires.ftc.robotcore.external.hardware.camera.CameraName;

import java.util.ArrayList;
import java.util.List;

public class VisionPortal {

    private final CameraName camera;
    private final Size resolution;
    private final List<VisionProcessor> processors;
    private volatile boolean open = true;

    private VisionPortal(CameraName camera, Size resolution, List<VisionProcessor> processors) {
        this.camera = camera;
        this.resolution = resolution;
        this.processors = processors;
    }

    public CameraName getCamera() { return camera; }
    public Size getResolution() { return resolution; }
    public boolean isOpen() { return open; }

    public void close() {
        open = false;
    }

    public void stopStreaming() {}
    public void resumeStreaming() {}
    public void setProcessorEnabled(VisionProcessor processor, boolean enabled) {}

    public static class Builder {
        private CameraName camera;
        private Size resolution = new Size(640, 480);
        private final List<VisionProcessor> processors = new ArrayList<>();
        private boolean liveView = true;

        public Builder setCamera(CameraName camera) { this.camera = camera; return this; }
        public Builder setCameraResolution(Size size) { this.resolution = size; return this; }
        public Builder addProcessor(VisionProcessor p) { if (p != null) processors.add(p); return this; }
        public Builder enableLiveView(boolean enable) { this.liveView = enable; return this; }
        public VisionPortal build() { return new VisionPortal(camera, resolution, new ArrayList<>(processors)); }
    }
}
