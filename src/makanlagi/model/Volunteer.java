package makanlagi.model;

public class Volunteer extends User {
    private boolean available;
    private int completedPickups;

    public Volunteer(String userId, String name, String contact) {
        super(userId, name, contact);
        this.available = true;
        this.completedPickups = 0;
    }

    public boolean isAvailable() {
        return available;
    }

    public int getCompletedPickups() {
        return completedPickups;
    }

    void markBusy() {
        this.available = false;
    }

    void markAvailable() {
        this.available = true;
    }

    void recordCompletedPickup() {
        this.completedPickups++;
    }

    @Override
    public String getRoleLabel() {
        return "Volunteer";
    }
}