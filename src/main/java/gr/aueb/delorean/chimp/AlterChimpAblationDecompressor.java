package gr.aueb.delorean.chimp;

import java.io.IOException;
import java.util.LinkedList;
import java.util.List;

/**
 * AlterChimp消融实验解压器
 * 对应 AlterChimpAblation 压缩器
 */
public class AlterChimpAblationDecompressor {

    private int storedLeadingZeros = Integer.MAX_VALUE;
    private int storedTrailingZeros = 0;
    private long storedVal = 0;
    private boolean first = true;
    private boolean endOfStream = false;

    private InputBitStream in;

    // 组件启用标志（必须与压缩器匹配）
    private final boolean enablePrefixPatternRecognition;
    private final boolean enableSkipMechanism;
    private final boolean enableExtendedBranch;

    private final static long NAN_LONG = 0x7ff8000000000000L;

    public final static short[] leadingRepresentation = {0, 8, 12, 16, 18, 20, 22, 24};

    public AlterChimpAblationDecompressor(byte[] bs,
                                         boolean enablePrefixPatternRecognition,
                                         boolean enableSkipMechanism,
                                         boolean enableExtendedBranch) {
        this.in = new InputBitStream(bs);
        this.enablePrefixPatternRecognition = enablePrefixPatternRecognition;
        this.enableSkipMechanism = enableSkipMechanism;
        this.enableExtendedBranch = enableExtendedBranch;
    }

    public List<Double> getValues() {
        List<Double> list = new LinkedList<>();
        try {
            Double value = readValue();
            while (value != null) {
                list.add(value);
                value = readValue();
            }
        } catch (Exception e) {
            System.err.println("Warning: Exception during decompression: " + e.getMessage());
        }
        return list;
    }

    public Double readValue() {
        try {
            next();
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage());
        }
        if(endOfStream) {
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

    private void nextValue() throws IOException {
        try {
            int significantBits;
            long value = 0;
            int flag = in.readInt(2);
            switch(flag) {
                case 3:  // 11 - New leading zeros
                    int leadingZerosIndex = in.readInt(3);
                    if (leadingZerosIndex < 0 || leadingZerosIndex >= leadingRepresentation.length) {
                        leadingZerosIndex = Math.min(Math.max(0, leadingZerosIndex), leadingRepresentation.length - 1);
                    }
                    storedLeadingZeros = leadingRepresentation[leadingZerosIndex];

                    if (storedLeadingZeros == 0 && enableExtendedBranch) {
                        // 扩展的分支
                        int tmp = in.readInt(2);
                        int flag1;
                        if (tmp == 0) {
                            significantBits = 64 - storedLeadingZeros - 2;
                            if (significantBits == 0) {
                                significantBits = 62;
                            }
                            value = in.readLong(64 - storedLeadingZeros - 2);
                            value = ((long) 0b00 << 62) | value;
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
                                value = ((long) 0b100000000<< 55) | value;
                            } else {
                                significantBits = 64 - storedLeadingZeros - 2;
                                if (significantBits == 0) {
                                    significantBits = 62;
                                }
                                value = in.readLong(64 - storedLeadingZeros - 2);
                                value = ((long) 0b10 << 62) | value;
                            }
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
                            value = storedVal ^ value;
                            if (value == NAN_LONG) {
                                endOfStream = true;
                                return;
                            } else {
                                storedVal = value;
                            }
                        }
                    } else {
                        // 标准分支
                        significantBits = 64 - storedLeadingZeros;
                        if (significantBits == 0) {
                            significantBits = 64;
                        }
                        value = in.readLong(64 - storedLeadingZeros);
                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    }
                    break;

                case 2:  // 10 - Same leading zeros
                    significantBits = 64 - storedLeadingZeros;
                    if(significantBits <= 0) {
                        significantBits = 64;
                    }
                    value = in.readLong(significantBits);
                    value = storedVal ^ value;
                    if (value == NAN_LONG) {
                        endOfStream = true;
                        return;
                    } else {
                        storedVal = value;
                    }
                    break;

                case 1:  // 01 - Trailing zeros > THRESHOLD
                    storedLeadingZeros = leadingRepresentation[in.readInt(3)];
                    if (storedLeadingZeros == 0 && enablePrefixPatternRecognition) {
                        // 前缀模式识别 + 跳过机制
                        int highBits = in.readInt(2);

                        if (highBits == 0) {
                            // Case 00
                            significantBits = in.readInt(6);
                            if (significantBits < 0) significantBits = 0;
                            if (significantBits > 62) significantBits = 62;

                            if (significantBits > 0) {
                                long significantBitsValue = in.readLong(significantBits);
                                value = significantBitsValue << (62 - significantBits);
                            } else {
                                value = 0;
                            }
                        } else {
                            // Cases 01, 10, 11
                            boolean hasSixZeros = false;
                            if (enableSkipMechanism) {
                                hasSixZeros = in.readBit() == 1;
                            }

                            significantBits = in.readInt(6);
                            if (significantBits < 0) significantBits = 0;
                            int maxBits = (hasSixZeros) ? 55 : 62;
                            if (significantBits > maxBits) significantBits = maxBits;

                            long significantBitsValue = 0;
                            if (significantBits > 0) {
                                significantBitsValue = in.readLong(significantBits);

                                if (hasSixZeros) {
                                    value = significantBitsValue << (55 - significantBits);
                                } else {
                                    value = significantBitsValue << (62 - significantBits);
                                }
                            }

                            value |= ((long)highBits) << 62;
                        }

                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    } else {
                        // 标准Chimp解码
                        significantBits = in.readInt(6);
                        if (significantBits < 0) significantBits = 0;
                        if (significantBits > 64) significantBits = 64;

                        if(significantBits == 0) {
                            value = 0;
                        } else {
                            value = in.readLong(significantBits);
                            storedTrailingZeros = 64 - significantBits - storedLeadingZeros;
                            if (storedTrailingZeros < 0) storedTrailingZeros = 0;
                            if (storedTrailingZeros > 64) storedTrailingZeros = 64;
                            value <<= storedTrailingZeros;
                        }

                        value = storedVal ^ value;
                        if (value == NAN_LONG) {
                            endOfStream = true;
                            return;
                        } else {
                            storedVal = value;
                        }
                    }
                    break;

                default:  // 00 - Same value
                    value = storedVal;
            }
        } catch (Exception e) {
            System.err.println("Error during decompression: " + e.getMessage());
            endOfStream = true;
        }
    }
}
