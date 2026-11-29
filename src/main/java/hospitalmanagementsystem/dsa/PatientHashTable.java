package hospitalmanagementsystem.dsa;

import hospitalmanagementsystem.model.Patient;

// Hash table (separate chaining): patient ID -> Patient
public class PatientHashTable {

    private static class Entry {
        int key;
        Patient value;
        Entry next;

        Entry(int k, Patient v, Entry n) {
            key = k;
            value = v;
            next = n;
        }
    }

    private Entry[] buckets = new Entry[16];
    private int size;

    private int index(int key, int length) {
        return (key & 0x7fffffff) % length;
    }

    public boolean put(int id, Patient p) {
        if (p == null || containsKey(id)) return false;
        if (size >= buckets.length * 3 / 4) resize();
        int i = index(id, buckets.length);
        buckets[i] = new Entry(id, p, buckets[i]);
        size++;
        return true;
    }

    public Patient get(int id) {
        for (Entry e = buckets[index(id, buckets.length)]; e != null; e = e.next)
            if (e.key == id) return e.value;
        return null;
    }

    public boolean containsKey(int id) {
        return get(id) != null;
    }

    public boolean remove(int id) {
        int i = index(id, buckets.length);
        for (Entry e = buckets[i], prev = null; e != null; prev = e, e = e.next) {
            if (e.key == id) {
                if (prev == null) buckets[i] = e.next;
                else prev.next = e.next;
                size--;
                return true;
            }
        }
        return false;
    }

    public int size() {
        return size;
    }

    // Doubles the buckets and re-inserts every entry
    private void resize() {
        Entry[] old = buckets;
        buckets = new Entry[old.length * 2];
        for (Entry e : old) {
            while (e != null) {
                Entry next = e.next;
                int i = index(e.key, buckets.length);
                e.next = buckets[i];
                buckets[i] = e;
                e = next;
            }
        }
    }
}