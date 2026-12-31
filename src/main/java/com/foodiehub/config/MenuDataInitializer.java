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

    @Override public void run(String... args) {
        if (menu.count() > 0) return;
        String[][] categories = {
            {"🥘 South Indian","Masala Dosa","Plain Dosa","Mysore Masala Dosa","Rava Dosa","Idli Sambar","Medu Vada","Pongal","Uttapam","Pesarattu","Appam","Puttu","Idiyappam","Lemon Rice","Curd Rice","Bisibele Bath","Sambar Rice","Rasam Rice","Coconut Rice","Tomato Rice","Chicken Chettinad"},
            {"🍛 North Indian","Paneer Butter Masala","Butter Chicken","Dal Makhani","Chole Bhature","Palak Paneer","Shahi Paneer","Rajma Chawal","Kadai Paneer","Malai Kofta","Aloo Paratha","Gobi Paratha","Chicken Tikka","Rogan Josh","Veg Biryani","Jeera Rice","Kadai Chicken","Amritsari Kulcha","Dum Aloo","Baingan Bharta","Fish Curry"},
            {"🥡 Chinese","Veg Hakka Noodles","Chicken Hakka Noodles","Veg Fried Rice","Chicken Fried Rice","Schezwan Rice","Chilli Paneer","Chilli Chicken","Spring Rolls","Manchurian","Schezwan Noodles","Hot & Sour Soup","Dim Sum","Veg Momos","Chicken Momos","Kung Pao Chicken"},
            {"🍝 Italian","Margherita Pizza","Farmhouse Pizza","Pasta Alfredo","Pasta Arrabbiata","Lasagna","Pesto Pasta","Garlic Bread","Bruschetta","Risotto","Four Cheese Pizza","Ravioli","Mushroom Pizza","Spaghetti Bolognese","Mac & Cheese","Caprese Salad"},
            {"🍔 Fast Food","Classic Burger","Cheese Burger","Veggie Burger","Crispy Chicken Burger","French Fries","Peri Peri Fries","Loaded Nachos","Club Sandwich","Grilled Sandwich","Chicken Wrap","Paneer Wrap","Hot Dog","Tacos","Quesadilla","Onion Rings"},
            {"🍰 Desserts","Gulab Jamun","Rasmalai","Chocolate Brownie","Cheesecake","Tiramisu","Ice Cream Sundae","Mango Kulfi","Gajar Ka Halwa","Jalebi","Waffles","Pancakes","Chocolate Lava Cake","Mango Mousse","Fruit Custard","Donut"},
            {"🥤 Beverages","Masala Chai","Filter Coffee","Cold Coffee","Mango Lassi","Sweet Lassi","Fresh Lime Soda","Mango Smoothie","Strawberry Shake","Iced Tea","Hot Chocolate","Watermelon Juice","Tender Coconut Water","Oreo Shake","Mint Mojito","Badam Milk"}
        };
        String[] photos = {
            "photo-1540189549336-e6e99c3679fe","photo-1565557623262-b51c2513a641",
            "photo-1569718212165-3a8278d5f624","photo-1565299624946-b28f40a0ae38",
            "photo-1568901346375-23c9450c58cd","photo-1490645935967-10de6ba17061",
            "photo-1547592180-85f173990554"
        };
        List<MenuItem> rows = new ArrayList<MenuItem>();
        for (int categoryIndex = 0; categoryIndex < categories.length; categoryIndex++) {
            for (int i = 1; i < categories[categoryIndex].length; i++) {
                String name = categories[categoryIndex][i];
                boolean nonVeg = name.matches("(?i).*\\b(chicken|fish|mutton|bolognese)\\b.*");
                int price;
                if (categoryIndex == 5) price = (i - 1) % 3 == 0 ? 149 : 119;
                else if (categoryIndex == 6) price = i % 3 == 0 ? 99 : 79;
                else price = (i - 1) % 4 == 0 ? 249 : ((i - 1) % 4 == 1 ? 199 : 169);
                MenuItem item = new MenuItem();
                item.setName(name);
                item.setCategory(categories[categoryIndex][0]);
                item.setDescription("Freshly prepared " + name + " — a FoodieHub favourite.");
                item.setPrice(new BigDecimal(String.valueOf(price)));
                item.setImageUrl("https://images.unsplash.com/" + photos[categoryIndex] + "?auto=format&fit=crop&w=650&q=80");
                item.setVegetarian(!nonVeg);
                item.setActive(true);
                rows.add(item);
            }
        }
        menu.saveAll(rows);
    }
}