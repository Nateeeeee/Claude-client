package com.rewoundclient.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.logging.log4j.LogManager;
import paulscode.sound.SoundBuffer;
import paulscode.sound.codecs.CodecJOrbis;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Plays key sounds on its own thread, mixing overlapping ones into a single audio line.
 * Sounds are either Mechvibes packs (one long recording plus the times of each key) or
 * short tones made here.
 */
public class ClickSounds implements Runnable {

    private static final int RATE = 44100;
    private static final int CHUNK = RATE / 200;
    private static final String PATH = "/assets/rewoundclient/keysounds/";

    private static final class Request {
        private String sound;
        private String key;
        private boolean press;
        private float gain;
    }

    private static final class Voice {
        private Sample sample;
        private double at;
        private double end;
        private float gain;
    }

    /** Mono audio and how fast it should be stepped through. */
    private static final class Sample {
        private short[] data;
        private double step;
        /** Key name to {press start, press end, release start, release end} in samples; null for tones. */
        private Map<String, int[]> keys;
    }

    private final BlockingQueue<Request> requests = new LinkedBlockingQueue<Request>();
    private Thread thread;

    // Only touched by the sound thread.
    private final Map<String, Sample> loaded = new HashMap<String, Sample>();
    private final List<Voice> voices = new ArrayList<Voice>();
    private SourceDataLine line;

    /**
     * Queues a sound. The name is a pack folder or a tone; key is the web name of the key,
     * such as KeyW, and only matters to packs. A null key just loads the sound.
     */
    public synchronized void play(String sound, String key, boolean press, float gain) {
        if (thread == null) {
            thread = new Thread(this, "Rewound sounds");
            thread.setDaemon(true);
            thread.start();
        }
        Request request = new Request();
        request.sound = sound;
        request.key = key;
        request.press = press;
        request.gain = gain;
        requests.add(request);
    }

