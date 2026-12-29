package gr.aueb.delorean.chimp;

public class Dolphin32 {

    private int storedLeadingZeros = Integer.MAX_VALUE;
    private int storedVal = 0;
    private boolean first = true;
    private int size;
    private int lastXorValue = 0;
    private int significantBits = 0;
    private int v = 0;

    public final static int THRESHOLD = 5;  // 6 → 5

    public final static short[] leadingRepresentation = {0, 0, 0, 0, 0, 0, 0, 0,
            1, 1, 1, 1, 2, 2, 2, 2,
            3, 3, 4, 4, 5, 5, 6, 6,
            7, 7, 7, 7, 7, 7, 7, 7,
            7, 7, 7, 7, 7, 7, 7, 7,
            7, 7, 7, 7, 7, 7, 7, 7,
            7, 7, 7, 7, 7, 7, 7, 7,
            7, 7, 7, 7, 7, 7, 7, 7
    };

    public final static short[] leadingRound = {0, 0, 0, 0, 0, 0, 0, 0,
            8, 8, 8, 8, 12, 12, 12, 12,
            16, 16, 18, 18, 20, 20, 22, 22,
            24, 24, 24, 24, 24, 24, 24, 24,
            24, 24, 24, 24, 24, 24, 24, 24,
            24, 24, 24, 24, 24, 24, 24, 24,
            24, 24, 24, 24, 24, 24, 24, 24,
            24, 24, 24, 24, 24, 24, 24, 24
    };

    private OutputBitStream out;

    public Dolphin32() {
        out = new OutputBitStream(new byte[1000 * 10]);
        size = 0;
    }

    public void addValue(int value) {
        if (first) {
            writeFirst(value);
        } else {
            compressValue(value);
        }
    }

    public void addValue(float value) {
        if (first) {
            writeFirst(Float.floatToRawIntBits(value));
        } else {
            compressValue(Float.floatToRawIntBits(value));
        }
    }

    private void writeFirst(int value) {
        first = false;
        storedVal = value;
        out.writeInt(storedVal, 32);  // 64 → 32
        size += 32;
    }

    public void close() {
        addValue(Float.NaN);
        out.writeBit(false);
        out.flush();
    }

