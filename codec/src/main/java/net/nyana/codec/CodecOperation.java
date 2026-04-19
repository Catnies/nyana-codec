package net.nyana.codec;

@FunctionalInterface
public interface CodecOperation<B, S, T> {

    Codec<B, T> apply(Codec<B, S> original);

}
