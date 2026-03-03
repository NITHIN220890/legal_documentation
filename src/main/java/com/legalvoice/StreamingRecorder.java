package com.legalvoice;

import javax.sound.sampled.*;
import java.io.*;
import java.util.function.Consumer;

public class StreamingRecorder {

    private TargetDataLine line;
    private boolean running = false;

    private final AudioFormat captureFormat =
            new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    44100.0f,
                    16,
                    2,       // Stereo capture (safe)
                    4,
                    44100.0f,
                    false
            );

    public void start(Consumer<File> onChunkReady) {

        running = true;

        new Thread(() -> {
            try {

                DataLine.Info info =
                        new DataLine.Info(TargetDataLine.class, captureFormat);

                if (!AudioSystem.isLineSupported(info)) {
                    System.out.println("Audio format not supported.");
                    return;
                }

                line = (TargetDataLine) AudioSystem.getLine(info);
                line.open(captureFormat);
                line.start();

                int chunkMillis = 3000; // 3 sec safer
                int bytesPerSecond =
                        (int) captureFormat.getSampleRate() *
                                captureFormat.getFrameSize();

                int chunkSize = (bytesPerSecond * chunkMillis) / 1000;

                byte[] buffer = new byte[chunkSize];

                while (running) {

                    int totalRead = 0;

                    while (totalRead < chunkSize && running) {
                        int read = line.read(
                                buffer,
                                totalRead,
                                chunkSize - totalRead
                        );
                        totalRead += read;
                    }

                    if (!running) break;

                    // Convert to MONO 16-bit
                    AudioFormat monoFormat =
                            new AudioFormat(
                                    44100.0f,
                                    16,
                                    1,     // Mono
                                    true,
                                    false
                            );

                    ByteArrayInputStream bais =
                            new ByteArrayInputStream(buffer);

                    AudioInputStream stereoStream =
                            new AudioInputStream(
                                    bais,
                                    captureFormat,
                                    buffer.length / captureFormat.getFrameSize()
                            );

                    AudioInputStream monoStream =
                            AudioSystem.getAudioInputStream(
                                    monoFormat,
                                    stereoStream
                            );

                    File tempFile = File.createTempFile("chunk_", ".wav");

                    AudioSystem.write(
                            monoStream,
                            AudioFileFormat.Type.WAVE,
                            tempFile
                    );

                    monoStream.close();
                    stereoStream.close();

                    Thread.sleep(80);

                    onChunkReady.accept(tempFile);
                }

                line.stop();
                line.close();

            } catch (Exception e) {
                e.printStackTrace();
                running = false;
            }
        }).start();
    }

    public void stop() {
        running = false;
    }
}