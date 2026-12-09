/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

import java.util.Vector;

public abstract class Object3D {
        static int nextId = 1;
        final int id = nextId++;
        int userID;
        private Object userObject;
        private Vector animationTracks;

        Object3D() {
        }

        public final Object3D duplicate() {
                // M3G duplicate() is only used by editors; keep a portable
                // shallow reference instead of failing on a native handle.
                return this;
        }

        public int getReferences(Object3D[] references) {
                return 0;
        }

        public void setUserID(int userID) {
                this.userID = userID;
        }

        public int getUserID() {
                return userID;
        }

        public Object3D find(int userID) {
                return this.userID == userID ? this : null;
        }

        public void addAnimationTrack(AnimationTrack animationTrack) {
                if (animationTrack == null) {
                        throw new NullPointerException();
                }
                if (animationTracks == null) {
                        animationTracks = new Vector();
                }
                animationTracks.addElement(animationTrack);
        }

        public AnimationTrack getAnimationTrack(int index) {
                if (animationTracks == null) {
                        throw new IndexOutOfBoundsException();
                }
                return (AnimationTrack) animationTracks.elementAt(index);
        }

        public void removeAnimationTrack(AnimationTrack animationTrack) {
                if (animationTracks != null) {
                        animationTracks.removeElement(animationTrack);
                }
        }

        public int getAnimationTrackCount() {
                return animationTracks == null ? 0 : animationTracks.size();
        }

        public final int animate(int time) {
                return 0;
        }

        public void setUserObject(Object obj) {
                userObject = obj;
        }

        public Object getUserObject() {
                return userObject;
        }
}
