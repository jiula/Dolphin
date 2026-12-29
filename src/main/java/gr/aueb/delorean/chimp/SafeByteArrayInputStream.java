package gr.aueb.delorean.chimp;

import java.io.IOException;
import java.io.InputStream;

public class SafeByteArrayInputStream extends InputStream {
    private final byte[] data;
    private int position = 0;

    public SafeByteArrayInputStream(byte[] data) {
        this.data = data;
    }

    @Override
    public int read() throws IOException {
        if (position >= data.length) {
            return -1; // End of stream
        }
        return data[position++] & 0xFF;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        if (position >= data.length) {
            return -1;
        }

        int available = data.length - position;
        int toRead = Math.min(len, available);

        System.arraycopy(data, position, b, off, toRead);
        position += toRead;

        return toRead;
    }

    @Override
    public int available() throws IOException {
        return Math.max(0, data.length - position);
    }
}