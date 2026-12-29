import gr.aueb.delorean.chimp.Dolphin32;
import gr.aueb.delorean.chimp.DolphinDecompressor32;
import java.io.IOException;

public class debug_dolphin {
    public static void main(String[] args) {
        testSimpleValues();
        testEdgeCases();
    }

    static void testSimpleValues() {
        System.out.println("=== Test 1: Simple sequential values ===");
        try {
            Dolphin32 compressor = new Dolphin32();
            float[] testValues = {1.0f, 2.0f, 3.0f, 4.0f, 5.0f};
            for (float v : testValues) {
                compressor.addValue(v);
            }
            compressor.close();

            DolphinDecompressor32 decompressor = new DolphinDecompressor32(compressor.getOut());

            for (int i = 0; i < testValues.length; i++) {
                var result = decompressor.readPair();
                if (result == null) {
                    System.err.println("  ERROR: Got null at index " + i);
                    return;
                }
                if (Math.abs(result.getFloatValue() - testValues[i]) > 0.0001) {
                    System.err.println("  ERROR: Value mismatch at index " + i +
                        ": expected " + testValues[i] + ", got " + result.getFloatValue());
                    return;
                }
            }

            var finalResult = decompressor.readPair();
            if (finalResult == null) {
                System.out.println("  PASS: Correctly detected end of stream");
            } else {
                System.err.println("  ERROR: Expected null, got value: " + finalResult.getFloatValue());
            }
        } catch (Exception e) {
            System.err.println("  EXCEPTION: " + e.getMessage());
            e.printStackTrace();
        }
    }

    static void testEdgeCases() {
        System.out.println("\n=== Test 2: Edge case - alternating values ===");
        try {
            Dolphin32 compressor = new Dolphin32();
            float[] testValues = {0.0f, 1.0f, 0.0f, 1.0f, 0.0f};
            for (float v : testValues) {
                compressor.addValue(v);
            }
            compressor.close();

            DolphinDecompressor32 decompressor = new DolphinDecompressor32(compressor.getOut());

            for (int i = 0; i < testValues.length; i++) {
                var result = decompressor.readPair();
                if (result == null) {
                    System.err.println("  ERROR: Got null at index " + i);
                    return;
                }
                if (Math.abs(result.getFloatValue() - testValues[i]) > 0.0001) {
                    System.err.println("  ERROR: Value mismatch at index " + i +
                        ": expected " + testValues[i] + ", got " + result.getFloatValue());
                    return;
                }
            }

            var finalResult = decompressor.readPair();
            if (finalResult == null) {
                System.out.println("  PASS: Correctly detected end of stream");
            } else {
                System.err.println("  ERROR: Expected null, got value: " + finalResult.getFloatValue());
            }
        } catch (Exception e) {
            System.err.println("  EXCEPTION: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
