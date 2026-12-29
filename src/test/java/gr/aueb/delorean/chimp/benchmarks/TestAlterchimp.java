package gr.aueb.delorean.chimp.benchmarks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;

import gr.aueb.delorean.chimp.AlterChimp;
import org.junit.jupiter.api.Test;

import gr.aueb.delorean.chimp.AlterChimpDecompressor;

public class TestAlterchimp {
    private static final int MINIMUM_TOTAL_BLOCKS = 50_000;
    private static final int WARMUP_RUNS = 2;      // 预热次数
    private static final int BENCHMARK_RUNS = 1;   // 正式测试次数

    private static String[] FILENAMES = {
            "/CinC_ECG_torso.csv.gz",
            "/City-lat.csv.gz",
            "/City-lon.csv.gz",
            "/City-temp.csv.gz",
            "/HandOutlines.csv.gz",
            "/Phoneme.csv.gz",
            "/POI-lat.csv.gz",
            "/POI-lon.csv.gz",
            "/AllGestureWiimoteX.csv.gz",
            "/AllGestureWiimoteY.csv.gz",
            "/ECG200.csv.gz",
            "/EOGHorizontalSignal.csv.gz",
            "/BeetleFly.csv.gz",
            "/Yoga.csv.gz",
            "/Plane.csv.gz",
            "/StarLightCurves.csv.gz",
            "/FordA.csv.gz",
            "/FordB.csv.gz"
    };

    private static class BenchmarkResult {
        long totalSize;
        float totalBlocks;
        long encodingDuration;
        long decodingDuration;
    }

    private BenchmarkResult runSingleBenchmark(String filename, boolean verify) throws IOException {
        TimeseriesFileReader timeseriesFileReader = new TimeseriesFileReader(getClass().getResourceAsStream(filename));
        BenchmarkResult result = new BenchmarkResult();
        double[] values;

        while ((values = timeseriesFileReader.nextBlock()) != null || result.totalBlocks < MINIMUM_TOTAL_BLOCKS) {
            if (values == null) {
                timeseriesFileReader = new TimeseriesFileReader(getClass().getResourceAsStream(filename));
                values = timeseriesFileReader.nextBlock();
            }

            AlterChimp compressor = new AlterChimp();
            long start = System.nanoTime();
            for (double value : values) {
                compressor.addValue(value);
            }
            compressor.close();
            result.encodingDuration += System.nanoTime() - start;
            result.totalSize += compressor.getSize();
            result.totalBlocks += 1;

            AlterChimpDecompressor d = new AlterChimpDecompressor(compressor.getOut());
            start = System.nanoTime();
            List<Double> uncompressedValues = d.getValues();
            result.decodingDuration += System.nanoTime() - start;

            if (verify) {
                for (int i = 0; i < values.length; i++) {
                    assertEquals(values[i], uncompressedValues.get(i).doubleValue(), "Value did not match");
                }
            }
        }
        return result;
    }

    @Test
    public void testAlterChimp() throws IOException {
        System.out.println("=".repeat(100));
        System.out.println("AlterChimp Benchmark");
        System.out.println("Warmup runs: " + WARMUP_RUNS + ", Benchmark runs: " + BENCHMARK_RUNS);
        System.out.println("=".repeat(100));

        for (String filename : FILENAMES) {
            // 预热阶段 - 让JIT编译器优化代码，预热CPU缓存
            System.out.println("\n[" + filename + "] Warming up...");
            for (int i = 0; i < WARMUP_RUNS; i++) {
                runSingleBenchmark(filename, i == 0); // 只在第一次预热时验证正确性
            }

            // 正式测试阶段
            double[] bitsPerValue = new double[BENCHMARK_RUNS];
            double[] encodingTimes = new double[BENCHMARK_RUNS];
            double[] decodingTimes = new double[BENCHMARK_RUNS];

            System.out.println("[" + filename + "] Running " + BENCHMARK_RUNS + " benchmark iterations...");
            for (int run = 0; run < BENCHMARK_RUNS; run++) {
                // 每次测试前尝试触发GC，减少GC对测试的影响
                System.gc();
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                BenchmarkResult result = runSingleBenchmark(filename, false);

                bitsPerValue[run] = result.totalSize / (result.totalBlocks * TimeseriesFileReader.DEFAULT_BLOCK_SIZE);
                encodingTimes[run] = result.encodingDuration / result.totalBlocks;
                decodingTimes[run] = result.decodingDuration / result.totalBlocks;

                System.out.println(String.format("  Run %d: Bits/value: %.2f, Encoding: %.2f ns/block, Decoding: %.2f ns/block",
                        run + 1, bitsPerValue[run], encodingTimes[run], decodingTimes[run]));
            }

            // 计算统计数据
            double avgBits = average(bitsPerValue);
            double avgEncoding = average(encodingTimes);
            double avgDecoding = average(decodingTimes);
            double stdEncoding = standardDeviation(encodingTimes);
            double stdDecoding = standardDeviation(decodingTimes);
            double minEncoding = min(encodingTimes);
            double minDecoding = min(decodingTimes);

            System.out.println(String.format("\n  [Summary] %s", filename));
            System.out.println(String.format("    Bits/value:  %.2f", avgBits));
            System.out.println(String.format("    Encoding:    avg=%.2f ns/block, std=%.2f, min=%.2f", avgEncoding, stdEncoding, minEncoding));
            System.out.println(String.format("    Decoding:    avg=%.2f ns/block, std=%.2f, min=%.2f", avgDecoding, stdDecoding, minDecoding));
        }

        System.out.println("\n" + "=".repeat(100));
        System.out.println("Benchmark completed.");
    }

    private double average(double[] values) {
        double sum = 0;
        for (double v : values) sum += v;
        return sum / values.length;
    }

    private double standardDeviation(double[] values) {
        double avg = average(values);
        double sumSquaredDiff = 0;
        for (double v : values) {
            sumSquaredDiff += (v - avg) * (v - avg);
        }
        return Math.sqrt(sumSquaredDiff / values.length);
    }

    private double min(double[] values) {
        double min = values[0];
        for (double v : values) {
            if (v < min) min = v;
        }
        return min;
    }
}