# Canteen Food Ordering System

Spring Boot 3 + Spring Data JPA + Hibernate + MySQL + Bean Validation (Java 17, Maven).

## Run
1. Start MySQL and create the database:  `CREATE DATABASE IF NOT EXISTS canteen_db;`
2. Edit `src/main/resources/application.properties` -> set `spring.datasource.password`.
3. In the project folder run:  `mvn spring-boot:run`
   (or open `CanteenApplication.java` in VS Code and click Run)
4. Test with Postman at http://localhost:8080

Endpoints: /foods, /foods/available, /foods/{id}, /customers, /orders, /orders/{id}, PATCH /orders/{id}/status

Note: the Maven Wrapper (mvnw) is not included. Install Maven, or generate a fresh
project at https://start.spring.io and copy `src/` and `pom.xml` into it to get mvnw.

## Frontend
A simple HTML/CSS/JavaScript frontend is included in `src/main/resources/static/`
(index.html, style.css, app.js). Spring Boot serves it automatically:
start the app and open http://localhost:8081/ (use the port set in application.properties).

## Login and roles
- Customers register at /register.html (creates a customer record + login account, role USER).
- A default ADMIN account is created on first start:  admin@canteen.com / admin123
  (change in application.properties: app.admin.email, app.admin.password).
- USER: view menu, place orders, see only own orders.
- ADMIN: add/edit/delete food, see customers, see all orders, change order status.
- Postman: use Authorization -> Basic Auth with the email and password.

## Latest additions
- Customer can cancel own PENDING order (PATCH /orders/{id}/cancel).
- Orders and dashboard pages refresh automatically every 10 seconds.
- Admin dashboard: GET /admin/dashboard (orders today, sales, pending, top 5 foods).
- Prices use BigDecimal (exact money values).
- Unit tests: src/test/java/.../OrderServiceTest.java  (run: mvn test)

## Dummy payment and SMS
- After placing an order the customer pays in a pop-up window: UPI, Card or Pay at counter (cash).
  Test rules: card ending 0000 or UPI id starting with "fail" is declined. Only the last 4 card digits are stored.
- Cash payments stay PENDING until the admin clicks "Mark payment received".
- An order can be COMPLETED only after payment. Cancelling a paid order refunds it (dummy).
- When the admin marks an order COMPLETED (ready), a dummy SMS is saved in the sms_logs table,
  printed in the console and shown on the admin "SMS log" page. To use a real provider, create a class
  that implements SmsService and replace DummySmsService.
- Dashboard sales = payments with status PAID.

## SMS alerts for customers and food photos
- The customer gets a dummy SMS for: order placed, payment received, order preparing, order ready, order cancelled (with refund note).
  Customers read them on the "My messages" page; the admin sees all of them on the "SMS log" page.
- Every food has a picture. The admin can upload a photo (JPEG/PNG/WEBP/GIF, resized in the browser to under 1 MB);
  without an upload a default coloured picture with the first letter is shown. Photos are stored in the food_images table.
- Endpoints: GET/POST/DELETE /foods/{id}/image, GET /messages/my, GET /admin/sms
