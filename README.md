# Nyana Codec

Nyana Codec 是一个基于 Java 21 的轻量级二进制序列化库，核心模型是双向
`Codec<B, V>`：同一个 codec 既能从输入缓冲区解码值，也能把值编码回输出缓冲区。
它适合用来描述协议包、网络数据和其他二进制格式，并把这些格式拆成可复用的构建块。

## 项目结构
本仓库是一个 Gradle 多模块项目：

- `codec`：核心 codec API、`DataBuf` 抽象、基础类型 codec，以及基于 `byte[]`
  的缓冲区实现。
- `network`：Netty 集成模块，将 `ByteBuf` 包装成 `DataBuf` 使用。

`Codec<B, V>` 同时继承 `Encoder<B, V>` 和 `Decoder<B, V>`：

- `decode(B input)` 从输入中读取一个值。
- `encode(V value, B output)` 将一个值写入输出。

核心二进制缓冲区类型是 `DataBuf`，它组合了 `DataInput` 和 `DataOutput`。
`ArrayDataBuf` 是内置的 `byte[]` 实现，维护 `readerIndex` 和 `writerIndex`，
写入时会自动扩容，并且固定宽度基础类型使用大端序。

`BufCodecs` 提供了一组常用的 `Codec<DataBuf, ...>`：

- 基础类型：`BOOLEAN`、`BYTE`、`SHORT`、`INT`、`LONG`、`FLOAT`、`DOUBLE`
- 变长整数：`VAR_INT`、`VAR_LONG`
- 文本与数组：`STRING_UTF8`、`BYTE_ARRAY`、`LONG_ARRAY`
- UUID：`UUID`
- 容器：`BufCodecs.list(elementCodec)` 和 `BufCodecs.optional(elementCodec)`

`DataInput` 和 `DataOutput` 也提供直接读写工具，覆盖 `Instant`、`UUID`、
UTF-8 字符串、字节数组、int 数组、long 数组、`BitSet`、枚举 ordinal、
集合、数组、Map、Optional 和 nullable 值。

## 快速开始

### 编码和解码一个 record

```java
import net.nyana.codec.BufCodecs;
import net.nyana.codec.Codec;
import net.nyana.codec.bytebuffer.ArrayDataBuf;
import net.nyana.codec.bytebuffer.DataBuf;

record Item(String id, int amount) {}

Codec<DataBuf, Item> itemCodec = Codec.composite(
        BufCodecs.STRING_UTF8, Item::id,
        BufCodecs.VAR_INT, Item::amount,
        Item::new
);

DataBuf buf = new ArrayDataBuf();
itemCodec.encode(new Item("minecraft:stone", 64), buf);

Item decoded = itemCodec.decode(buf);
```

### 映射已有 Codec

```java
Codec<DataBuf, String> intAsString = BufCodecs.VAR_INT.map(
        String::valueOf,
        Integer::parseInt
);
```

### 组合 List 和 Optional

```java
import java.util.List;
import java.util.Optional;

record Inventory(Optional<Item> mainHand, List<Item> items) {}

Codec<DataBuf, Inventory> inventoryCodec = Codec.composite(
        BufCodecs.optional(itemCodec), Inventory::mainHand,
        BufCodecs.list(itemCodec), Inventory::items,
        Inventory::new
);
```

### 按类型 ID 分发

```java
interface Packet {}
record PingPacket(long time) implements Packet {}
record MessagePacket(String message) implements Packet {}

Codec<DataBuf, PingPacket> pingCodec =
        BufCodecs.LONG.map(PingPacket::new, PingPacket::time);
Codec<DataBuf, MessagePacket> messageCodec =
        BufCodecs.STRING_UTF8.map(MessagePacket::new, MessagePacket::message);

Codec<DataBuf, Packet> packetCodec = BufCodecs.VAR_INT.dispatch(
        packet -> {
            if (packet instanceof PingPacket) {
                return 0;
            }
            if (packet instanceof MessagePacket) {
                return 1;
            }
            throw new IllegalArgumentException("Unknown packet type");
        },
        type -> {
            if (type == 0) {
                return pingCodec;
            }
            if (type == 1) {
                return messageCodec;
            }
            throw new IllegalArgumentException("Unknown packet id: " + type);
        }
);
```

### 包装 Netty ByteBuf

```java
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.nyana.codec.bytebuffer.ByteBufDataBuf;
import net.nyana.codec.bytebuffer.DataBuf;

import java.util.UUID;

UUID uuid = UUID.randomUUID();
ByteBuf netty = Unpooled.buffer();
DataBuf buf = new ByteBufDataBuf(netty);

buf.writeUUID(uuid);
buf.writeUtf8("nyana");
buf.writeByteArray(new byte[] {1, 2, 3});

UUID decodedUuid = buf.readUUID();
String decodedText = buf.readUtf8();
byte[] decodedBytes = buf.readByteArray();

ByteBuf original = ((ByteBufDataBuf) buf).source();
```

`ByteBufDataBuf` 会把操作委托给被包装的 Netty 缓冲区。它不会复制或接管该缓冲区，
所以 reader/writer index、容量和引用计数仍由原始 `ByteBuf` 负责。

## Codec 工具

`Codec` 接口包含多种用于描述格式的组合工具：

- `Codec.of(encoder, decoder)` 将独立的编码器和解码器组合成一个 codec。
- `Codec.unit(value)` 解码固定值，编码时不写入任何数据。
- `Codec.lazy(supplier)` 支持递归结构。
- `map(to, from)` 在序列化类型和领域类型之间做双向转换。
- `apply(...)` 和 `Codec.composite(...)` 用多个字段构建对象 codec。
- `peek(action)` 在编码和解码时观察值。
- `expect(expected)` 校验固定协议标记。
- `recover(...)`、`orElse(...)` 和 `orElseGet(...)` 处理解码失败的回退值。
- `dispatch(...)` 根据序列化出来的类型 key 选择子类型 codec。

`Codec.composite(...)` 为 record 或普通对象提供了 2 到 12 个字段的重载。

## 其他信息

- `VarInt` 每个字节使用 7 个数据位，延续位为 `0x80`，一个 `int` 最多占 5 字节。
- `VarLong` 使用相同的延续位格式，一个 `long` 最多占 10 字节。
- UTF-8 字符串会先写入 VarInt 字节长度，再写入 UTF-8 字节。
  `BufCodecs.STRING_UTF8` 的最大字符长度是 32767。
- 如果需要其他字符串长度限制，可以使用 `Utf8String.createStringCodec(maxLength)`。

## 安装
```kotlin
repositories {
    maven("https://repo.catnies.top/releases/")
}

dependencies {
    implementation("net.nyana:nyana-codec:1.0.2")
    implementation("net.nyana:nyana-codec-network:1.0.2") // Netty ByteBuf 桥接模块。
}
```

`network` 模块以 `compileOnly` 方式依赖 Netty `4.2.5.Final`。如果应用使用
`nyana-codec-network`，需要自行在编译或运行 classpath 中提供 Netty。