    @Override
    public void run() {
        byte[] out = new byte[CHUNK * 2];
        try {
            AudioFormat format = new AudioFormat(RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(format);
            // A short buffer keeps the delay after a key press small.
            line.open(format, RATE / 25 * 2);
            line.start();
            while (true) {
                Request request = voices.isEmpty() ? requests.take() : requests.poll();
                while (request != null) {
                    start(request);
                    request = requests.poll();
                }
                if (!voices.isEmpty()) {
                    mix(out);
                    line.write(out, 0, out.length);
                }
            }
        } catch (Exception e) {
            LogManager.getLogger("Rewound").error("Key sounds are unavailable", e);
        }
    }

    private void start(Request request) {
        Sample sample = loaded.get(request.sound);
        if (sample == null) {
            try {
                sample = request.sound.indexOf('-') >= 0 ? pack(request.sound) : tone(request.sound);
            } catch (Exception e) {
                LogManager.getLogger("Rewound").error("Could not load key sound " + request.sound, e);
                sample = tone("Thock");
            }
            loaded.put(request.sound, sample);
        }
        if (request.key == null || voices.size() > 24) {
            return;
        }
        Voice voice = new Voice();
        voice.sample = sample;
        voice.gain = request.gain;
        if (sample.keys == null) {
            if (!request.press) {
                return;
            }
            voice.end = sample.data.length;
        } else {
            int[] times = sample.keys.get(request.key);
            if (times == null) {
                times = sample.keys.get("KeyA");
            }
            if (times == null) {
                return;
            }
            voice.at = times[request.press ? 0 : 2];
            voice.end = Math.min(sample.data.length, times[request.press ? 1 : 3]);
        }
        voices.add(voice);
    }

    private void mix(byte[] out) {
        float[] sum = new float[CHUNK];
        for (Iterator<Voice> it = voices.iterator(); it.hasNext(); ) {
            Voice voice = it.next();
            for (int i = 0; i < CHUNK && voice.at < voice.end; i++) {
                sum[i] += voice.sample.data[(int) voice.at] * voice.gain;
                voice.at += voice.sample.step;
            }
            if (voice.at >= voice.end) {
                it.remove();
            }
        }
        for (int i = 0; i < CHUNK; i++) {
            int value = (int) Math.max(-32768, Math.min(32767, sum[i]));
            out[i * 2] = (byte) value;
            out[i * 2 + 1] = (byte) (value >> 8);
        }
    }

    /** Decodes a pack with the Ogg reader Minecraft already ships. */
    private static Sample pack(String name) throws Exception {
        CodecJOrbis codec = new CodecJOrbis();
        codec.reverseByteOrder(false);
        if (!codec.initialize(ClickSounds.class.getResource(PATH + name + "/sound.ogg"))) {
            throw new IllegalStateException("Cannot read the recording");
        }
        SoundBuffer buffer = codec.readAll();
        codec.cleanup();
        AudioFormat format = buffer.audioFormat;
        int channels = format.getChannels();
        byte[] bytes = buffer.audioData;
        Sample sample = new Sample();
        sample.data = new short[bytes.length / (2 * channels)];
        int high = format.isBigEndian() ? 0 : 1;
        for (int i = 0; i < sample.data.length; i++) {
            int total = 0;
            for (int c = 0; c < channels; c++) {
                int at = (i * channels + c) * 2;
                total += (short) (bytes[at + high] << 8 | bytes[at + 1 - high] & 255);
            }
            sample.data[i] = (short) (total / channels);
        }
        sample.step = format.getSampleRate() / (double) RATE;
        sample.keys = new HashMap<String, int[]>();
        InputStream stream = ClickSounds.class.getResourceAsStream(PATH + name + "/config.json");
        try {
            JsonObject definitions = new JsonParser().parse(new InputStreamReader(stream, "UTF-8"))
                    .getAsJsonObject().getAsJsonObject("definitions");
            for (Map.Entry<String, com.google.gson.JsonElement> entry : definitions.entrySet()) {
                JsonArray timing = entry.getValue().getAsJsonObject().getAsJsonArray("timing");
                int[] times = new int[4];
                for (int i = 0; i < 4; i++) {
                    // A key without its own release sound gets silence.
                    times[i] = i / 2 < timing.size() ? (int) (timing.get(i / 2).getAsJsonArray()
                            .get(i % 2).getAsDouble() / 1000.0 * format.getSampleRate()) : 0;
                }
                sample.keys.put(entry.getKey(), times);
            }
        } finally {
            stream.close();
        }
        return sample;
    }

    /** A tone that dies away quickly, some with a touch of noise on top. */
    private static Sample tone(String style) {
        short[] data = new short[RATE * 55 / 1000];
        Random random = new Random(7);
        double phase = 0;
        double smooth = 0;
        for (int i = 0; i < data.length; i++) {
            double t = i / (double) RATE;
            smooth += (random.nextDouble() * 2 - 1 - smooth) * 0.35;
            double frequency;
            double decay;
            double noise;
            if ("Click".equals(style)) {
                frequency = 2300;
                decay = 0.004;
                noise = 0.5 * Math.exp(-t / 0.0025);
            } else if ("Pop".equals(style)) {
                frequency = 320 + 420 * Math.exp(-t / 0.012);
                decay = 0.012;
                noise = 0;
            } else if ("Soft".equals(style)) {
                frequency = 880;
                decay = 0.011;
                noise = 0;
            } else {
                frequency = 150 + 130 * Math.exp(-t / 0.008);
                decay = 0.013;
                noise = 0.9 * Math.exp(-t / 0.0035);
            }
            phase += Math.PI * 2 * frequency / RATE;
            // A short fade in and out keeps the ends from crackling.
            double edge = Math.min(1.0, Math.min(t / 0.0012, (data.length - i) / (RATE * 0.005)));
            double value = (Math.sin(phase) * Math.exp(-t / decay) + smooth * noise) * edge * 0.45;
            data[i] = (short) (Math.max(-1.0, Math.min(1.0, value)) * 32767);
        }
        Sample sample = new Sample();
        sample.data = data;
        sample.step = 1.0;
        return sample;
    }
}
