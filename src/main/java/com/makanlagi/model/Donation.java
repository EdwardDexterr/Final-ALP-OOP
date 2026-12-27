package main.java.com.makanlagi.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Donation {
    private String donationId, title, pickupNotes;
    private FoodProvider provider;
    private DonationStatus status = DonationStatus.AVAILABLE;
    private List<FoodItem> items = new ArrayList<>();
    private List<DonationBundle> bundles = new ArrayList<>();
    private boolean posted = false;

    public Donation(String donationId, String title, FoodProvider provider, String pickupNotes) {
        this.donationId = Validation.requireNonBlank(donationId, "donationId");
        this.title = Validation.requireNonBlank(title, "title");
        this.provider = Validation.requireNonNull(provider, "provider");
        this.pickupNotes = pickupNotes == null ? "" : pickupNotes;
    }

    public Donation(String donationId, String title, FoodProvider provider) {
        this(donationId, title, provider, "");
    }

    public String getDonationId() {
        return donationId;
    }

    public String getTitle() {
        return title;
    }

    public String getPickupNotes() {
        return pickupNotes;
    }

    public FoodProvider getProvider() {
        return provider;
    }

    public DonationStatus getStatus() {
        return status;
    }

    public List<FoodItem> getItems() {
        return new ArrayList<>(items);
    }

    public List<DonationBundle> getBundles() {
        return new ArrayList<>(bundles);
    }

    public void addFoodItem(FoodItem item) {
        if(posted) {throw new IllegalStateException("Cannot add food item after posted");}

        if(item == null || item.isAttached()) {
            throw new IllegalArgumentException("item is null or attached");
        }

        items.add(item);
        item.markAttached();
    }

    public void addBundle(DonationBundle bundle)  {
        if(posted) {throw new IllegalStateException("Cannot add bundle after posted");}

        if(bundle == null || bundle.isAttached()) {
            throw new IllegalArgumentException("bundle is null or attached");
        }

        bundle.seal();
        bundles.add(bundle);
        bundle.markAttached();
    }

    public boolean isPosted() {
        return posted;
    }

    public boolean isEmpty() {
        return items.isEmpty() && bundles.isEmpty();
    }

    public int getTotalPortions() {
        int total = 0;

        for (FoodItem item : items) {
            total += item.getPortions();
        }

        for (DonationBundle bundle : bundles) {
            total += bundle.countTotalPortions();
        }

        return total;
    }

    public double getMinHoursUntilUnsafe(LocalDateTime now) {
        double minHours = Double.MAX_VALUE;
        if (now == null) {
            throw new IllegalArgumentException("now must not be null");
        }

        List<Perishable> perishables = new ArrayList<>();
        perishables.addAll(items);
        perishables.addAll(bundles);

        for (int i = 0; i < perishables.size(); i++) {
            if((perishables.get(i).hoursUntilUnsafe(now)) < minHours) {
                minHours = perishables.get(i).hoursUntilUnsafe(now);
            }
        }

        return minHours;
    }

    public double getMinHoursUntilUnsafe() {
        return getMinHoursUntilUnsafe(LocalDateTime.now());
    }

    public boolean isNearUnsafe(double thresholdHours) {
        Validation.requireValidThreshold(thresholdHours);
        return getMinHoursUntilUnsafe() <= thresholdHours;
    }

    void markPosted() {
        if (posted) {
            throw new IllegalStateException("Cannot mark posted after posted");
        }
        posted = true;
    }

    void markClaimed() {
        if (!DonationStatus.AVAILABLE.equals(status)) {
            throw new IllegalStateException("The donation is not available or claimed.");
        }

        status = DonationStatus.CLAIMED;
    }

    void releaseClaim() {
        if (!DonationStatus.CLAIMED.equals(status)) {
            throw new IllegalStateException("The donation is already claimed");
        }

        status = DonationStatus.AVAILABLE;
    }

    void markPickedUp() {
        if (!DonationStatus.CLAIMED.equals(status)) {
            throw new IllegalStateException("The donation is not claimed");
        }

        status = DonationStatus.PICKED_UP;
    }

    void markExpired() {
        if (!DonationStatus.AVAILABLE.equals(status) && !DonationStatus.CLAIMED.equals(status)) {
            throw new IllegalStateException("TThe donation cannot be expired");
        }
        status = DonationStatus.EXPIRED;
    }

}