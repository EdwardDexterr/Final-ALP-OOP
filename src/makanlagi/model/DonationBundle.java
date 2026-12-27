package makanlagi.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DonationBundle implements Perishable {
    private final String bundleId;
    private final String bundleName;
    private final List<FoodItem> items;
    private final List<DonationBundle> subBundles;
    private boolean sealed;
    private boolean attached;

    public DonationBundle(String bundleId, String bundleName) {
        this.bundleId = Validation.requireNonBlank(bundleId, "bundleId");
        this.bundleName = Validation.requireNonBlank(bundleName, "bundleName");
        this.items = new ArrayList<>();
        this.subBundles = new ArrayList<>();
        this.sealed = false;
        this.attached = false;
    }

    public String getBundleId() {
        return bundleId;
    }

    public String getBundleName() {
        return bundleName;
    }

    public boolean isSealed() {
        return sealed;
    }

    public void addItem(FoodItem item) {
        if (sealed) {
            throw new IllegalStateException("Cannot modify a sealed bundle: " + bundleId);
        }
        Validation.requireNonNull(item, "item");
        if (item.isAttached()) {
            throw new IllegalArgumentException("Food item is already attached: " + item.getItemId());
        }
        items.add(item);
        item.markAttached();
    }

    public void addSubBundle(DonationBundle b) {
        if (sealed) {
            throw new IllegalStateException("Cannot modify a sealed bundle: " + bundleId);
        }
        Validation.requireNonNull(b, "subBundle");
        if (b.contains(this)) {
            throw new IllegalArgumentException("Cycle detected: cannot add bundle " + b.getBundleId() + " to " + bundleId);
        }
        if (b.isAttached()) {
            throw new IllegalArgumentException("Sub-bundle is already attached: " + b.getBundleId());
        }
        subBundles.add(b);
        b.markAttached();
    }

    public List<FoodItem> getItems() {
        return new ArrayList<>(items);
    }

    public List<DonationBundle> getSubBundles() {
        return new ArrayList<>(subBundles);
    }

    public boolean contains(DonationBundle target) {
        if (this == target) {
            return true;
        }
        for (DonationBundle sub : subBundles) {
            if (sub.contains(target)) {
                return true;
            }
        }
        return false;
    }

    public boolean isEmpty() {
        if (!items.isEmpty()) {
            return false;
        }
        for (DonationBundle sub : subBundles) {
            if (!sub.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public int countTotalPortions() {
        int total = 0;
        for (FoodItem item : items) {
            total += item.getPortions();
        }
        for (DonationBundle sub : subBundles) {
            total += sub.countTotalPortions();
        }
        return total;
    }

    @Override
    public double hoursUntilUnsafe(LocalDateTime now) {
        Validation.requireNonNull(now, "now");
        double minHours = Double.MAX_VALUE;
        for (FoodItem item : items) {
            minHours = Math.min(minHours, item.hoursUntilUnsafe(now));
        }
        for (DonationBundle sub : subBundles) {
            minHours = Math.min(minHours, sub.hoursUntilUnsafe(now));
        }
        return minHours;
    }

    void seal() {
        this.sealed = true;
        for (DonationBundle sub : subBundles) {
            sub.seal();
        }
    }

    boolean isAttached() {
        return attached;
    }

    void markAttached() {
        this.attached = true;
    }
}