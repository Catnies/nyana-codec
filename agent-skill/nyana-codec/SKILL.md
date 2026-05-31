---
name: nyana-codec
description: "Nyana Codec Java 二进制序列化库使用指南。用于在 Java/Kotlin 项目中接入 net.nyana 的 nyana-codec、nyana-codec-network 依赖，编写 DataBuf codec、BufCodecs 组合、VarInt/VarLong/UTF-8/UUID/List/Optional 编解码，或把 Netty ByteBuf 包装为 DataBuf 时；也用于维护 nyana-codec 项目本身的 codec、bytebuffer、network 模块代码和测试。"
---

# Nyana Codec

## 使用原则

- 优先用 `Codec<DataBuf, T>` 描述二进制格式，不要在业务代码里分散手写读写顺序。
- 简单字段优先用 `BufCodecs`：`VAR_INT`、`VAR_LONG`、`STRING_UTF8`、`UUID`、`BYTE_ARRAY`、`LONG_ARRAY`、`list(...)`、`optional(...)`。
- 对 record 或普通对象优先用 `Codec.composite(...)`，字段顺序必须和协议二进制顺序完全一致。
- 类型转换用 `map(to, from)`；递归结构用 `Codec.lazy(...)`；按类型 ID 分派协议包用 `dispatch(...)`。
- 固定魔数、版本号、协议标记用 `expect(expected)`，不要只写注释说明“这里应该是某个值”。
- 不确定依赖坐标或版本时先看当前仓库 `build.gradle.kts`，不要只信旧 README。当前项目版本是 `1.0.2`。

## 依赖接入

仓库地址通常使用 Catnies Maven：

```kotlin
repositories {
    maven("https://repo.catnies.top/releases/")
}

dependencies {
    implementation("net.nyana:nyana-codec:1.0.2")

    // 只有需要把 Netty ByteBuf 当作 DataBuf 使用时才加。
    implementation("net.nyana:nyana-codec-network:1.0.2")
}
```

`nyana-codec-network` 以 `compileOnly` 方式依赖 Netty `4.2.5.Final`。外部项目使用
`ByteBufDataBuf` 时，需要自己提供 Netty 依赖。

## 常用写法

### 为 record 创建 Codec

```java
import net.nyana.codec.BufCodecs;
import net.nyana.codec.Codec;
import net.nyana.codec.bytebuffer.DataBuf;

record Item(String id, int amount) {}

Codec<DataBuf, Item> ITEM_CODEC = Codec.composite(
        BufCodecs.STRING_UTF8, Item::id,
        BufCodecs.VAR_INT, Item::amount,
        Item::new
);
```

### 编码和解码

```java
import net.nyana.codec.bytebuffer.ArrayDataBuf;
import net.nyana.codec.bytebuffer.DataBuf;

DataBuf buf = new ArrayDataBuf();
ITEM_CODEC.encode(new Item("minecraft:stone", 64), buf);

Item decoded = ITEM_CODEC.decode(buf);
```

`ArrayDataBuf` 会维护 reader/writer index；同一个新写入的 buffer 可直接继续 decode。

### List 和 Optional

```java
import java.util.List;
import java.util.Optional;

record Inventory(Optional<Item> mainHand, List<Item> items) {}

Codec<DataBuf, Inventory> INVENTORY_CODEC = Codec.composite(
        BufCodecs.optional(ITEM_CODEC), Inventory::mainHand,
        BufCodecs.list(ITEM_CODEC), Inventory::items,
        Inventory::new
);
```

`BufCodecs.list(...)` 使用 VarInt 写入列表长度；`BufCodecs.optional(...)` 使用 boolean
写入存在标记。

### 类型映射

```java
Codec<DataBuf, String> INT_AS_STRING = BufCodecs.VAR_INT.map(
        String::valueOf,
        Integer::parseInt
);
```

`map` 的第一个函数用于 decode 后转换，第二个函数用于 encode 前转换。

### 固定值校验

```java
Codec<DataBuf, Integer> MAGIC = BufCodecs.VAR_INT.expect(0xCAFEBABE);
```

编码非预期值会抛 `EncoderException`，解码非预期值会抛 `DecoderException`。

### 递归结构

