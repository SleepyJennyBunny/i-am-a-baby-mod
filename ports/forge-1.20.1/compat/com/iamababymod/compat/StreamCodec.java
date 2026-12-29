package com.iamababymod.compat;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Как записать пакет и прочитать обратно. */
public interface StreamCodec<B, V> {
    V decode(B buf);

    void encode(B buf, V value);

    static <B, V> StreamCodec<B, V> of(BiConsumer<B, V> writer, Function<B, V> reader) {
        return new StreamCodec<>() {
            @Override
            public V decode(B buf) {
                return reader.apply(buf);
            }

            @Override
            public void encode(B buf, V value) {
                writer.accept(buf, value);
            }
        };
    }

    static <B, V> StreamCodec<B, V> ofMember(BiConsumer<V, B> writer, Function<B, V> reader) {
        return of((buf, v) -> writer.accept(v, buf), reader);
    }

    static <B, V> StreamCodec<B, V> unit(V value) {
        return of((buf, v) -> {}, buf -> value);
    }

    default <O> StreamCodec<B, O> map(Function<? super V, ? extends O> to, Function<? super O, ? extends V> from) {
        return of((buf, o) -> encode(buf, from.apply(o)), buf -> to.apply(decode(buf)));
    }

    default <O> StreamCodec<B, O> apply(Function<StreamCodec<B, V>, StreamCodec<B, O>> how) {
        return how.apply(this);
    }

    @SuppressWarnings("unchecked")
    default <S extends B> StreamCodec<S, V> cast() {
        return (StreamCodec<S, V>) this;
    }

    interface F3<A, C, D, R> { R apply(A a, C c, D d); }
    interface F4<A, C, D, E, R> { R apply(A a, C c, D d, E e); }
    interface F5<A, C, D, E, F, R> { R apply(A a, C c, D d, E e, F f); }
    interface F6<A, C, D, E, F, G, R> { R apply(A a, C c, D d, E e, F f, G g); }

    static <B, R, A> StreamCodec<B, R> composite(StreamCodec<? super B, A> a, Function<R, A> ga, Function<A, R> make) {
        return of((b, r) -> a.encode(b, ga.apply(r)), b -> make.apply(a.decode(b)));
    }

    static <B, R, A, C> StreamCodec<B, R> composite(StreamCodec<? super B, A> a, Function<R, A> ga, StreamCodec<? super B, C> c, Function<R, C> gc, BiFunction<A, C, R> make) {
        return of((b, r) -> {
            a.encode(b, ga.apply(r));
            c.encode(b, gc.apply(r));
        }, b -> make.apply(a.decode(b), c.decode(b)));
    }

    static <B, R, A, C, D> StreamCodec<B, R> composite(StreamCodec<? super B, A> a, Function<R, A> ga, StreamCodec<? super B, C> c, Function<R, C> gc,
            StreamCodec<? super B, D> d, Function<R, D> gd, F3<A, C, D, R> make) {
        return of((b, r) -> {
            a.encode(b, ga.apply(r));
            c.encode(b, gc.apply(r));
            d.encode(b, gd.apply(r));
        }, b -> make.apply(a.decode(b), c.decode(b), d.decode(b)));
    }

    static <B, R, A, C, D, E> StreamCodec<B, R> composite(StreamCodec<? super B, A> a, Function<R, A> ga, StreamCodec<? super B, C> c, Function<R, C> gc,
            StreamCodec<? super B, D> d, Function<R, D> gd, StreamCodec<? super B, E> e, Function<R, E> ge, F4<A, C, D, E, R> make) {
        return of((b, r) -> {
            a.encode(b, ga.apply(r));
            c.encode(b, gc.apply(r));
            d.encode(b, gd.apply(r));
            e.encode(b, ge.apply(r));
        }, b -> make.apply(a.decode(b), c.decode(b), d.decode(b), e.decode(b)));
    }

    static <B, R, A, C, D, E, F> StreamCodec<B, R> composite(StreamCodec<? super B, A> a, Function<R, A> ga, StreamCodec<? super B, C> c, Function<R, C> gc,
            StreamCodec<? super B, D> d, Function<R, D> gd, StreamCodec<? super B, E> e, Function<R, E> ge, StreamCodec<? super B, F> f, Function<R, F> gf,
            F5<A, C, D, E, F, R> make) {
        return of((b, r) -> {
            a.encode(b, ga.apply(r));
            c.encode(b, gc.apply(r));
            d.encode(b, gd.apply(r));
            e.encode(b, ge.apply(r));
            f.encode(b, gf.apply(r));
        }, b -> make.apply(a.decode(b), c.decode(b), d.decode(b), e.decode(b), f.decode(b)));
    }

    static <B, R, A, C, D, E, F, G> StreamCodec<B, R> composite(StreamCodec<? super B, A> a, Function<R, A> ga, StreamCodec<? super B, C> c, Function<R, C> gc,
            StreamCodec<? super B, D> d, Function<R, D> gd, StreamCodec<? super B, E> e, Function<R, E> ge, StreamCodec<? super B, F> f, Function<R, F> gf,
            StreamCodec<? super B, G> g, Function<R, G> gg, F6<A, C, D, E, F, G, R> make) {
        return of((b, r) -> {
            a.encode(b, ga.apply(r));
            c.encode(b, gc.apply(r));
            d.encode(b, gd.apply(r));
            e.encode(b, ge.apply(r));
            f.encode(b, gf.apply(r));
            g.encode(b, gg.apply(r));
        }, b -> make.apply(a.decode(b), c.decode(b), d.decode(b), e.decode(b), f.decode(b), g.decode(b)));
    }
}
