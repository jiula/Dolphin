package gr.aueb.delorean.chimp.benchmarks;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.util.List;

import gr.aueb.delorean.chimp.*;
import org.junit.jupiter.api.Test;

public class TestACTF {
    private static final int MINIMUM_TOTAL_BLOCKS = 50_000;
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


    @Test
    public void testAlterChimp() throws IOException {
        for (String filename : FILENAMES) {
            TimeseriesFileReader timeseriesFileReader = new TimeseriesFileReader(getClass().getResourceAsStream(filename));
            long totalSize = 0;
            float totalBlocks = 0;
            double[] values;
            long encodingDuration = 0;
            long decodingDuration = 0;
            while ((values = timeseriesFileReader.nextBlock()) != null || totalBlocks < MINIMUM_TOTAL_BLOCKS) {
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
                encodingDuration += System.nanoTime() - start;
                totalSize += compressor.getSize();
                totalBlocks += 1;

                AlterChimpDecompressor d = new AlterChimpDecompressor(compressor.getOut());
                start = System.nanoTime();

                List<Double> uncompressedValues = d.getValues();
                decodingDuration += System.nanoTime() - start;
                for(int i=0; i<values.length; i++) {
                    assertEquals(values[i], uncompressedValues.get(i).doubleValue(), "Value did not match");
                }

            }

            System.out.println(String.format("AlterChimp: %s - Bits/value: %.2f, Compression time per block: %.2f, Decompression time per block: %.2f", filename, totalSize / (totalBlocks * TimeseriesFileReader.DEFAULT_BLOCK_SIZE), encodingDuration / totalBlocks, decodingDuration / totalBlocks));
            //System.out.println(String.format(" %s Compression time per block: %.2f, Decompression time per block: %.2f",  encodingDuration / totalBlocks, decodingDuration / totalBlocks));
        }
    }




    @Test
    public void testACTF() throws IOException {
        for (String filename : FILENAMES) {
            TimeseriesFileReader timeseriesFileReader = new TimeseriesFileReader(getClass().getResourceAsStream(filename));
            long totalSize = 0;
            float totalBlocks = 0;
            double[] values;
            long encodingDuration = 0;
            long decodingDuration = 0;
            while ((values = timeseriesFileReader.nextBlock()) != null || totalBlocks < MINIMUM_TOTAL_BLOCKS) {
                if (values == null) {
                    timeseriesFileReader = new TimeseriesFileReader(getClass().getResourceAsStream(filename));
                    values = timeseriesFileReader.nextBlock();
                }
                ACTF compressor = new ACTF();
                long start = System.nanoTime();
                for (double value : values) {
                    compressor.addValue(value);
                }
                compressor.close();
                encodingDuration += System.nanoTime() - start;
                totalSize += compressor.getSize();
                totalBlocks += 1;

                ACTFDecompressor d = new ACTFDecompressor(compressor.getOut());
                start = System.nanoTime();

                List<Double> uncompressedValues = d.getValues();
                decodingDuration += System.nanoTime() - start;
                for(int i=0; i<values.length; i++) {
                   // assertEquals(values[i], uncompressedValues.get(i).doubleValue(), "Value did not match");
                }

            }
            System.out.println(String.format("AlterACTF: %s - Bits/value: %.2f, Compression time per block: %.2f, Decompression time per block: %.2f", filename, totalSize / (totalBlocks * TimeseriesFileReader.DEFAULT_BLOCK_SIZE), encodingDuration / totalBlocks, decodingDuration / totalBlocks));
        }
    }
    @Test
    public void testChimp() throws IOException {
        for (String filename : FILENAMES) {
            TimeseriesFileReader timeseriesFileReader = new TimeseriesFileReader(getClass().getResourceAsStream(filename));
            long totalSize = 0;
            float totalBlocks = 0;
            double[] values;
            long encodingDuration = 0;
            long decodingDuration = 0;
            while ((values = timeseriesFileReader.nextBlock()) != null || totalBlocks < MINIMUM_TOTAL_BLOCKS) {
                if (values == null) {
                    timeseriesFileReader = new TimeseriesFileReader(getClass().getResourceAsStream(filename));
                    values = timeseriesFileReader.nextBlock();
                }
                Chimp compressor = new Chimp();
                long start = System.nanoTime();
                for (double value : values) {
                    compressor.addValue(value);
                }
                compressor.close();
                encodingDuration += System.nanoTime() - start;
                totalSize += compressor.getSize();
                totalBlocks += 1;

                ChimpDecompressor d = new ChimpDecompressor(compressor.getOut());
                start = System.nanoTime();
                List<Double> uncompressedValues = d.getValues();
                decodingDuration += System.nanoTime() - start;
                for(int i=0; i<values.length; i++) {
                    assertEquals(values[i], uncompressedValues.get(i).doubleValue(), "Value did not match");
                }

            }
            System.out.println(String.format("Chimp: %s - Bits/value: %.2f, Compression time per block: %.2f, Decompression time per block: %.2f", filename, totalSize / (totalBlocks * TimeseriesFileReader.DEFAULT_BLOCK_SIZE), encodingDuration / totalBlocks, decodingDuration / totalBlocks));
        }
    }

}