```java
import java.util.List;

record TreeNode(int id, List<TreeNode> children) {}

static Codec<DataBuf, TreeNode> treeCodec() {
    return Codec.lazy(() -> Codec.composite(
            BufCodecs.VAR_INT, TreeNode::id,
            BufCodecs.list(treeCodec()), TreeNode::children,
            TreeNode::new
    ));
}
```

递归 codec 必须用 `Codec.lazy(...)` 延迟解析，避免初始化时无限递归。

### 按类型 ID 分发协议包

```java
interface Packet {}
record PingPacket(long time) implements Packet {}
record MessagePacket(String message) implements Packet {}

Codec<DataBuf, PingPacket> PING =
        BufCodecs.LONG.map(PingPacket::new, PingPacket::time);
Codec<DataBuf, MessagePacket> MESSAGE =
        BufCodecs.STRING_UTF8.map(MessagePacket::new, MessagePacket::message);

Codec<DataBuf, Packet> PACKET = BufCodecs.VAR_INT.dispatch(
        packet -> {
            if (packet instanceof PingPacket) return 0;
            if (packet instanceof MessagePacket) return 1;
            throw new IllegalArgumentException("Unknown packet type");
        },
        type -> {
            if (type == 0) return PING;
            if (type == 1) return MESSAGE;
            throw new IllegalArgumentException("Unknown packet id: " + type);
        }
);
```

`dispatch` 会先写入/读取类型 key，再用对应子 codec 处理剩余字段。

## DataBuf 直接读写

需要低层工具方法时使用 `DataInput`/`DataOutput` 默认方法：

- 基础值：`readBoolean`、`writeBoolean`、`readVarInt`、`writeVarInt`、`readVarLong`、`writeVarLong`
- 常用对象：`readInstant`、`writeInstant`、`readUUID`、`writeUUID`、`readUtf8`、`writeUtf8`
- 数组和集合：`readByteArray`、`writeByteArray`、`readVarIntArray`、`writeVarIntArray`、`readCollection`、`writeCollection`
- 容器值：`readMap`、`writeMap`、`readOptional`、`writeOptional`、`readNullable`、`writeNullable`
- 枚举：`readEnumConstant(EnumClass.class)`、`writeEnumConstant(enumValue)`

读取外部输入时给数组方法传最大长度，例如 `readByteArray(maxSize)`，避免无界分配。

## Netty ByteBuf 集成

需要在 Netty 管线中复用 Nyana Codec 时使用 `ByteBufDataBuf`：

```java
import io.netty.buffer.ByteBuf;
import net.nyana.codec.bytebuffer.ByteBufDataBuf;
import net.nyana.codec.bytebuffer.DataBuf;

ByteBuf nettyBuf = ctx.alloc().buffer();
DataBuf dataBuf = new ByteBufDataBuf(nettyBuf);

PACKET.encode(packet, dataBuf);
```

`ByteBufDataBuf` 继承 `ByteBuf` 并实现 `DataBuf`，大多数操作直接委托给原始
`ByteBuf`。它不会复制或接管底层 buffer；reader/writer index、容量和引用计数仍按
Netty 规则管理。需要取回原始对象时用 `source()` 或 `unwrap()`。

## 维护本仓库时

- 核心 API 位于 `codec/src/main/java/net/nyana/codec`。
- 缓冲区抽象位于 `codec/src/main/java/net/nyana/codec/bytebuffer`。
- VarInt、VarLong、UTF-8 字符串逻辑位于 `codec/src/main/java/net/nyana/codec/primitive`。
- Netty 适配位于 `network/src/main/java/net/nyana/codec/bytebuffer/ByteBufDataBuf.java`。
- 测试使用 JUnit Jupiter；新增 codec 行为时优先在 `codec/src/test/java` 添加往返测试。

## 校验

- 修改库代码后运行 `.\gradlew.bat test`。
- 修改依赖或发布配置后检查根 `build.gradle.kts`、`codec/build.gradle.kts`、`network/build.gradle.kts`。
- 新增二进制格式时至少测试 encode 后 decode 能还原同一值。
- 对外部输入长度敏感的数据，测试过大长度会抛 `DecoderException`。
- 使用 Netty 桥接时确认项目实际提供 Netty 依赖，且不要破坏 `ByteBuf` 引用计数。
