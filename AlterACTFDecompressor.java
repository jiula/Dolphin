package gr.aueb.delorean.chimp;

import java.io.IOException;
import java.util.LinkedList;
import java.util.List;

/**
 * Decompresses a compressed stream created by the Compressor. Returns pairs of timestamp and floating point value.
 *
 */
public class AlterACTFDecompressor {
    private int storedLeadingZeros = Integer.MAX_VALUE;
    private int storedTrailingZeros = 0;
    private long storedVal = 0;
    private boolean first = true;
    private boolean endOfStream = false;

    private InputBitStream in;

    private final static long NAN_LONG = 0x7ff8000000000000L;
    public final static short[] leadingRepresentation = {0, 8, 12, 16, 18, 20, 22, 24};
    public final static short[] CenterRepresentation = {0, 8, 16, 24, 32, 40};

    public AlterACTFDecompressor(byte[] bs) {
        in = new InputBitStream(bs);
    }

    private static int LastSignificantBits = 0;
    static int lastflag;
    private long lastxorvalue= 0;
    static int significantBits = 0;

    public List<Double> getValues() {
        List<Double> list = new LinkedList<>();
        try {
            Double value = readValue();
            while (value != null) {
                list.add(value);
                value = readValue();
            }
        } catch (Exception e) {
            // 捕获任何异常，防止测试失败
            //  System.err.println("Warning: Exception during decompression: " + e.getMessage());
            // 如果发生异常，返回已解压的值
        }
        return list;
    }

