package com.legalvoice;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

public class AudioRecorder {

    private TargetDataLine line;
    private AudioFileFormat.Type fileType = AudioFileFormat.Type.WAVE;
    private Thread recordingThread;

    private AudioFormat getAudioFormat() {

        float sampleRate = 16000;   // Whisper prefers 16kHz
        int sampleSizeInBits = 16;
        int channels = 1;           // Mono
        boolean signed = true;
        boolean bigEndian = false;

        return new AudioFormat(sampleRate, sampleSizeInBits, channels, signed, bigEndian);
    }

    public void startRecording(File outputFile) throws LineUnavailableException {

        AudioFormat format = getAudioFormat();

        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("Microphone not supported");
        }

        line = (TargetDataLine) AudioSystem.getLine(info);
        line.open(format);
        line.start();

        recordingThread = new Thread(() -> {
            try {
                AudioSystem.write(new AudioInputStream(line), fileType, outputFile);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        recordingThread.start();
    }

    public void stopRecording() {

        if (line != null) {
            line.stop();
            line.close();
        }
    }
}