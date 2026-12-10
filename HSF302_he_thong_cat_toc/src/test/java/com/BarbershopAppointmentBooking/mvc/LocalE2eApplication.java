package com.BarbershopAppointmentBooking.mvc;

import org.springframework.boot.SpringApplication;

public class LocalE2eApplication {
    public static void main(String[] args) {
        SpringApplication.from(Hsf302HeThongCatTocApplication::main)
                .with(LocalDemoDataConfig.class)
                .run(args);
    }
}