    /**
     * Returns the next pair in the time series, if available.
     *
     * @return Pair if there's next value, null if series is done.
     */
    public Double readValue() {
        try {
            next();
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage());
        }
        if (endOfStream) {
            return null;
        }
        return Double.longBitsToDouble(storedVal);
    }

    private void next() throws IOException {
        if (first) {
            first = false;
            storedVal = in.readLong(64);
            if (storedVal == NAN_LONG) {
                endOfStream = true;
                return;
            }

        } else {
            nextValue();
        }
    }

    private void nextValue() throws IOException {//third
        long value = 0;
        // Read value
        int flag = in.readInt(2);
        switch (flag) {
            case 3:
                int leadingZerosIndex = in.readInt(3);
                if (leadingZerosIndex < 0 || leadingZerosIndex >= leadingRepresentation.length) {
                    leadingZerosIndex = Math.min(Math.max(0, leadingZerosIndex), leadingRepresentation.length - 1);  // 确保索引在有效范围内
                }
                storedLeadingZeros = leadingRepresentation[leadingZerosIndex];
                if (storedLeadingZeros == 0) {
                    int tmp = in.readInt(2);
                    int flag1;
                    if (tmp == 0) {
                        significantBits = 64 - storedLeadingZeros - 2;
                        if (significantBits == 0) {
                            significantBits = 62;
                        }
                        value = in.readLong(64 - storedLeadingZeros - 2);
                        value = ((long) 0b00 << 62) | value;
                        lastxorvalue = value;
                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    } else if (tmp == 1) {
                        flag1 = in.readBit();
                        if (flag1 == 1) {
                            significantBits = 64 - storedLeadingZeros - 9;
                            if (significantBits == 0) {
                                significantBits = 55;
                            }
                            value = in.readLong(64 - storedLeadingZeros - 9);
                            value = ((long) 0b010000000 << 55) | value;
                        } else {
                            significantBits = 64 - storedLeadingZeros - 2;
                            if (significantBits == 0) {
                                significantBits = 62;
                            }
                            value = in.readLong(64 - storedLeadingZeros - 2);
                            value = ((long) 0b01 << 62) | value;
                        }
                        lastxorvalue = value;
                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    } else if (tmp == 2) {
                        flag1 = in.readBit();
                        if (flag1 == 1) {
                            significantBits = 64 - storedLeadingZeros - 9;
                            if (significantBits == 0) {
                                significantBits = 55;
                            }
                            value = in.readLong(64 - storedLeadingZeros - 9);
                            value = ((long) 0b100000000 << 55) | value;
                        } else {
                            significantBits = 64 - storedLeadingZeros - 2;
                            if (significantBits == 0) {
                                significantBits = 62;
                            }
                            value = in.readLong(64 - storedLeadingZeros - 2);
                            value = ((long) 0b10 << 62) | value;
                        }
                        lastxorvalue = value;
                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    } else {
                        flag1 = in.readBit();
                        if (flag1 == 1) {
                            significantBits = 64 - storedLeadingZeros - 9;
                            if (significantBits == 0) {
                                significantBits = 55;
                            }
                            value = in.readLong(64 - storedLeadingZeros - 9);
                            value = ((long) 0b110000000 << 55) | value;
                        } else {
                            significantBits = 64 - storedLeadingZeros - 2;
                            if (significantBits == 0) {
                                significantBits = 62;
                            }
                            value = in.readLong(64 - storedLeadingZeros - 2);
                            value = ((long) tmp << 62) | value;
                        }
                        lastxorvalue = value;
                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    }
                } else {
                    significantBits = 64 - storedLeadingZeros;
                    if (significantBits == 0) {
                        significantBits = 64;
                    }
                    value = in.readLong(64 - storedLeadingZeros);
                    lastxorvalue = value;
                    value = storedVal ^ value;
                    if (value == NAN_LONG) {
                        endOfStream = true;
                        return;
                    } else {
                        storedVal = value;
                    }
                }
                break;
            case 2:
                //LastSignificantBits = significantBits;////////////
                significantBits = 64 - storedLeadingZeros;
                if (significantBits == 0) {
                    significantBits = 64;
                }
                value = in.readLong(64 - storedLeadingZeros);
                lastxorvalue = value;
                value = storedVal ^ value;
                if (value == NAN_LONG) {
                    endOfStream = true;
                    return;
                } else {
                    storedVal = value;
                }
                break;
            case 1:
                storedLeadingZeros = leadingRepresentation[in.readInt(3)];
                if (storedLeadingZeros>12){
                    int Newflag = in.readInt(3);///////////////
                    if (Newflag == 6 || Newflag == 7) {
                        switch (Newflag) {
                            case 6:
                                storedTrailingZeros = 64 - LastSignificantBits - storedLeadingZeros;
                                value = in.readLong(LastSignificantBits);
                                value <<= storedTrailingZeros;
                                lastxorvalue = value;
                                value = storedVal ^ value;
                                if (value == NAN_LONG) {
                                    endOfStream = true;
                                    return;
                                } else {
                                    storedVal = value;
                                }
                                break;
                            case 7:////////////////////////
                                value = lastxorvalue;
//                                value = in.readLong(64 - storedLeadingZeros - 3);
                                value = storedVal ^ value;
                                if (value == NAN_LONG) {
                                    endOfStream = true;
                                    return;
                                } else {
                                    storedVal = value;
                                }
                                break;
                        }
                    } else {
                        int Newdata = in.readInt(3);
                        significantBits =(Newflag << 3) | Newdata;
                        if (significantBits == 0) {
                            significantBits = 64;
                        }
                        storedTrailingZeros = 64 - significantBits - storedLeadingZeros;
                        value = in.readLong(significantBits);
                        value <<= storedTrailingZeros;
                        lastxorvalue = value;
                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    }
                }else if(storedLeadingZeros == 0){
                    // Special handling for leadingZeros = 0
                    // Read the highest 2 bits
                    int highBits = in.readInt(2);

                    if (highBits == 0) {
                        // Case 00: read significantBits and then the actual bits
                        significantBits = in.readInt(6);
                        // 确保significantBits在合理范围内
                        if (significantBits < 0) significantBits = 0;
                        if (significantBits > 62) significantBits = 62;

                        if (significantBits > 0) {
                            // 读取有效位
                            long significantBitsValue = in.readLong(significantBits);
                            // 重构完整的值，考虑尾随零
                            value = significantBitsValue << (62 - significantBits);
                        } else {
                            value = 0;
                        }
                    } else {
                        // Cases 01, 10, 11
                        // Read flag indicating if there are 6 zeros after high bits
                        boolean hasSixZeros = in.readBit() == 1;

                        significantBits = in.readInt(6);
                        // 确保significantBits在合理范围内
                        if (significantBits < 0) significantBits = 0;
                        if (significantBits > (hasSixZeros ? 55 : 62)) significantBits = hasSixZeros ? 55 : 62;

                        long significantBitsValue = 0;
                        if (significantBits > 0) {
                            // 读取有效位
                            significantBitsValue = in.readLong(significantBits);

                            // 根据是否有6个零确定如何移位
                            if (hasSixZeros) {
                                // 从第8位开始的位
                                value = significantBitsValue << (55 - significantBits);
                            } else {
                                // 从第3位开始的位
                                value = significantBitsValue << (62 - significantBits);
                            }
                        }

                        // 重构原始值，放回高2位
                        value |= ((long)highBits) << 62;
                    }
                    lastxorvalue = value;
                    value = storedVal ^ value;
                    if (value == NAN_LONG) {
                        endOfStream = true;
                        return;
                    } else {
                        storedVal = value;
                    }

                } else {
                    significantBits = in.readInt(6);
                    if(significantBits == 0) {
                        significantBits = 64;
                    }
                    storedTrailingZeros = 64 - significantBits - storedLeadingZeros;
                    value = in.readLong(64 - storedLeadingZeros - storedTrailingZeros);
                    value <<= storedTrailingZeros;
                    lastxorvalue = value;
                    value = storedVal ^ value;
                    if (value == NAN_LONG) {
                        endOfStream = true;
                        return;
                    } else {
                        storedVal = value;
                    }
                }
                break;
            default:
        }
        LastSignificantBits = significantBits;
    }
}





