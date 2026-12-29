package gr.aueb.delorean.chimp;

/**
 * AlterChimp消融实验变体：可配置的压缩器，用于测试不同组件的贡献
 * 
 * 组件标志：
 * - enablePrefixPatternRecognition: 启用前缀模式识别（在trailingZeros > THRESHOLD时）
 * - enableSkipMechanism: 启用跳过机制（检查6个尾随零）
 *  注意：跳过机制依赖于前缀模式识别，因为它需要先写入高2位
 * - enableExtendedBranch: 启用扩展的01/11分支（在leadingZeros != storedLeadingZeros时）
 * 
 * 重要说明：
 * - 跳过机制（S）需要前缀模式识别（P）才能工作，因为它需要先写入高2位
 * - 因此，Ablation[-S-]变体实际上与Baseline相同（跳过机制无法单独工作）
 * - 同样，Ablation[-SE]变体实际上与Ablation[--E]相同
 */
public class AlterChimpAblation {

    private int storedLeadingZeros = Integer.MAX_VALUE;
    private long storedVal = 0;
    private boolean first = true;
    private int size;

    // 组件启用标志
    private final boolean enablePrefixPatternRecognition;
    private final boolean enableSkipMechanism;
    private final boolean enableExtendedBranch;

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

    /**
     * 创建消融实验变体
     * 
     * @param enablePrefixPatternRecognition 启用前缀模式识别
     * @param enableSkipMechanism 启用跳过机制
     * @param enableExtendedBranch 启用扩展的01/11分支
     */
    public AlterChimpAblation(boolean enablePrefixPatternRecognition, 
                              boolean enableSkipMechanism, 
                              boolean enableExtendedBranch) {
        this.enablePrefixPatternRecognition = enablePrefixPatternRecognition;
        this.enableSkipMechanism = enableSkipMechanism;
        this.enableExtendedBranch = enableExtendedBranch;
        out = new OutputBitStream(new byte[1000*10]);
        size = 0;
    }

    public void addValue(long value) {
        if(first) {
            writeFirst(value);
        } else {
            compressValue(value);
        }
    }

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

    public void close() {
        addValue(Double.NaN);
        out.writeBit(false);
        out.flush();
    }

    private void compressValue(long value) {
        long xor = storedVal ^ value;
        if(xor == 0) {
            // Write 0
            out.writeBit(false);
            out.writeBit(false);
            size += 2;
            storedLeadingZeros = 65;
        } else {
            int leadingZeros = leadingRound[Long.numberOfLeadingZeros(xor)];
            int trailingZeros = Long.numberOfTrailingZeros(xor);

            if (trailingZeros > THRESHOLD) {
                out.writeBit(false);
                out.writeBit(true);
                out.writeInt(leadingRepresentation[leadingZeros], 3);
                
                if (leadingZeros == 0 && enablePrefixPatternRecognition) {
                    // 前缀模式识别 + 跳过机制
                    long highBits = xor >>> 62;

                    if (highBits == 0) {
                        // Case 00
                        out.writeBit(false);
                        out.writeBit(false);
                        int significantBits = 62 - trailingZeros;
                        if (significantBits < 0) significantBits = 0;

                        out.writeInt(significantBits, 6);
                        if (significantBits > 0) {
                            out.writeLong((xor >>> trailingZeros) & ((1L << significantBits) - 1), significantBits);
                        }
                        size += 2 + 3 + 2 + 6 + significantBits;
                    } else {
                        // Cases 01, 10, 11
                        // 写入高2位
                        out.writeBit((highBits & 2) != 0);
                        out.writeBit((highBits & 1) != 0);

                        if (enableSkipMechanism) {
                            // 跳过机制：检查是否有6个尾随零
                            boolean hasSixTrailingZeros = ((xor >>> 55) & 0x7F) == 0;
                            out.writeBit(hasSixTrailingZeros);

                            if (hasSixTrailingZeros) {
                                // 从第8位开始编码
                                int significantBits = 55 - trailingZeros;
                                if (significantBits < 0) significantBits = 0;

                                out.writeInt(significantBits, 6);
                                if (significantBits > 0) {
                                    out.writeLong((xor >>> trailingZeros) & ((1L << significantBits) - 1), significantBits);
                                }
                                size += 2 + 3 + 2 + 1 + 6 + significantBits;
                            } else {
                                // 从第3位开始编码
                                int significantBits = 62 - trailingZeros;
                                if (significantBits < 0) significantBits = 0;

                                out.writeInt(significantBits, 6);
                                if (significantBits > 0) {
                                    out.writeLong((xor >>> trailingZeros) & ((1L << significantBits) - 1), significantBits);
                                }
                                size += 2 + 3 + 2 + 1 + 6 + significantBits;
                            }
                        } else {
                            // 不使用跳过机制，从第3位开始编码
                            int significantBits = 62 - trailingZeros;
                            if (significantBits < 0) significantBits = 0;

                            out.writeInt(significantBits, 6);
                            if (significantBits > 0) {
                                out.writeLong((xor >>> trailingZeros) & ((1L << significantBits) - 1), significantBits);
                            }
                            size += 2 + 3 + 2 + 6 + significantBits;
                        }
                    }
                    storedLeadingZeros = 0;
                } else {
                    // 标准Chimp编码（当leadingZeros != 0 或未启用前缀模式识别时）
                    int significantBits = 64 - leadingZeros - trailingZeros;
                    if (significantBits < 0) significantBits = 0;

                    out.writeInt(significantBits, 6);
                    if (significantBits > 0) {
                        out.writeLong(xor >>> trailingZeros, significantBits);
                    }
                    size += 2 + 3 + 6 + significantBits;
                    storedLeadingZeros = 65;
                }
            } else if (leadingZeros == storedLeadingZeros) {
                out.writeBit(true);
                out.writeBit(false);
                int significantBits = 64 - leadingZeros;
                if (significantBits > 0) {
                    out.writeLong(xor, significantBits);
                }
                size += 2 + significantBits;
            } else {
                storedLeadingZeros = leadingZeros;
                int significantBits;
                out.writeBit(true);
                out.writeBit(true);
                out.writeInt(leadingRepresentation[leadingZeros], 3);
                
                if (leadingRepresentation[leadingZeros] == 0 && enableExtendedBranch) {
                    // 扩展的01/11分支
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
                            out.writeLong(xor, significantBits);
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
                            out.writeLong(xor, significantBits);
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
                            out.writeLong(xor, significantBits);
                            size += 8 + significantBits;
                        }
                    }
                } else {
                    // 标准Chimp编码
                    significantBits = 64 - leadingZeros;
                    out.writeLong(xor, significantBits);
                    size += 5 + significantBits;
                }
            }
        }
        storedVal = value;
    }

    public int getSize() {
        return size;
    }

    public byte[] getOut() {
        return out.buffer;
    }
    
    /**
     * 获取变体名称
     */
    public String getVariantName() {
        StringBuilder name = new StringBuilder("Ablation[");
        name.append(enablePrefixPatternRecognition ? "P" : "-");
        name.append(enableSkipMechanism ? "S" : "-");
        name.append(enableExtendedBranch ? "E" : "-");
        name.append("]");
        return name.toString();
    }
}

