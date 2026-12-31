package com.foodiehub.controller;

import com.foodiehub.model.MenuItem;
import com.foodiehub.repository.MenuItemRepository;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/menu")
public class MenuController {
    private final MenuItemRepository menu;
    public MenuController(MenuItemRepository menu) { this.menu = menu; }

    @GetMapping
    public List<Map<String, Object>> list() {
        return menu.findByActiveTrueOrderByCategoryAscNameAsc().stream().map(this::toMap).collect(Collectors.toList());
    }
    private Map<String, Object> toMap(MenuItem item) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("id", item.getId()); row.put("name", item.getName()); row.put("category", item.getCategory());
        row.put("description", item.getDescription()); row.put("price", item.getPrice());
        row.put("imageUrl", item.getImageUrl()); row.put("vegetarian", item.isVegetarian());
        return row;
    }
}