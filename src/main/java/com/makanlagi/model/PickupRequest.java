package com.makanlagi.model;

public class PickupRequest {
    private final String requestId;
    private final Donation donation;
    private final Recipient recipient;
    private Volunteer assignedVolunteer;
    private PickupStatus status;

    PickupRequest(String requestId, Donation donation, Recipient recipient) {
        this.requestId = Validation.requireNonBlank(requestId, "requestId");
        this.donation = Validation.requireNonNull(donation, "donation");
        this.recipient = Validation.requireNonNull(recipient, "recipient");
        this.assignedVolunteer = null;
        this.status = PickupStatus.PENDING;
    }

    public String getRequestId() {
        return requestId;
    }

    public Donation getDonation() {
        return donation;
    }

    public Recipient getRecipient() {
        return recipient;
    }

    public Volunteer getAssignedVolunteer() {
        return assignedVolunteer;
    }

    public PickupStatus getStatus() {
        return status;
    }

    void assignVolunteer(Volunteer volunteer) {
        Validation.requireNonNull(volunteer, "volunteer");
        if (status != PickupStatus.PENDING) {
            throw new IllegalStateException("Request " + requestId + " is not pending");
        }
        if (!volunteer.isAvailable()) {
            throw new IllegalStateException("Volunteer " + volunteer.getUserId() + " is not available");
        }
        this.assignedVolunteer = volunteer;
        this.status = PickupStatus.ASSIGNED;
        volunteer.markBusy();
    }

    void complete() {
        if (status != PickupStatus.ASSIGNED) {
            throw new IllegalStateException("Request " + requestId + " must be assigned before completion");
        }
        donation.markPickedUp();
        this.status = PickupStatus.COMPLETED;
        assignedVolunteer.markAvailable();
        assignedVolunteer.recordCompletedPickup();
        recipient.recordReceived();
    }

    void cancel() {
        if (status == PickupStatus.COMPLETED || status == PickupStatus.CANCELLED) {
            throw new IllegalStateException("Request " + requestId + " cannot be cancelled from " + status.getLabel());
        }
        if (status == PickupStatus.ASSIGNED && assignedVolunteer != null) {
            assignedVolunteer.markAvailable();
        }
        this.status = PickupStatus.CANCELLED;
    }

    @Override
    public String toString() {
        String volunteerPart = assignedVolunteer != null
                ? " | Volunteer: " + assignedVolunteer.getName()
                : "";
        return String.format("[%s] %s -> %s (%s%s)",
                requestId,
                donation.getTitle(),
                recipient.getName(),
                status.getLabel(),
                volunteerPart);
    }
}
