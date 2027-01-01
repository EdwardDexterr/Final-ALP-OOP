package com.makanlagi;

import javafx.application.Application;
import com.makanlagi.model.BakeryItem;
import com.makanlagi.model.CookedMeal;
import com.makanlagi.model.Donation;
import com.makanlagi.model.DonationBoard;
import com.makanlagi.model.DonationBundle;
import com.makanlagi.model.FoodProvider;
import com.makanlagi.model.FreshProduce;
import com.makanlagi.model.Recipient;
import com.makanlagi.model.Volunteer;
import com.makanlagi.ui.MakanLagiApp;

import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) {
        DonationBoard board = new DonationBoard();

        FoodProvider p1 = new FoodProvider("P-01", "Warung Nusantara", "0812-1111-2222", "Restaurant", "Jl. Citraland 10");
        FoodProvider p2 = new FoodProvider("P-02", "Roti Pagi Bakery", "0812-3333-4444", "Jl. HR Muhammad 5");
        board.registerProvider(p1);
        board.registerProvider(p2);

        Recipient r1 = new Recipient("R-01", "Panti Asuhan Kasih", "0813-5555-6666", "Orphanage", "Jl. Wiyung 8");
        Recipient r2 = new Recipient("R-02", "Dapur Komunitas Surabaya", "0813-7777-8888", "Community Kitchen", "Jl. Mayjen 22");
        board.registerRecipient(r1);
        board.registerRecipient(r2);

        board.registerVolunteer(new Volunteer("V-01", "Darren", "0815-1000-2000"));
        board.registerVolunteer(new Volunteer("V-02", "Edward", "0815-3000-4000"));

        LocalDateTime now = LocalDateTime.now();

        Donation d1 = new Donation(board.nextDonationId(), "Evening Nasi Padang", p1, "Pick up at back counter");
        d1.addFoodItem(new CookedMeal("F-01", "Nasi Padang", 12, now.minusMinutes(30), false));
        board.postDonation(d1);

        DonationBundle innerBundle = new DonationBundle("B-01", "Pastry Mix");
        innerBundle.addItem(new BakeryItem("F-02", "Croissant Plain", 10, now.minusHours(2), false));
        DonationBundle outerBundle = new DonationBundle("B-02", "Bakery & Fruit Box");
        outerBundle.addSubBundle(innerBundle);
        outerBundle.addItem(new FreshProduce("F-03", "Fresh Apples", 15, now.minusHours(1), false));

        Donation d2 = new Donation(board.nextDonationId(), "Morning Bakery Surplus", p2);
        d2.addBundle(outerBundle);
        board.postDonation(d2);

        Donation d3 = new Donation(board.nextDonationId(), "Warm Chicken Soto Portions", p1, "Ask for Pak Budi");
        d3.addFoodItem(new CookedMeal("F-04", "Soto Ayam", 8, now.minusMinutes(90), false));
        board.postDonation(d3);

        Donation d4 = new Donation(board.nextDonationId(), "Chilled Bento & Salad Pack", p2, "Refrigerated display");
        d4.addFoodItem(new CookedMeal("F-05", "Chicken Teriyaki Bento", 14, now.minusHours(3), true));
        d4.addFoodItem(new FreshProduce("F-06", "Cut Fruit Cups", 10, now.minusMinutes(45), true));
        board.postDonation(d4);

        MakanLagiApp.setBoard(board);
        Application.launch(MakanLagiApp.class, args);
    }
}