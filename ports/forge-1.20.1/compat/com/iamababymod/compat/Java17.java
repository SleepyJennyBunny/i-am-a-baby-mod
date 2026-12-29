package com.iamababymod.compat;

import java.util.Deque;
import java.util.List;

/** Мелочи из Java 21: Minecraft 1.20.1 работает на Java 17. */
public final class Java17 {
    private Java17() {}

    public static int clamp(long value, int min, int max) {
        return (int) Math.min(max, Math.max(value, min));
    }

    public static float clamp(float value, float min, float max) {
        return Math.min(max, Math.max(value, min));
    }

    public static double clamp(double value, double min, double max) {
        return Math.min(max, Math.max(value, min));
    }

    public static <T> T getFirst(List<T> list) {
        if (list.isEmpty()) {
            throw new java.util.NoSuchElementException();
        }
        return list.get(0);
    }

    public static <T> T getFirst(Deque<T> list) {
        return list.getFirst();
    }

    public static <T> T getLast(List<T> list) {
        if (list.isEmpty()) {
            throw new java.util.NoSuchElementException();
        }
        return list.get(list.size() - 1);
    }

    public static <T> T getLast(Deque<T> list) {
        return list.getLast();
    }

    public static <T> T removeFirst(List<T> list) {
        getFirst(list);
        return list.remove(0);
    }

    public static <T> T removeFirst(Deque<T> list) {
        return list.removeFirst();
    }

    public static <T> T removeLast(List<T> list) {
        getLast(list);
        return list.remove(list.size() - 1);
    }

    public static <T> T removeLast(Deque<T> list) {
        return list.removeLast();
    }

    public static <T> void addFirst(List<T> list, T value) {
        list.add(0, value);
    }

    public static <T> void addFirst(Deque<T> list, T value) {
        list.addFirst(value);
    }

    public static <A, B> A getFirst(com.mojang.datafixers.util.Pair<A, B> pair) {
        return pair.getFirst();
    }
}