    private void compressValue(int value) {
        final int Flag1 = 24;
        final int Flag2 = 22;

        int lastsignificantBits = v;
        int xor = storedVal ^ value;

        if (xor == 0) {
            // Write 0
            out.writeBit(false);
            out.writeBit(false);
            size += 2;
            storedLeadingZeros = 33;  // 65 → 33
        } else {
            int leadingZeros = leadingRound[Integer.numberOfLeadingZeros(xor)];
            int trailingZeros = Integer.numberOfTrailingZeros(xor);

            if (trailingZeros > THRESHOLD) {
                out.writeBit(false);
                out.writeBit(true);
                out.writeInt(leadingRepresentation[leadingZeros], 3);  // 01+3

                if (leadingZeros >= 12) {
                    int significantBits = 32 - leadingZeros - trailingZeros;  // 64 → 32
                    if (significantBits == lastsignificantBits) {
                        out.writeInt(leadingRepresentation[Flag2], 3);  // 110+cbits=6
                        out.writeInt(xor >>> trailingZeros, significantBits);
                        size += 8 + significantBits;  // 2+3+3
                    } else {
                        if (xor == lastXorValue) {
                            out.writeInt(leadingRepresentation[Flag1], 3);  // 111=7
                            size += 8;  // 2+3+3
                        } else {
                            out.writeInt(significantBits, 5);  // 6 → 5
                            out.writeInt(xor >>> trailingZeros, significantBits);
                            size += 10 + significantBits;  // 2+3+5
                        }
                    }
                    storedLeadingZeros = 33;  // 65 → 33
                } else if (leadingZeros == 0) {
                    // Get the highest 2 bits of xor value
                    int highBits = xor >>> 30;  // 62 → 30
                    if (highBits == 0) {
                        // Case 00
                        out.writeBit(false);
                        out.writeBit(false);
                        // Write significant bits starting from the 3rd bit
                        int significantBits = 30 - trailingZeros;  // 62 → 30
                        if (significantBits < 0) significantBits = 0;

                        out.writeInt(significantBits, 5);  // 6 → 5
                        if (significantBits > 0) {
                            out.writeInt((xor >>> trailingZeros) & ((1 << significantBits) - 1), significantBits);
                        }
                        size += 2 + 3 + 2 + 5 + significantBits;  // 6 → 5
                    } else {
                        // Cases 01, 10, 11
                        // Check if there are 5 zeros after the first 2 bits
                        boolean hasFiveZeros = ((xor >>> 25) & 0x1F) == 0;  // 55→25, 0x7F→0x1F

                        // Write the 2 high bits
                        out.writeBit((highBits & 2) != 0);
                        out.writeBit((highBits & 1) != 0);

                        // Write whether there are 5 zeros after the high bits
                        out.writeBit(hasFiveZeros);

                        if (hasFiveZeros) {
                            // Write significant bits starting from the 8th bit
                            int significantBits = 25 - trailingZeros;  // 55 → 25
                            if (significantBits < 0) significantBits = 0;

                            out.writeInt(significantBits, 5);  // 6 → 5
                            if (significantBits > 0) {
                                out.writeInt((xor >>> trailingZeros) & ((1 << significantBits) - 1), significantBits);
                            }
                            size += 2 + 3 + 2 + 1 + 5 + significantBits;
                        } else {
                            // Write significant bits starting from the 3rd bit
                            int significantBits = 30 - trailingZeros;  // 62 → 30
                            if (significantBits < 0) significantBits = 0;

                            out.writeInt(significantBits, 5);  // 6 → 5
                            if (significantBits > 0) {
                                out.writeInt((xor >>> trailingZeros) & ((1 << significantBits) - 1), significantBits);
                            }
                            size += 2 + 3 + 2 + 1 + 5 + significantBits;
                        }
                    }
                    storedLeadingZeros = 0;
                } else {
                    int significantBits = 32 - leadingZeros - trailingZeros;  // 64 → 32
                    if (significantBits < 0) significantBits = 0;

                    out.writeInt(significantBits, 5);  // 6 → 5
                    if (significantBits > 0) {
                        out.writeInt(xor >>> trailingZeros, significantBits);
                    }
                    size += 2 + 3 + 5 + significantBits;
                    storedLeadingZeros = 33;  // 65 → 33
                }
                v = significantBits;
            } else if (leadingZeros == storedLeadingZeros) {  // 10
                out.writeBit(true);
                out.writeBit(false);
                int significantBits = 32 - leadingZeros;  // 64 → 32
                out.writeInt(xor, significantBits);
                size += 2 + significantBits;
                v = significantBits;
            } else {
                storedLeadingZeros = leadingZeros;  // 更新前导零数
                int significantBits;
                out.writeBit(true);
                out.writeBit(true);
                out.writeInt(leadingRepresentation[leadingZeros], 3);

                if (leadingRepresentation[leadingZeros] == 0) {
                    int tmp = xor >>> 30;  // 62 → 30
                    if (tmp == 0) {
                        out.writeBit(false);
                        out.writeBit(false);
                        significantBits = 32 - leadingZeros - 2;  // 64 → 32
                        out.writeInt(xor, significantBits);
                        size += 7 + significantBits;
                    } else if (tmp == 1) {
                        out.writeBit(false);
                        out.writeBit(true);
                        int tmp1 = xor >>> 25;  // 55 → 25
                        tmp1 = tmp1 & 0x1F;  // 0x7F → 0x1F
                        if (tmp1 == 0) {
                            out.writeBit(true);
                            significantBits = 32 - leadingZeros - 7;  // 64-9 → 32-7
                            out.writeInt(xor, significantBits);
                            size += 8 + significantBits;
                        } else {
                            out.writeBit(false);
                            significantBits = 32 - leadingZeros - 2;  // 64 → 32
                            out.writeInt(xor, significantBits);
                            size += 8 + significantBits;
                        }
                    } else if (tmp == 2) {
                        out.writeBit(true);
                        out.writeBit(false);
                        int tmp1 = xor >>> 25;  // 55 → 25
                        tmp1 = tmp1 & 0x1F;  // 0x7F → 0x1F
                        if (tmp1 == 0) {
                            out.writeBit(true);
                            significantBits = 32 - leadingZeros - 7;  // 64-9 → 32-7
                            out.writeInt(xor, significantBits);
                            size += 8 + significantBits;
                        } else {
                            out.writeBit(false);
                            significantBits = 32 - leadingZeros - 2;  // 64 → 32
                            out.writeInt(xor, significantBits);
                            size += 8 + significantBits;
                        }
                    } else {
                        out.writeBit(true);
                        out.writeBit(true);
                        int tmp1 = xor >>> 25;  // 55 → 25
                        tmp1 = tmp1 & 0x1F;  // 0x7F → 0x1F
                        if (tmp1 == 0) {
                            out.writeBit(true);
                            significantBits = 32 - leadingZeros - 7;  // 64-9 → 32-7
                            out.writeInt(xor, significantBits);
                            size += 8 + significantBits;
                        } else {
                            out.writeBit(false);
                            significantBits = 32 - leadingZeros - 2;  // 64 → 32
                            out.writeInt(xor, significantBits);
                            size += 8 + significantBits;
                        }
                    }
                } else {
                    significantBits = 32 - leadingZeros;  // 64 → 32
                    out.writeInt(xor, significantBits);
                    size += 5 + significantBits;
                }
                v = significantBits;
            }
        }
        storedVal = value;
        lastXorValue = xor;
    }

    public int getSize() {
        return size;
    }

    public byte[] getOut() {
        return out.buffer;
    }
}