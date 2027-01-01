package com.makanlagi.model;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Queue;

public class DonationBoard {
    private final List<FoodProvider> providers = new ArrayList<>();
    private final List<Recipient> recipients = new ArrayList<>();
    private final List<Volunteer> volunteers = new ArrayList<>();
    private final List<Donation> donations = new ArrayList<>();
    private final List<PickupRequest> allRequests = new ArrayList<>();
    private final Queue<PickupRequest> pickupQueue = new ArrayDeque<>();
    private final PickupHistory pickupHistory = new PickupHistory();
    private int donationCounter = 0;
    private int requestCounter = 0;

    public String nextDonationId() {
        donationCounter++;
        return String.format("D-%03d", donationCounter);
    }

    public String nextRequestId() {
        requestCounter++;
        return String.format("Q-%03d", requestCounter);
    }

    public void registerProvider(FoodProvider provider) {
        Validation.requireNonNull(provider, "provider");
        ensureUniqueUserId(providers, provider.getUserId(), "Provider");
        providers.add(provider);
    }

    public void registerRecipient(Recipient recipient) {
        Validation.requireNonNull(recipient, "recipient");
        ensureUniqueUserId(recipients, recipient.getUserId(), "Recipient");
        recipients.add(recipient);
    }

    public void registerVolunteer(Volunteer volunteer) {
        Validation.requireNonNull(volunteer, "volunteer");
        ensureUniqueUserId(volunteers, volunteer.getUserId(), "Volunteer");
        volunteers.add(volunteer);
    }

    public List<FoodProvider> getProviders() {
        return new ArrayList<>(providers);
    }

    public List<Recipient> getRecipients() {
        return new ArrayList<>(recipients);
    }

    public List<Volunteer> getVolunteers() {
        refreshExpiry();
        return new ArrayList<>(volunteers);
    }

    public List<Volunteer> getAvailableVolunteers() {
        refreshExpiry();
        List<Volunteer> available = new ArrayList<>();
        for (Volunteer volunteer : volunteers) {
            if (volunteer.isAvailable()) {
                available.add(volunteer);
            }
        }
        return available;
    }

    public void postDonation(Donation donation) {
        Validation.requireNonNull(donation, "donation");
        String donationId = donation.getDonationId();
        for (Donation existing : donations) {
            if (existing.getDonationId().equals(donationId)) {
                throw new IllegalArgumentException("Duplicate donation ID: " + donationId);
            }
        }
        if (!isProviderRegistered(donation.getProvider().getUserId())) {
            throw new IllegalArgumentException("Unregistered provider: " + donation.getProvider().getUserId());
        }
        if (donation.isEmpty()) {
            throw new IllegalArgumentException("Cannot post an empty donation: " + donationId);
        }
        if (donation.getMinHoursUntilUnsafe() <= 0.0) {
            throw new IllegalArgumentException("Cannot post an already expired donation: " + donationId);
        }
        if (donation.isPosted()) {
            throw new IllegalArgumentException("Donation is already posted: " + donationId);
        }

        donation.markPosted();
        donations.add(donation);
        donation.getProvider().recordPosted();
    }

    public PickupRequest submitPickupRequest(String requestId, String donationId, String recipientId) {
        refreshExpiry();
        String trimmedRequestId = Validation.requireNonBlank(requestId, "requestId");
        for (PickupRequest existing : allRequests) {
            if (existing.getRequestId().equals(trimmedRequestId)) {
                throw new IllegalArgumentException("Duplicate request ID: " + trimmedRequestId);
            }
        }

        Donation donation = findDonation(donationId);
        Recipient recipient = findRecipient(recipientId);

        if (donation.getStatus() != DonationStatus.AVAILABLE) {
            throw new IllegalStateException("Donation is not available: " + donation.getDonationId());
        }

        PickupRequest request = new PickupRequest(trimmedRequestId, donation, recipient);
        donation.markClaimed();
        allRequests.add(request);
        pickupQueue.offer(request);
        return request;
    }

    public void cancelRequest(String requestId) {
        refreshExpiry();
        PickupRequest request = findRequest(requestId);
        request.cancel();
        if (request.getDonation().getStatus() == DonationStatus.CLAIMED) {
            request.getDonation().releaseClaim();
        }
    }

    public Optional<PickupRequest> peekNextRequest() {
        refreshExpiry();
        discardCancelledQueueHeads();
        return Optional.ofNullable(pickupQueue.peek());
    }

    public PickupRequest assignNextRequest(String volunteerId) {
        refreshExpiry();
        Volunteer volunteer = findVolunteer(volunteerId);
        discardCancelledQueueHeads();
        if (pickupQueue.isEmpty()) {
            throw new IllegalStateException("No pending requests");
        }
        if (!volunteer.isAvailable()) {
            throw new IllegalStateException("Volunteer is currently busy: " + volunteer.getUserId());
        }

        PickupRequest nextRequest = pickupQueue.poll();
        nextRequest.assignVolunteer(volunteer);
        return nextRequest;
    }

    public void markRequestPickedUp(String requestId) {
        PickupRequest request = findRequest(requestId);
        refreshExpiry();
        if (request.getStatus() == PickupStatus.CANCELLED) {
            throw new IllegalStateException("Cannot complete a cancelled or expired request: " + request.getRequestId());
        }
        request.complete();
        pickupHistory.recordPickup(request);
    }

