# FoodieHub v2.0.0

A responsive food discovery and demo-ordering website with 100+ dishes across seven categories.

## Technology
- HTML, CSS and vanilla JavaScript
- Maven WAR packaging
- Jenkins for CI/CD (configured separately)
- Apache Tomcat 9

## Features
- 100+ menu items across South Indian, North Indian, Chinese, Italian, Fast Food, Desserts and Beverages
- Search, category filters, vegetarian/non-vegetarian filter and sorting
- Dish photos, descriptions, ratings and prices
- Cart with quantity controls and order summary
- Wishlist saved in browser localStorage
- Coupon codes: SAVE10, FOODIE50 and WELCOME15
- Demo account registration and sign-in
- Checkout form and local demo order placement
- Browser-stored order history and sample order progress
- Responsive desktop and mobile layout

## Important demo limitations
This is a front-end-only project. Accounts, cart, wishlist and orders are stored in the current browser using localStorage. Authentication is not secure, orders are not sent to a restaurant, tracking is simulated, and no payments are processed. Do not use real passwords or payment details. A production deployment needs a backend, database, secure authentication, order API and payment-provider integration.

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

WAR output: `target/webapp.war`

## Tomcat 9 deployment
Deploy `target/webapp.war` with context path `/webapp`:

```
http://YOUR_TOMCAT_HOST:8080/webapp/
```

Jenkins post-build deployment settings:
- WAR/EAR files: `target/*.war`
- Context path: `/webapp`
- Container: Tomcat 9.x Remote
- Tomcat URL: `http://YOUR_TOMCAT_HOST:8080`
- Credentials: Tomcat user with the `manager-script` role

Never commit Tomcat credentials to this repository.

## Version
2.0.0
