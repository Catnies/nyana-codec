package net.nyana.codec;

@FunctionalInterface
public interface Encoder<O, T> {

    void encode(T value, O output);
}
