package com.foodiehub.config;

import com.foodiehub.model.MenuItem;
import com.foodiehub.repository.MenuItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;

@Component
public class MenuDataInitializer implements CommandLineRunner {
    private final MenuItemRepository menu;
    public MenuDataInitializer(MenuItemRepository menu) { this.menu = menu; }

    private static final String[][] CATEGORIES = {
        {"🥞 Dosa & Tiffin","Masala Dosa","Plain Dosa","Mysore Masala Dosa","Rava Dosa","Ghee Roast Dosa","Set Dosa","Idli Sambar","Kanchipuram Idli","Medu Vada","Uttapam","Onion Uttapam","Pesarattu","Egg Dosa","Appam","Puttu","Idiyappam"},
        {"🍚 Rice & Comfort","Pongal","Ven Pongal","Lemon Rice","Curd Rice","Bisibele Bath","Sambar Rice","Rasam Rice","Coconut Rice","Tomato Rice","Tamarind Rice"},
        {"🥬 Vegetarian Classics","Avial","Keerai Kootu"},
        {"🍗 South Indian Specials","Chicken Chettinad","Andhra Chicken Curry","Malabar Fish Curry","Mutton Sukka","Kerala Parotta"},
        {"🍮 Sweets & Drinks","Payasam","Filter Coffee"}
    };

    @Override public void run(String... args) {
        List<MenuItem> all = menu.findAll();
        Map<String, MenuItem> existing = new HashMap<String, MenuItem>();
        for (MenuItem item : all) {
            existing.put(item.getName(), item);
            item.setActive(false);
        }

        List<MenuItem> rows = new ArrayList<MenuItem>(all);
        for (int categoryIndex = 0; categoryIndex < CATEGORIES.length; categoryIndex++) {
            String[] category = CATEGORIES[categoryIndex];
            for (int itemIndex = 1; itemIndex < category.length; itemIndex++) {
                String name = category[itemIndex];
                MenuItem item = existing.get(name);
                boolean isNew = item == null;
                if (isNew) item = new MenuItem();

                item.setName(name);
                item.setCategory(category[0]);
                item.setDescription(descriptionFor(name));
                item.setImageUrl(imageFor(name));
                item.setVegetarian(!name.matches("(?i).*(chicken|fish|mutton|egg).*"));
                item.setActive(true);

                if (isNew) {
                    int position = itemIndex - 1;
                    int price = position % 4 == 0 ? 249 : (position % 4 == 1 ? 199 : 169);
                    item.setPrice(new BigDecimal(String.valueOf(price)));
                    rows.add(item);
                }
            }
        }
        menu.saveAll(rows);
    }

    private String descriptionFor(String name) {
        return "South Indian " + name + " — freshly prepared with traditional regional flavours.";
    }

    private String imageFor(String name) {
        String tags = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", ",").replaceAll("^,|,$", "");
        return "https://loremflickr.com/650/420/" + tags + "?lock=" + Math.abs(name.hashCode());
    }
}
