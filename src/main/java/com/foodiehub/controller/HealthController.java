package com.foodiehub.controller;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api")
public class HealthController {
    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> result = new LinkedHashMap<String, String>();
        result.put("application", "FoodieHub"); result.put("status", "UP"); result.put("version", "2.1.0");
        return result;
    }
}