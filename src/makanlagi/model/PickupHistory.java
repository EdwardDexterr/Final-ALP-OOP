package makanlagi.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

public class PickupHistory {
    private final Deque<PickupRequest> historyStack;

    public PickupHistory() {
        this.historyStack = new ArrayDeque<>();
    }

    void recordPickup(PickupRequest request) {
        Validation.requireNonNull(request, "request");
        historyStack.push(request);
    }

    public Optional<PickupRequest> peekLatest() {
        return Optional.ofNullable(historyStack.peek());
    }

    PickupRequest popLatest() {
        if (historyStack.isEmpty()) {
            throw new IllegalStateException("Pickup history is empty");
        }
        return historyStack.pop();
    }

    public List<PickupRequest> getRecentPickups() {
        return new ArrayList<>(historyStack);
    }

    public int size() {
        return historyStack.size();
    }

    public boolean isEmpty() {
        return historyStack.isEmpty();
    }
}