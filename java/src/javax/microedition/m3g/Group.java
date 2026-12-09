/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

import java.util.Vector;

public class Group extends Node {
        private final Vector children = new Vector();

        public Group() {
        }

        public void addChild(Node child) {
                if (child == null) {
                        throw new NullPointerException();
                }
                if (child.parent != null) {
                        throw new IllegalArgumentException("node already has a parent");
                }
                child.parent = this;
                children.addElement(child);
        }

        public void removeChild(Node child) {
                if (child != null && children.removeElement(child)) {
                        child.parent = null;
                }
        }

        public Node getChild(int index) {
                return (Node) children.elementAt(index);
        }

        public int getChildCount() {
                return children.size();
        }

        public void removeAllChildren() {
                while (!children.isEmpty()) {
                        Node child = (Node) children.elementAt(children.size() - 1);
                        child.parent = null;
                        children.removeElementAt(children.size() - 1);
                }
        }

        @Override
        public Object3D find(int userID) {
                Object3D found = super.find(userID);
                if (found != null) {
                        return found;
                }
                for (int i = 0; i < children.size(); i++) {
                        found = ((Object3D) children.elementAt(i)).find(userID);
                        if (found != null) {
                                return found;
                        }
                }
                return null;
        }

        public boolean pick(int scope, float x, float y, Camera camera, RayIntersection ri) {
                return false;
        }

        public boolean pick(int scope, float x, float y, float z, Camera camera, RayIntersection ri) {
                return false;
        }

        @Override
        public int getReferences(Object3D[] references) {
                int count = children.size();
                if (references != null) {
                        for (int i = 0; i < count && i < references.length; i++) {
                                references[i] = (Object3D) children.elementAt(i);
                        }
                }
                return count;
        }
}
