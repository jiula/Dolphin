package gr.aueb.delorean.chimp;

public class AlterACTF {

    private int storedLeadingZeros = Integer.MAX_VALUE;
    private long storedVal = 0;
    private boolean first = true;
    private int size;
    private long lastXorValue = 0;
    private int significantBits = 0;
    private int v = 0;
    public final static int THRESHOLD = 6;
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

    // We should have access to the series?
    public AlterACTF() {
        out = new OutputBitStream(new byte[1000*10]);
        size = 0;
    }

    /**
     * Adds a new long value to the series. Note, values must be inserted in order.
     *
     * @param value next floating point value in the series
     */
    public void addValue(long value) {
        if(first) {
            writeFirst(value);
        } else {
            compressValue(value);
        }
    }

    /**
     * Adds a new double value to the series. Note, values must be inserted in order.
     *
     * @param value next floating point value in the series
     */
    public void addValue(double value) {
        if(first) {
            writeFirst(Double.doubleToRawLongBits(value));
        } else {
            compressValue(Double.doubleToRawLongBits(value));
        }
    }

    private void writeFirst(long value) {
        first = false;
        storedVal = value;
        out.writeLong(storedVal, 64);
        size += 64;
    }

    /**
     * Closes the block and writes the remaining stuff to the BitOutput.
     */
    public void close() {
        addValue(Double.NaN);
        out.writeBit(false);
        out.flush();
    }
    private void compressValue(long value) {

        final int Flag1 = 24;

        final int Flag2 = 22;
        int lastsignificantBits = v;
        long xor = storedVal ^ value;
        if (xor == 0) {
            // Write 0
            out.writeBit(false);
            out.writeBit(false);
            size += 2;
            storedLeadingZeros = 65;
        } else {
            int leadingZeros = leadingRound[Long.numberOfLeadingZeros(xor)];
            int trailingZeros = Long.numberOfTrailingZeros(xor);

            if (trailingZeros > THRESHOLD) {
//                int lastsignificantBits = significantBits;////////////////////////////////////////////////////////
                out.writeBit(false);
                out.writeBit(true);
                out.writeInt(leadingRepresentation[leadingZeros], 3);//01+3
                if (leadingZeros >= 12) {
                    int significantBits = 64 - leadingZeros - trailingZeros;
                    if (significantBits == lastsignificantBits) {
                        out.writeInt(leadingRepresentation[Flag2], 3);//110+cbits=6
                        out.writeLong(xor >>> trailingZeros, significantBits);
                        size += 8 + significantBits;//2+3+3
                    } else {
                        if (xor == lastXorValue) {///////////////////////////////
                            out.writeInt(leadingRepresentation[Flag1], 3);//111=7
                            size += 3;
                        }else {/////////////////////////////////
                            out.writeInt(significantBits, 6);
                            out.writeLong(xor >>> trailingZeros, significantBits); // Store the meaningful bits of XOR
                            size += 11 + significantBits;//2+3+3+6
                        }
                    }///////////////////////////////
                    storedLeadingZeros = 65;
                }
                else if (leadingZeros == 0) {
                    // Get the highest 2 bits of xor value
                    long highBits = xor >>> 62;
                    if (highBits == 0) {
                        // Case 00
                        out.writeBit(false);
                        out.writeBit(false);
                        // Write significant bits starting from the 3rd bit
                        int significantBits = 62 - trailingZeros;
                        // 确保significantBits不为负
                        if (significantBits < 0) significantBits = 0;

                        out.writeInt(significantBits, 6); // 写入有效位数量
                        if (significantBits > 0) {
                            out.writeLong((xor >>> trailingZeros) & ((1L << significantBits) - 1), significantBits);
                        }
                        size += 2 + 3 + 2 + 6 + significantBits; // 01 + 3bits + 00 + 6bits + significantBits
                    } else {
                        // Cases 01, 10, 11
                        // Check if there are 6 zeros after the first 2 bits
                        boolean hasSixTrailingZeros = ((xor >>> 55) & 0x7F) == 0;

                        // Write the 2 high bits
                        out.writeBit((highBits & 2) != 0);
                        out.writeBit((highBits & 1) != 0);

                        // Write whether there are 6 trailing zeros after the high bits
                        out.writeBit(hasSixTrailingZeros);

                        if (hasSixTrailingZeros) {
                            // Write significant bits starting from the 8th bit
                            int significantBits = 55 - trailingZeros;
                            // 确保significantBits不为负
                            if (significantBits < 0) significantBits = 0;

                            out.writeInt(significantBits, 6); // 写入有效位数量
                            if (significantBits > 0) {
                                out.writeLong((xor >>> trailingZeros) & ((1L << significantBits) - 1), significantBits);
                            }
                            size += 2 + 3 + 2 + 1 + 6 + significantBits; // 01 + 3bits + 2bits + 1bit + 6bits + significantBits
                        } else {
                            // Write significant bits starting from the 3rd bit
                            int significantBits = 62 - trailingZeros;
                            // 确保significantBits不为负
                            if (significantBits < 0) significantBits = 0;

                            out.writeInt(significantBits, 6); // 写入有效位数量
                            if (significantBits > 0) {
                                out.writeLong((xor >>> trailingZeros) & ((1L << significantBits) - 1), significantBits);
                            }
                            size += 2 + 3 + 2 + 1 + 6 + significantBits; // 01 + 3bits + 2bits + 1bit + 6bits + significantBits
                        }
                    }
                    storedLeadingZeros = 0;
                } else {
                    int significantBits = 64 - leadingZeros - trailingZeros;
                    // 确保significantBits不为负
                    if (significantBits < 0) significantBits = 0;

                    out.writeInt(significantBits, 6);
                    if (significantBits > 0) {
                        out.writeLong(xor >>> trailingZeros, significantBits);
                    }
                    size += 2 + 3 + 6 + significantBits; // 01 + 3bits + 6bits + significantBits
                    storedLeadingZeros = 65;
                }
                v = significantBits;
            } else if (leadingZeros == storedLeadingZeros) {//10
                out.writeBit(true);
                out.writeBit(false);
                int significantBits = 64 - leadingZeros;
                out.writeLong(xor, significantBits);
                size += 2 + significantBits;
                v = significantBits;
            }  else {
                storedLeadingZeros = leadingZeros;//更新前导零数
                int significantBits;
                out.writeBit(true);
                out.writeBit(true);
                out.writeInt(leadingRepresentation[leadingZeros], 3);
                if (leadingRepresentation[leadingZeros] == 0) {
                    long tmp = xor >>> 62;
                    if (tmp == 0) {
                        out.writeBit(false);
                        out.writeBit(false);
                        significantBits = 64 - leadingZeros - 2;
                        out.writeLong(xor, significantBits);
                        size += 7 + significantBits;
                    } else if (tmp == 1) {
                        out.writeBit(false);
                        out.writeBit(true);
                        long tmp1 = xor >>> 55;
                        tmp1 = tmp1 & 0x7F;
                        if (tmp1 == 0) {
                            out.writeBit(true);
                            significantBits = 64 - leadingZeros - 9;
                            out.writeLong(xor, significantBits);
                            size += 8 + significantBits;
                        } else {
                            out.writeBit(false);
                            significantBits = 64 - leadingZeros - 2;
                            out.writeLong(xor, significantBits); // Store the meaningful bits of XOR
                            size += 8 + significantBits;
                        }
                    } else if (tmp == 2) {
                        out.writeBit(true);
                        out.writeBit(false);
                        long tmp1 = xor >>> 55;
                        tmp1 = tmp1 & 0x7F;
                        if (tmp1 == 0) {
                            out.writeBit(true);
                            significantBits = 64 - leadingZeros - 9;
                            out.writeLong(xor, significantBits);
                            size += 8 + significantBits;
                        } else {
                            out.writeBit(false);
                            significantBits = 64 - leadingZeros - 2;
                            out.writeLong(xor, significantBits); // Store the meaningful bits of XOR
                            size += 8 + significantBits;
                        }
                    } else {
                        out.writeBit(true);
                        out.writeBit(true);
                        long tmp1 = xor >>> 55;
                        tmp1 = tmp1 & 0x7F;
                        if (tmp1 == 0) {
                            out.writeBit(true);
                            significantBits = 64 - leadingZeros - 9;
                            out.writeLong(xor, significantBits);
                            size += 8 + significantBits;
                        } else {
                            out.writeBit(false);
                            significantBits = 64 - leadingZeros - 2;
                            out.writeLong(xor, significantBits); // Store the meaningful bits of XOR
                            size += 8 + significantBits;//11+000+11+0
                        }
                    }
                } else {
                    significantBits = 64 - leadingZeros;
                    out.writeLong(xor, significantBits);
                    size += 5 + significantBits;//控制两位+前导3}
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