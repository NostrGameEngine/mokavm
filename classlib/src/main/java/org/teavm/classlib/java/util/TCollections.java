/*
 *  Copyright 2014 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.teavm.classlib.java.util;

import java.lang.reflect.Array;
import java.util.RandomAccess;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.teavm.classlib.java.lang.*;
import org.teavm.classlib.java.util.TMap.Entry;
import org.teavm.classlib.java.util.function.TUnaryOperator;
import org.teavm.classlib.java.util.random.TRandomGenerator;
import org.teavm.interop.Rename;

public final class TCollections extends TObject {
    @SuppressWarnings("rawtypes")
    public static final TSet EMPTY_SET = new TTemplateCollections.AbstractImmutableSet<>() {
        @Override public int size() {
            return 0;
        }
        @Override public TIterator<Object> iterator() {
            return emptyIterator();
        }
        @Override public boolean isEmpty() {
            return true;
        }
        @Override public boolean contains(Object o) {
            return false;
        }
        @Override public boolean containsAll(TCollection<?> c) {
            return c.isEmpty();
        }
    };

    @SuppressWarnings("rawtypes")
    public static final TMap EMPTY_MAP = new TTemplateCollections.AbstractImmutableMap<>() {
        @Override public TSet<Entry<Object, Object>> entrySet() {
            return emptySet();
        }
        @Override
        public int size() {
            return 0;
        }
        @Override public Object get(Object key) {
            return null;
        }
        @Override public boolean isEmpty() {
            return true;
        }
        @Override public boolean containsKey(Object key) {
            return false;
        }
        @Override public boolean containsValue(Object value) {
            return false;
        }
    };

    @SuppressWarnings("rawtypes")
    public static final TList EMPTY_LIST = new TTemplateCollections.AbstractImmutableList<>() {
        @Override public Object get(int index) {
            throw new TIndexOutOfBoundsException();
        }
        @Override public int size() {
            return 0;
        }
        @Override
        public TIterator<Object> iterator() {
            return emptyIterator();
        }
        @Override
        public TListIterator<Object> listIterator(int index) {
            if (index != 0) {
                throw new IndexOutOfBoundsException();
            }
            return emptyListIterator();
        }
        @Override public boolean isEmpty() {
            return true;
        }
    };

    private static final TIterator<?> EMPTY_ITERATOR = new TIterator<>() {
        @Override public boolean hasNext() {
            return false;
        }
        @Override public Object next() {
            throw new TNoSuchElementException();
        }
        @Override public void remove() {
            throw new TIllegalStateException();
        }
    };

    private static final TListIterator<?> EMPTY_LIST_ITERATOR = new TListIterator<>() {
        @Override public boolean hasNext() {
            return false;
        }
        @Override public Object next() {
            throw new TNoSuchElementException();
        }
        @Override public void remove() {
            throw new TIllegalStateException();
        }
        @Override public boolean hasPrevious() {
            return false;
        }
        @Override public Object previous() {
            throw new TNoSuchElementException();
        }
        @Override public int nextIndex() {
            return 0;
        }
        @Override public int previousIndex() {
            return -1;
        }
        @Override public void set(Object e) {
            throw new TUnsupportedOperationException();
        }
        @Override public void add(Object e) {
            throw new TUnsupportedOperationException();
        }
    };

    @SuppressWarnings("unchecked")
    public static <T> TIterator<T> emptyIterator() {
        return (TIterator<T>) EMPTY_ITERATOR;
    }

    @SuppressWarnings("unchecked")
    public static <T> TListIterator<T> emptyListIterator() {
        return (TListIterator<T>) EMPTY_LIST_ITERATOR;
    }

    @SuppressWarnings("unchecked")
    public static <T> TList<T> emptyList() {
        return (TList<T>) EMPTY_LIST;
    }

    public static <T> TEnumeration<T> emptyEnumeration() {
        return new TEnumeration<>() {
            @Override public boolean hasMoreElements() {
                return false;
            }
            @Override public T nextElement() {
                throw new TNoSuchElementException();
            }
        };
    }

    @SuppressWarnings("unchecked")
    public static <T> TSet<T> emptySet() {
        return (TSet<T>) EMPTY_SET;
    }

    @SuppressWarnings("unchecked")
    public static <K, V> TMap<K, V> emptyMap() {
        return (TMap<K, V>) EMPTY_MAP;
    }

    public static <T> TList<T> singletonList(T o) {
        return new TTemplateCollections.SingleElementList<>(o);
    }

    public static <T> TSet<T> singleton(T o) {
        return new TTemplateCollections.SingleElementSet<>(o);
    }

    public static <K, V> TMap<K, V> singletonMap(final K key, final V value) {
        final TSet<Entry<K, V>> entries = singleton(new TAbstractMap.SimpleImmutableEntry<>(key, value));
        return new TAbstractMap<>() {
            @Override public TSet<Entry<K, V>> entrySet() {
                return entries;
            }
        };
    }

    public static <T> TList<T> nCopies(final int n, final T o) {
        if (n < 0) {
            throw new IllegalArgumentException();
        }
        return new TAbstractList<>() {
            @Override public T get(int index) {
                if (index < 0 || index >= n) {
                    throw new TIndexOutOfBoundsException();
                }
                return o;
            }
            @Override public int size() {
                return n;
            }
        };
    }

    public static void swap(TList<?> list, int i, int j) {
        @SuppressWarnings("unchecked")
        TList<Object> objList = (TList<Object>) list;
        Object tmp = objList.get(i);
        objList.set(i, objList.get(j));
        objList.set(j, tmp);
    }

    public static <T> void sort(TList<T> list, TComparator<? super T> c) {
        if (c == null) {
            c = TComparator.NaturalOrder.instance();
        }
        @SuppressWarnings("unchecked")
        T[] array = (T[]) new Object[list.size()];
        list.toArray(array);
        TArrays.sort(array, c);
        for (int i = 0; i < array.length; ++i) {
            list.set(i, array[i]);
        }
    }

    public static <T extends TComparable<? super T>> void sort(TList<T> list) {
        sort(list, TComparator.NaturalOrder.instance());
    }

    @SuppressWarnings("unchecked")
    public static void reverse(TList<?> list) {
        if (list instanceof RandomAccess) {
            reverse(list, 0, list.size());
        } else {
            TList<Object> randomAccess = new TArrayList<>(list);
            reverse(randomAccess, 0, randomAccess.size());
            list.clear();
            ((TList<Object>) list).addAll(randomAccess);
        }
    }

    public static <T> int binarySearch(TList<? extends TComparable<? super T>> list, T key) {
        return binarySearch(list, key, TComparator.NaturalOrder.instance());
    }

    public static <T> int binarySearch(TList<? extends T> list, T key, TComparator<? super T> c) {
        if (!(list instanceof TRandomAccess)) {
            list = new TArrayList<>(list);
        }
        if (c == null) {
            c = TComparator.NaturalOrder.instance();
        }
        int l = 0;
        int u = list.size() - 1;
        if (u < 0) {
            return -1;
        }
        while (true) {
            int i = (l + u) / 2;
            T e = list.get(i);
            int cmp = c.compare(e, key);
            if (cmp == 0) {
                return i;
            } else if (cmp > 0) {
                u = i - 1;
                if (u < l) {
                    return -i - 1;
                }
            } else {
                l = i + 1;
                if (l > u) {
                    return -i - 2;
                }
            }
        }
    }

    public static void shuffle(TList<?> list) {
        shuffle(list, new TRandom());
    }

    public static void shuffle(TList<?> list, TRandom rnd) {
        shuffle(list, (TRandomGenerator) rnd);
    }

    @SuppressWarnings("unchecked")
    public static void shuffle(TList<?> list, TRandomGenerator rnd) {
        if (list instanceof TRandomAccess) {
            shuffleRandomAccess(list, rnd);
        } else {
            TList<Object> randomAccess = new TArrayList<>(list);
            shuffleRandomAccess(randomAccess, rnd);
            list.clear();
            ((TList<Object>) list).addAll(randomAccess);
        }
    }

    private static void shuffleRandomAccess(TList<?> list, TRandomGenerator rnd) {
        for (int i = list.size() - 1; i > 0; --i) {
            int j = rnd.nextInt(i + 1);
            swap(list, i, j);
        }
    }

    public static <T> void fill(TList<? super T> list, T obj) {
        if (list instanceof RandomAccess) {
            for (int i = 0; i < list.size(); ++i) {
                list.set(i, obj);
            }
        } else {
            for (TListIterator<? super T> iter = list.listIterator(); iter.hasNext();) {
                iter.next();
                iter.set(obj);
            }
        }
    }

    public static <T> void copy(TList<? super T> dest, TList<? extends T> src) {
        if (src.size() > dest.size()) {
            throw new IndexOutOfBoundsException();
        }
        if (src instanceof RandomAccess && dest instanceof RandomAccess) {
            for (int i = 0; i < src.size(); ++i) {
                dest.set(i, src.get(i));
            }
        } else {
            TListIterator<? extends T> srcIter = src.listIterator();
            TListIterator<? super T> destIter = dest.listIterator();
            while (srcIter.hasNext()) {
                destIter.next();
                destIter.set(srcIter.next());
            }
        }
    }

    public static <T extends Object & TComparable<? super T>> T min(TCollection<? extends T> coll) {
        return min(coll, TComparator.NaturalOrder.instance());
    }

    public static <T> T min(TCollection<? extends T> coll, TComparator<? super T> comp) {
        if (comp == null) {
            comp = TComparator.NaturalOrder.instance();
        }
        TIterator<? extends T> iter = coll.iterator();
        T min = iter.next();
        while (iter.hasNext()) {
            T elem = iter.next();
            if (comp.compare(elem, min) < 0) {
                min = elem;
            }
        }
        return min;
    }

    public static <T extends Object & TComparable<? super T>> T max(TCollection<? extends T> coll) {
        return max(coll, TComparator.NaturalOrder.instance());
    }

    public static <T> T max(TCollection<? extends T> coll, TComparator<? super T> comp) {
        if (comp == null) {
            comp = TComparator.NaturalOrder.instance();
        }
        TIterator<? extends T> iter = coll.iterator();
        T max = iter.next();
        while (iter.hasNext()) {
            T elem = iter.next();
            if (comp.compare(elem, max) > 0) {
                max = elem;
            }
        }
        return max;
    }

    @SuppressWarnings("unchecked")
    public static void rotate(TList<?> list, int distance) {
        if (list instanceof TRandomAccess) {
            rotateRandomAccess(list, distance);
        } else {
            TList<Object> randomAccess = new TArrayList<>(list);
            rotateRandomAccess(randomAccess, distance);
            list.clear();
            ((TList<Object>) list).addAll(randomAccess);
        }
    }

    private static void rotateRandomAccess(TList<?> list, int distance) {
        distance %= list.size();
        if (distance < 0) {
            distance += list.size();
        }
        if (distance == 0) {
            return;
        }
        reverse(list, 0, list.size());
        reverse(list, 0, distance);
        reverse(list, distance, list.size());
    }

    private static void reverse(TList<?> list, int from, int to) {
        @SuppressWarnings("unchecked")
        TList<Object> safeList = (TList<Object>) list;
        int half = (from + to) / 2;
        int j = to - 1;
        for (int i = from; i < half; ++i, --j) {
            Object tmp = safeList.get(i);
            safeList.set(i, safeList.get(j));
            safeList.set(j, tmp);
        }
    }

    public static <T> boolean replaceAll(TList<T> list, T oldVal, T newVal) {
        TListIterator<T> iter = list.listIterator();
        boolean hasValue = false;
        while (iter.hasNext()) {
            if (TObjects.equals(iter.next(), oldVal)) {
                iter.set(newVal);
                hasValue = true;
            }
        }
        return hasValue;
    }

    public static int indexOfSubList(TList<?> source, TList<?> target) {
        int sz = source.size() - target.size();
        if (sz < 0) {
            return -1;
        }
        if (source instanceof RandomAccess) {
            source = new TArrayList<>(source);
        }
        outer: for (int i = 0; i <= sz; ++i) {
            int j = i;
            for (TIterator<?> iter = target.iterator(); iter.hasNext();) {
                if (!iter.next().equals(source.get(j++))) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    public static int lastIndexOfSubList(TList<?> source, TList<?> target) {
        int start = source.size() - target.size();
        if (start < 0) {
            return -1;
        }
        if (source instanceof RandomAccess) {
            source = new TArrayList<>(source);
        }
        outer: for (int i = start; i >= 0; --i) {
            int j = i;
            for (TIterator<?> iter = target.iterator(); iter.hasNext();) {
                if (!iter.next().equals(source.get(j++))) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    public static <T> TList<T> unmodifiableList(final TList<? extends T> list) {
        TObjects.requireNonNull(list);
        return list instanceof TRandomAccess ? new UnmodifiableRandomAccessList<>(list)
                : new UnmodifiableList<>(list);
    }

    private static class UnmodifiableList<T> extends TAbstractList<T> {
        private final TList<? extends T> list;

        UnmodifiableList(TList<? extends T> list) {
            this.list = list;
        }

        @Override
        public T get(int index) {
            return list.get(index);
        }

        @Override
        public int size() {
            return list.size();
        }

        @Override
        public boolean contains(Object value) {
            return list.contains(value);
        }

        @Override
        public int indexOf(Object value) {
            return list.indexOf(value);
        }

        @Override
        public int lastIndexOf(Object value) {
            return list.lastIndexOf(value);
        }

        @Override
        public Object[] toArray() {
            return list.toArray();
        }

        @Override
        public <S> S[] toArray(S[] array) {
            return list.toArray(array);
        }

        @Override
        public TIterator<T> iterator() {
            // Only the standard ArrayList is known to use AbstractList's iterator.
            // Subclasses can override iteration and must retain their own behavior.
            if (list.getClass() == TArrayList.class) {
                return TAbstractList.iterator((TArrayList<? extends T>) list, false);
            }
            return unmodifiableIterator(list.iterator());
        }

        @Override
        public TListIterator<T> listIterator(int index) {
            TListIterator<? extends T> iterator = list.listIterator(index);
            return new TListIterator<>() {
                @Override public boolean hasNext() {
                    return iterator.hasNext();
                }
                @Override public T next() {
                    return iterator.next();
                }
                @Override public boolean hasPrevious() {
                    return iterator.hasPrevious();
                }
                @Override public T previous() {
                    return iterator.previous();
                }
                @Override public int nextIndex() {
                    return iterator.nextIndex();
                }
                @Override public int previousIndex() {
                    return iterator.previousIndex();
                }
                @Override public void remove() {
                    throw new TUnsupportedOperationException();
                }
                @Override public void set(T value) {
                    throw new TUnsupportedOperationException();
                }
                @Override public void add(T value) {
                    throw new TUnsupportedOperationException();
                }
            };
        }

        @Override
        public TList<T> subList(int fromIndex, int toIndex) {
            return unmodifiableList(list.subList(fromIndex, toIndex));
        }

        @Override
        @Rename("equals")
        public boolean equals0(TObject other) {
            return other == this || list.equals(other);
        }

        @Override public int hashCode() {
            return list.hashCode();
        }
        @Override public String toString() {
            return list.toString();
        }
        @Override public boolean containsAll(TCollection<?> values) {
            return list.containsAll(values);
        }
        @Override public boolean isEmpty() {
            return list.isEmpty();
        }
        @Override public void forEach(Consumer<? super T> action) {
            list.forEach(action);
        }
        @Override public boolean add(T value) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean addAll(TCollection<? extends T> values) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean remove(Object value) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean removeAll(TCollection<?> values) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean retainAll(TCollection<?> values) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean removeIf(Predicate<? super T> predicate) {
            throw new TUnsupportedOperationException();
        }
        @Override public void clear() {
            throw new TUnsupportedOperationException();
        }
        @Override public void add(int index, T value) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean addAll(int index, TCollection<? extends T> values) {
            throw new TUnsupportedOperationException();
        }
        @Override public T set(int index, T value) {
            throw new TUnsupportedOperationException();
        }
        @Override public T remove(int index) {
            throw new TUnsupportedOperationException();
        }
        @Override public void replaceAll(TUnaryOperator<T> operator) {
            throw new TUnsupportedOperationException();
        }
        @Override public void sort(TComparator<? super T> comparator) {
            throw new TUnsupportedOperationException();
        }
    }

    private static class UnmodifiableRandomAccessList<T> extends UnmodifiableList<T> implements TRandomAccess {
        UnmodifiableRandomAccessList(TList<? extends T> list) {
            super(list);
        }
    }

    public static <T> TCollection<T> unmodifiableCollection(final TCollection<? extends T> c) {
        return new UnmodifiableCollection<>(TObjects.requireNonNull(c));
    }

    private static class UnmodifiableCollection<T> extends TAbstractCollection<T> {
        final TCollection<? extends T> collection;

        UnmodifiableCollection(TCollection<? extends T> collection) {
            this.collection = collection;
        }

        @Override public TIterator<T> iterator() {
            return unmodifiableIterator(collection.iterator());
        }
        @Override public int size() {
            return collection.size();
        }
        @Override public boolean isEmpty() {
            return collection.isEmpty();
        }
        @Override public boolean contains(Object value) {
            return collection.contains(value);
        }
        @Override public boolean containsAll(TCollection<?> values) {
            return collection.containsAll(values);
        }
        @Override public Object[] toArray() {
            return collection.toArray();
        }
        @Override public <S> S[] toArray(S[] array) {
            return collection.toArray(array);
        }
        @Override public String toString() {
            return collection.toString();
        }
        @Override public void forEach(Consumer<? super T> action) {
            collection.forEach(action);
        }
        @Override public boolean add(T value) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean addAll(TCollection<? extends T> values) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean remove(Object value) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean removeAll(TCollection<?> values) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean retainAll(TCollection<?> values) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean removeIf(Predicate<? super T> predicate) {
            throw new TUnsupportedOperationException();
        }
        @Override public void clear() {
            throw new TUnsupportedOperationException();
        }
    }

    private static <T> TIterator<T> unmodifiableIterator(final TIterator<? extends T> c) {
        return new TIterator<>() {
            @Override public boolean hasNext() {
                return c.hasNext();
            }
            @Override public T next() {
                return c.next();
            }
            @Override public void remove() {
                throw new TUnsupportedOperationException();
            }
            @Override public void forEachRemaining(Consumer<? super T> action) {
                c.forEachRemaining(action);
            }
        };
    }

    public static <T> TSet<T> unmodifiableSet(final TSet<? extends T> s) {
        return new UnmodifiableSet<>(TObjects.requireNonNull(s));
    }

    private static class UnmodifiableSet<T> extends UnmodifiableCollection<T> implements TSet<T> {
        UnmodifiableSet(TSet<? extends T> set) {
            super(set);
        }

        @Override public boolean equals(Object other) {
            return other == this || collection.equals(other);
        }
        @Override public int hashCode() {
            return collection.hashCode();
        }
    }

    public static <T> TSortedSet<T> unmodifiableSortedSet(TSortedSet<T> s) {
        TObjects.requireNonNull(s);
        return new TUnmodifiableSortedSet<>(s);
    }

    public static <K, V> TMap<K, V> unmodifiableMap(TMap<? extends K, ? extends V> m) {
        TObjects.requireNonNull(m);
        return new TAbstractMap<>() {
            private TSet<Entry<K, V>> entries;

            @Override public int size() {
                return m.size();
            }
            @Override public boolean isEmpty() {
                return m.isEmpty();
            }
            @Override public boolean containsKey(Object key) {
                return m.containsKey(key);
            }
            @Override public boolean containsValue(Object value) {
                return m.containsValue(value);
            }
            @Override public V get(Object key) {
                return m.get(key);
            }
            @Override public TSet<Entry<K, V>> entrySet() {
                if (entries == null) {
                    entries = unmodifiableMapEntrySet(m.entrySet());
                }
                return entries;
            }
            @Override public TSet<K> keySet() {
                if (cachedKeySet == null) {
                    cachedKeySet = unmodifiableSet(m.keySet());
                }
                return cachedKeySet;
            }
            @Override public TCollection<V> values() {
                if (cachedValues == null) {
                    cachedValues = unmodifiableCollection(m.values());
                }
                return cachedValues;
            }
            @Override
            @SuppressWarnings("unchecked")
            public V getOrDefault(Object key, V defaultValue) {
                return ((TMap<K, V>) m).getOrDefault(key, defaultValue);
            }
            @Override public void forEach(BiConsumer<? super K, ? super V> action) {
                m.forEach(action);
            }
            @Override public boolean equals(Object other) {
                return other == this || m.equals(other);
            }
            @Override public int hashCode() {
                return m.hashCode();
            }
            @Override public String toString() {
                return m.toString();
            }
            @Override public V put(K key, V value) {
                throw new TUnsupportedOperationException();
            }
            @Override public void putAll(TMap<? extends K, ? extends V> values) {
                throw new TUnsupportedOperationException();
            }
            @Override public V remove(Object key) {
                throw new TUnsupportedOperationException();
            }
            @Override public void clear() {
                throw new TUnsupportedOperationException();
            }
            @Override public V putIfAbsent(K key, V value) {
                throw new TUnsupportedOperationException();
            }
            @Override public boolean remove(Object key, Object value) {
                throw new TUnsupportedOperationException();
            }
            @Override public boolean replace(K key, V oldValue, V newValue) {
                throw new TUnsupportedOperationException();
            }
            @Override public V replace(K key, V value) {
                throw new TUnsupportedOperationException();
            }
            @Override public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
                throw new TUnsupportedOperationException();
            }
            @Override public V computeIfAbsent(K key, Function<? super K, ? extends V> function) {
                throw new TUnsupportedOperationException();
            }
            @Override public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> function) {
                throw new TUnsupportedOperationException();
            }
            @Override public V compute(K key, BiFunction<? super K, ? super V, ? extends V> function) {
                throw new TUnsupportedOperationException();
            }
            @Override public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> function) {
                throw new TUnsupportedOperationException();
            }
        };
    }

    private static <K, V> TSet<Entry<K, V>> unmodifiableMapEntrySet(
            TSet<? extends Entry<? extends K, ? extends V>> entries) {
        return new UnmodifiableEntrySet<>(entries);
    }

    private static class UnmodifiableEntrySet<K, V> extends UnmodifiableCollection<Entry<K, V>>
            implements TSet<Entry<K, V>> {
        private final TSet<? extends Entry<? extends K, ? extends V>> entries;

        @SuppressWarnings({ "unchecked", "rawtypes" })
        UnmodifiableEntrySet(TSet<? extends Entry<? extends K, ? extends V>> entries) {
            super((TCollection) entries);
            this.entries = entries;
        }

        @Override public TIterator<Entry<K, V>> iterator() {
            TIterator<? extends Entry<? extends K, ? extends V>> iterator = entries.iterator();
            return new TIterator<>() {
                @Override public boolean hasNext() {
                    return iterator.hasNext();
                }
                @Override public Entry<K, V> next() {
                    return new UnmodifiableEntry<>(iterator.next());
                }
                @Override public void remove() {
                    throw new TUnsupportedOperationException();
                }
            };
        }
        @Override public void forEach(Consumer<? super Entry<K, V>> action) {
            TObjects.requireNonNull(action);
            entries.forEach(entry -> action.accept(new UnmodifiableEntry<>(entry)));
        }
        @Override public Object[] toArray() {
            Object[] array = entries.toArray();
            for (int i = 0; i < array.length; ++i) {
                @SuppressWarnings("unchecked")
                Entry<? extends K, ? extends V> entry = (Entry<? extends K, ? extends V>) array[i];
                array[i] = new UnmodifiableEntry<>(entry);
            }
            return array;
        }
        @Override
        @SuppressWarnings("unchecked")
        public <S> S[] toArray(S[] array) {
            // Never place mutable backing entries in the caller's array, even temporarily.
            Object[] entries = toArray();
            if (array.length < entries.length) {
                array = (S[]) Array.newInstance(array.getClass().getComponentType(), entries.length);
            }
            System.arraycopy(entries, 0, array, 0, entries.length);
            if (array.length > entries.length) {
                array[entries.length] = null;
            }
            return array;
        }
        @Override public boolean contains(Object value) {
            // A caller's Entry.equals must never receive a mutable backing entry.
            return value instanceof Entry && entries.contains(new UnmodifiableEntry<>((Entry<?, ?>) value));
        }
        @Override public boolean containsAll(TCollection<?> values) {
            for (TIterator<?> iterator = values.iterator(); iterator.hasNext();) {
                if (!contains(iterator.next())) {
                    return false;
                }
            }
            return true;
        }
        @Override public boolean equals(Object other) {
            if (other == this) {
                return true;
            }
            if (!(other instanceof TSet)) {
                return false;
            }
            TSet<?> set = (TSet<?>) other;
            return set.size() == size() && containsAll(set);
        }
        @Override public int hashCode() {
            return entries.hashCode();
        }
    }

    private static class UnmodifiableEntry<K, V> implements Entry<K, V> {
        private final Entry<? extends K, ? extends V> entry;

        UnmodifiableEntry(Entry<? extends K, ? extends V> entry) {
            this.entry = entry;
        }

        @Override public K getKey() {
            return entry.getKey();
        }
        @Override public V getValue() {
            return entry.getValue();
        }
        @Override public V setValue(V value) {
            throw new TUnsupportedOperationException();
        }
        @Override public boolean equals(Object other) {
            if (!(other instanceof Entry)) {
                return false;
            }
            Entry<?, ?> otherEntry = (Entry<?, ?>) other;
            return TObjects.equals(getKey(), otherEntry.getKey())
                    && TObjects.equals(getValue(), otherEntry.getValue());
        }
        @Override public int hashCode() {
            return entry.hashCode();
        }
        @Override public String toString() {
            return entry.toString();
        }
    }

    public static <K, V> TSequencedMap<K, V> unmodifiableSequencedMap(TSequencedMap<? extends K, ? extends V> m) {
        TObjects.requireNonNull(m);
        return new TUnmodifiableSequencedMap<>(m);
    }

    public static <K, V> TSortedMap<K, V> unmodifiableSortedMap(TSortedMap<K, ? extends V> m) {
        TObjects.requireNonNull(m);
        return new TUnmodifiableSortedMap<>(m);
    }

    public static <T> TCollection<T> synchronizedCollection(TCollection<T> c) {
        return c;
    }

    public static <T> TSet<T> synchronizedSet(TSet<T> s) {
        return s;
    }

    public static <T> TList<T> synchronizedList(TList<T> list) {
        return list;
    }

    public static <K, V> TMap<K, V> synchronizedMap(TMap<K, V> m) {
        return m;
    }

    @SuppressWarnings("unchecked")
    public static <T> TComparator<T> reverseOrder() {
        return (TComparator<T>) reverseOrder;
    }

    @SuppressWarnings("unchecked")
    private static TComparator<Object> reverseOrder = (o1, o2) -> ((TComparable<Object>) o2).compareTo(o1);

    public static <T> TComparator<T> reverseOrder(final TComparator<T> cmp) {
        if (cmp == null) {
            return reverseOrder();
        }
        return (o1, o2) -> -cmp.compare(o1, o2);
    }

    public static <T> TEnumeration<T> enumeration(TCollection<T> c) {
        final TIterator<T> iter = c.iterator();
        return new TEnumeration<>() {
            @Override public boolean hasMoreElements() {
                return iter.hasNext();
            }
            @Override public T nextElement() {
                return iter.next();
            }
        };
    }

    public static <T> TArrayList<T> list(TEnumeration<T> e) {
        TArrayList<T> list = new TArrayList<>();
        while (e.hasMoreElements()) {
            list.add(e.nextElement());
        }
        return list;
    }

    public static <E> TCollection<E> checkedCollection(TCollection<E> c, Class<E> type) {
        return new TCheckedCollection<>(c, type);
    }

    public static <E> TSet<E> checkedSet(TSet<E> s, Class<E> type) {
        return new TCheckedSet<>(s, type);
    }

    public static <E> TList<E> checkedList(TList<E> list, Class<E> type) {
        return new TCheckedList<>(list, type);
    }

    public static <K, V> TMap<K, V> checkedMap(TMap<K, V> m, Class<K> keyType, Class<V> valueType) {
        return new TCheckedMap<>(m, keyType, valueType);
    }

    public static int frequency(TCollection<?> c, Object o) {
        int freq = 0;
        for (TIterator<?> iter = c.iterator(); iter.hasNext();) {
            if (TObjects.equals(iter.next(), o)) {
                ++freq;
            }
        }
        return freq;
    }

    public static boolean disjoint(TCollection<?> c1, TCollection<?> c2) {
        if (c1.size() > c2.size()) {
            TCollection<?> tmp = c1;
            c1 = c2;
            c2 = tmp;
        }
        for (TIterator<?> iter = c1.iterator(); iter.hasNext();) {
            if (c2.contains(iter.next())) {
                return false;
            }
        }
        return true;
    }

    @SafeVarargs
    public static <T> boolean addAll(TCollection<? super T> c, T... elements) {
        return c.addAll(TArrays.asList(elements));
    }

    public static <E> TSet<E> newSetFromMap(TMap<E, TBoolean> map) {
        if (!map.isEmpty()) {
            throw new IllegalArgumentException();
        }
        return new TSetFromMap<>(map);
    }

    public static <E> TSequencedSet<E> newSequencedSetFromMap(TSequencedMap<E, TBoolean> map) {
        if (!map.isEmpty()) {
            throw new IllegalArgumentException();
        }
        return new TSetFromMap.SequencedSetFromMap<E>(map);
    }
}
