package javax.microedition.media.control;

import javax.microedition.media.Control;

public interface MIDIControl extends Control {
        int NOTE_ON = 0x90;
        int NOTE_OFF = 0x80;
        int CONTROL_CHANGE = 0xB0;
        int PROGRAM_CHANGE = 0xC0;
        int BANK_SELECT_MSB = 0x00;
        int BANK_SELECT_LSB = 0x20;

        boolean isBankQuerySupported();

        int[] getBankList(boolean custom);

        int[] getProgramList(int bank);

        String getProgramName(int bank, int program);

        String getKeyName(int bank, int program, int key);

        void setProgram(int bank, int program, boolean custom);

        int getProgram();

        int getBank();

        void setBank(int bank, boolean custom);

        void setVolume(int level);

        void noteOn(int key, int velocity);

        void noteOff(int key);

        void setChannelVolume(int channel, int level);

        void shortMidiEvent(int type, int data1, int data2);

        int longMidiEvent(byte[] data, int offset, int length);
}
