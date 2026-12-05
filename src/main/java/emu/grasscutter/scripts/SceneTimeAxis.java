package emu.grasscutter.scripts;

import emu.grasscutter.scripts.constants.EventType;
import emu.grasscutter.scripts.data.ScriptArgs;
import java.util.*;
import lombok.Getter;

/** Calls EVENT_TIME_AXIS_PASS at each of its points. The event says which point it is, from 1. */
public final class SceneTimeAxis {
    private final SceneScriptManager handle;
    @Getter private final int groupId;
    @Getter private final String identifier;
    private final long[] points;
    private final boolean loop;

    private Timer timer;
    private int next;
    /** How far the axis was when it last paused or passed a point. */
    private long position;

    private long startedAt;

    /**
     * @param points Milliseconds from the start of the axis, in order.
     */
    public SceneTimeAxis(
            SceneScriptManager handle, int groupId, String identifier, long[] points, boolean loop) {
        this.handle = handle;
        this.groupId = groupId;
        this.identifier = identifier;
        this.points = points;
        this.loop = loop;
    }

    /** Starts the axis, or continues it after a pause. */
    public synchronized void start() {
        if (this.timer != null || this.next >= this.points.length) return;
        this.timer = new Timer(true);
        this.startedAt = System.currentTimeMillis();
        this.scheduleNext();
    }

    public synchronized void pause() {
        if (this.timer == null) return;
        this.position += System.currentTimeMillis() - this.startedAt;
        this.stop();
    }

    public synchronized void stop() {
        if (this.timer != null) this.timer.cancel();
        this.timer = null;
    }

    private void scheduleNext() {
        var current = this.timer;
        current.schedule(
                new TimerTask() {
                    @Override
                    public void run() {
                        SceneTimeAxis.this.pass(current);
                    }
                },
                Math.max(0, this.points[this.next] - this.position));
    }

    private void pass(Timer current) {
        int point;
        synchronized (this) {
            if (this.timer != current) return; // It was stopped meanwhile.
            this.position = this.points[this.next];
            this.startedAt = System.currentTimeMillis();
            point = ++this.next;
            if (this.next == this.points.length && this.loop) {
                this.next = 0;
                this.position = 0;
            }
            if (this.next < this.points.length) this.scheduleNext();
            else this.stop();
        }
        this.handle.callEvent(
                new ScriptArgs(this.groupId, EventType.EVENT_TIME_AXIS_PASS, point)
                        .setEventSource(this.identifier));
    }
}
