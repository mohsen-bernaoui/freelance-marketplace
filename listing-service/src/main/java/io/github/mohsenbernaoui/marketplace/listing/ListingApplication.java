package io.github.mohsenbernaoui.marketplace.listing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "io.github.mohsenbernaoui.marketplace")
public class ListingApplication {

    public static void main(String[] args) {
        SpringApplication.run(ListingApplication.class, args);
    }
}
