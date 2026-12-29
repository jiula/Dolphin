# Dolphin：浮点时间序列无损压缩

Dolphin 是面向时间序列数据库的浮点压缩算法，在 Chimp 系列算法的基础上改进编码方式：
对相邻两个 IEEE-754 浮点值的按位异或结果进行压缩，使用 2 位前缀区分「相同值 / 尾零压缩 / 复用前导零 / 新前导零」四种模式，
并结合前导零量化表与尾零阈值决策降低平均编码位数。本仓库是 Dolphin 的 Java 实现及可复现测试。



### 编码原理（以 AlterChimp 为例）

对相邻值做按位异或 `xor = storedVal ^ value`，按 2 位前缀决定编码分支：

| 前缀 | 分支 | 说明 |
|---|---|---|
| `00` | 相同值 | `xor == 0`，只写 2 bit |
| `01` | 尾零压缩 | 尾随零数 `> THRESHOLD(6)` 时有效位右移，另有前导零为 0 时的特化分支 |
| `10` | 复用前导零 | 当前前导零与上次相同，直接写有效位 |
| `11` | 新前导零 | 写入 3 位前导零编码（量化表 `leadingRound`：0/8/12/16/18/20/22/24 → 3 位 `leadingRepresentation`）|

- `Dolphin32`（32 位 float）使用同样的四模式前缀结构，尾零阈值 `THRESHOLD = 5`。
- 每个块以 `NaN`（float 为 `Float.NaN`）作为结束哨兵：`close()` 时写入，解码端读到哨兵即停止。
- 测试协议：每块 1000 个值（`TimeseriesFileReader.DEFAULT_BLOCK_SIZE = 1000`），
  平均编码位数 = 总写入位数 / 值个数，同时统计编码/解码耗时并校验解码结果与原值完全一致（无损）。


## 环境要求

- JDK 17
- Maven 3.6+

## 构建与测试

```bash
# 编译
mvn -q compile

# 运行全部测试
mvn test

```

说明：

- `TestAlterchimp` 对 18 个数据集重复循环到不少于 50,000 个块（每块 1000 值），
  先做 2 次 JIT 预热，再做正式测试，首次预热块会校验解码结果与原值完全一致。
- `TestDoublePrecision.java` 目前为空文件；`TestSinglePrecision.java` 中 `testDolphin32` 为注释状态，
  可直接在 IDE 中运行 `debug_dolphin.java` / `test_nan.java` 调试 Dolphin32 的行为。

## 测试数据集

`src/test/resources/` 下为 63 个 `.csv.gz` 时间序列文件（City-temp、City-lat、Wind-Speed、Air-pressure、
Stocks-UK、Phoneme、FordA 等）。`TimeseriesFileReader` 按 CSV 逗号分隔后取索引 2（第 3 列）的数值，
每次读取 1000 个值作为一个数据块。

## 许可

[Apache License 2.0](LICENCE.md)

## 致谢

基础代码来自 Chimp（Panagiotis Liakos、Katia Papakonstantinopoulou、Yannis Kotidis 等），
在此基础上实现了 Dolphin 系列算法。
