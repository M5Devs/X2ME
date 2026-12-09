package javax.microedition.lcdui;

import javax.microedition.media.Manager;

public class AlertType {
        public static final AlertType ALARM = new AlertType("Alarm", 72, 250);
        public static final AlertType CONFIRMATION = new AlertType("Confirm", 76, 120);
        public static final AlertType ERROR = new AlertType("Error", 48, 300);
        public static final AlertType INFO = new AlertType("Info", 72, 150);
        public static final AlertType WARNING = new AlertType("Warning", 60, 250);

        private final String name;
        private final int note;
        private final int duration;

        public AlertType() {
                this("Info", 72, 150);
        }

        private AlertType(String name, int note, int duration) {
                this.name = name;
                this.note = note;
                this.duration = duration;
        }

        String getName() {
                return name;
        }

        public boolean playSound(Display display) {
                try {
                        Manager.playTone(note, duration, 80);
                        return true;
                } catch (Throwable t) {
                        return false;
                }
        }
}
