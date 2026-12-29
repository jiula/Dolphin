import gr.aueb.delorean.chimp.Dolphin32;
import gr.aueb.delorean.chimp.DolphinDecompressor32;

public class test_nan {
    public static void main(String[] args) {
        // 测试简单的 NaN 结束标记
        Dolphin32 compressor = new Dolphin32();
        compressor.addValue(1.0f);
        compressor.addValue(2.0f);
        compressor.addValue(3.0f);
        compressor.close();

        System.out.println("Compressed size: " + compressor.getSize() + " bits");

        DolphinDecompressor32 decompressor = new DolphinDecompressor32(compressor.getOut());

        // 读取所有值
        int count = 0;
        while (true) {
            var value = decompressor.readPair();
            if (value == null) {
                System.out.println("正确读取到流结束，共 " + count + " 个值");
                break;
            }
            count++;
            if (count > 100) {
                System.out.println("错误：读取超过100个值仍未结束！");
                break;
            }
            System.out.println("值 " + count + ": " + value.getFloatValue());
        }
    }
}
