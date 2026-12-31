package com.foodiehub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

@SpringBootApplication
public class FoodieHubApplication extends SpringBootServletInitializer {
    public static void main(String[] args) { SpringApplication.run(FoodieHubApplication.class, args); }
    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(FoodieHubApplication.class);
    }
}