    public int expireOverdueDonations() {
        return expireOverdueDonations(LocalDateTime.now());
    }

    public int expireOverdueDonations(LocalDateTime now) {
        Validation.requireNonNull(now, "now");
        int expiredCount = 0;
        for (Donation donation : donations) {
            if (donation.getStatus().isActive() && donation.getMinHoursUntilUnsafe(now) <= 0.0) {
                donation.markExpired();
                expiredCount++;
                cancelActiveRequestsForDonation(donation);
            }
        }
        return expiredCount;
    }

    public List<Donation> getDonationsNearUnsafe(double thresholdHours) {
        Validation.requireValidThreshold(thresholdHours);
        refreshExpiry();
        List<Donation> result = new ArrayList<>();
        for (Donation donation : donations) {
            if (donation.getStatus().isActive() && donation.getMinHoursUntilUnsafe() <= thresholdHours) {
                result.add(donation);
            }
        }
        return result;
    }

    public List<Donation> getDonationsSortedByUrgency() {
        refreshExpiry();
        List<Donation> active = new ArrayList<>();
        for (Donation donation : donations) {
            if (donation.getStatus().isActive()) {
                active.add(donation);
            }
        }
        Collections.sort(active, new Comparator<Donation>() {
            @Override
            public int compare(Donation a, Donation b) {
                return Double.compare(a.getMinHoursUntilUnsafe(), b.getMinHoursUntilUnsafe());
            }
        });
        return active;
    }

    public int getTotalPortionsRescued() {
        refreshExpiry();
        int total = 0;
        for (Donation donation : donations) {
            if (donation.getStatus() == DonationStatus.PICKED_UP) {
                total += donation.getTotalPortions();
            }
        }
        return total;
    }

    public List<Donation> getAllDonations() {
        refreshExpiry();
        return new ArrayList<>(donations);
    }

    public List<PickupRequest> getAllRequests() {
        refreshExpiry();
        return new ArrayList<>(allRequests);
    }

    public List<PickupRequest> getPendingRequests() {
        refreshExpiry();
        List<PickupRequest> pending = new ArrayList<>();
        for (PickupRequest request : allRequests) {
            if (request.getStatus() == PickupStatus.PENDING) {
                pending.add(request);
            }
        }
        return pending;
    }

    public List<PickupRequest> getPickupHistory() {
        return pickupHistory.getRecentPickups();
    }

    public Optional<PickupRequest> getLatestCompletedPickup() {
        return pickupHistory.peekLatest();
    }

    public PickupRequest undoLatestPickup() {
    PickupRequest popped = pickupHistory.popLatest();
    allRequests.remove(popped);
    return popped; 
    } // so that popLatest() can be utilized

    private void refreshExpiry() {
        expireOverdueDonations(LocalDateTime.now());
    }

    private void discardCancelledQueueHeads() {
        while (!pickupQueue.isEmpty() && pickupQueue.peek().getStatus() == PickupStatus.CANCELLED) {
            pickupQueue.poll();
        }
    }

    private void cancelActiveRequestsForDonation(Donation donation) {
        for (PickupRequest request : allRequests) {
            if (request.getDonation() == donation
                    && (request.getStatus() == PickupStatus.PENDING || request.getStatus() == PickupStatus.ASSIGNED)) {
                request.cancel();
            }
        }
    }

    private <T extends User> void ensureUniqueUserId(List<T> users, String userId, String role) {
        for (T existing : users) {
            if (existing.getUserId().equals(userId)) {
                throw new IllegalArgumentException("Duplicate " + role + " ID: " + userId);
            }
        }
    }

    private boolean isProviderRegistered(String providerId) {
        for (FoodProvider provider : providers) {
            if (provider.getUserId().equals(providerId)) {
                return true;
            }
        }
        return false;
    }

    private Donation findDonation(String donationId) {
        String id = Validation.requireNonBlank(donationId, "donationId");
        for (Donation donation : donations) {
            if (donation.getDonationId().equals(id)) {
                return donation;
            }
        }
        throw new IllegalArgumentException("Unknown donation ID: " + id);
    }

    private Recipient findRecipient(String recipientId) {
        String id = Validation.requireNonBlank(recipientId, "recipientId");
        for (Recipient recipient : recipients) {
            if (recipient.getUserId().equals(id)) {
                return recipient;
            }
        }
        throw new IllegalArgumentException("Unknown recipient ID: " + id);
    }

    private Volunteer findVolunteer(String volunteerId) {
        String id = Validation.requireNonBlank(volunteerId, "volunteerId");
        for (Volunteer volunteer : volunteers) {
            if (volunteer.getUserId().equals(id)) {
                return volunteer;
            }
        }
        throw new IllegalArgumentException("Unknown volunteer ID: " + id);
    }

    private PickupRequest findRequest(String requestId) {
        String id = Validation.requireNonBlank(requestId, "requestId");
        for (PickupRequest request : allRequests) {
            if (request.getRequestId().equals(id)) {
                return request;
            }
        }
        throw new IllegalArgumentException("Unknown request ID: " + id);
    }
}
