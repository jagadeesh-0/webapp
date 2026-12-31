# FoodieHub v1.7.0

FoodieHub is a responsive food discovery website with 100+ dishes across South Indian, North Indian, Chinese, Italian, Fast Food, Desserts and Beverages.

## Technology
- HTML, CSS and vanilla JavaScript
- Maven WAR packaging
- Jenkins for CI/CD (configured separately)
- Apache Tomcat 9 for deployment

## Project structure
```
webapp/
├── pom.xml
├── README.md
└── src/
    └── main/
        └── webapp/
            ├── index.html
            └── WEB-INF/
                └── web.xml
```

## Build
Run from the repository root:

```bash
mvn clean package
```

The WAR file is generated at:

```
target/webapp.war
```

## Tomcat 9 deployment
Deploy `target/webapp.war` to Tomcat. With context path `/webapp`, open:

```
http://YOUR_TOMCAT_HOST:8080/webapp/
```

For Jenkins' **Deploy war/ear to a container** post-build action:
- WAR/EAR files: `target/*.war`
- Context path: `/webapp`
- Container: Tomcat 9.x Remote
- Tomcat URL: `http://YOUR_TOMCAT_HOST:8080`
- Credentials: a Tomcat user with the `manager-script` role

Do not commit Tomcat passwords or server credentials to this repository.

## Features
- 100+ dishes across seven categories
- Search and category filters
- Dish images, prices, ratings and descriptions
- Add-to-cart counter and cart summary
- Offers and coupon codes: SAVE10, FOODIE50 and WELCOME15
- Wishlist with browser localStorage persistence
- Responsive desktop and mobile layout

## Version
1.7.0
