/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package javax.microedition.m3g;

public class AnimationController extends Object3D {
        private float speed = 1f;
        private float weight = 1f;
        private int activeIntervalStart;
        private int activeIntervalEnd = -1;
        private float referenceSequenceTime;
        private int referenceWorldTime;

        public AnimationController() {
        }

        public void setActiveInterval(int start, int end) {
                activeIntervalStart = start;
                activeIntervalEnd = end;
        }

        public int getActiveIntervalStart() { return activeIntervalStart; }
        public int getActiveIntervalEnd() { return activeIntervalEnd; }
        public void setSpeed(float speed, int worldTime) { this.speed = speed; this.referenceWorldTime = worldTime; }
        public float getSpeed() { return speed; }
        public void setPosition(float sequenceTime, int worldTime) { referenceSequenceTime = sequenceTime; referenceWorldTime = worldTime; }
        public float getPosition(int worldTime) { return referenceSequenceTime + speed * (worldTime - referenceWorldTime); }
        public void setWeight(float weight) { this.weight = weight; }
        public float getWeight() { return weight; }
}
