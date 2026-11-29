package hospitalmanagementsystem.dsa;

import hospitalmanagementsystem.model.Appointments;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

// Binary min-heap: highest urgency first, then lowest appointment ID
public class AppointmentPriorityQueue {

    private Appointments[] heap = new Appointments[16];
    private int size;
    private final Comparator<Appointments> cmp;

    public AppointmentPriorityQueue() {
        this((a, b) -> {
            int c = Integer.compare(b.getNumericUrgency(), a.getNumericUrgency());
            return c != 0 ? c : Integer.compare(a.getAppointmentId(), b.getAppointmentId());
        });
    }

    public AppointmentPriorityQueue(Comparator<Appointments> cmp) {
        this.cmp = cmp;
    }

    public void addAppointment(Appointments a) {
        if (a == null) return;
        if (size == heap.length) heap = Arrays.copyOf(heap, size * 2);
        heap[size] = a;
        siftUp(size++);
    }

    public Appointments processNextAppointment() {
        if (size == 0) return null;
        Appointments top = heap[0];
        removeAt(0);
        return top;
    }

    public Appointments peekNextAppointment() {
        return size == 0 ? null : heap[0];
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public boolean removeAppointment(Appointments a) {
        for (int i = 0; i < size; i++) {
            if (heap[i].equals(a)) {
                removeAt(i);
                return true;
            }
        }
        return false;
    }

    // Copy of the queue in priority order (the heap array itself is not fully sorted)
    public List<Appointments> getAllAppointments() {
        List<Appointments> list = new ArrayList<>(Arrays.asList(heap).subList(0, size));
        list.sort(cmp);
        return list;
    }

    private void removeAt(int i) {
        Appointments moved = heap[--size];
        heap[size] = null;
        if (i == size) return;
        heap[i] = moved;
        siftDown(i);
        if (heap[i] == moved) siftUp(i);
    }

    private void siftUp(int i) {
        while (i > 0 && cmp.compare(heap[i], heap[(i - 1) / 2]) < 0) {
            swap(i, (i - 1) / 2);
            i = (i - 1) / 2;
        }
    }

    private void siftDown(int i) {
        while (true) {
            int best = i, l = 2 * i + 1, r = l + 1;
            if (l < size && cmp.compare(heap[l], heap[best]) < 0) best = l;
            if (r < size && cmp.compare(heap[r], heap[best]) < 0) best = r;
            if (best == i) return;
            swap(i, best);
            i = best;
        }
    }

    private void swap(int i, int j) {
        Appointments t = heap[i];
        heap[i] = heap[j];
        heap[j] = t;
    }
}
