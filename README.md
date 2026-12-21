# E-Commerce Backend API

A REST API for an online shop built with Spring Boot. It manages users, product categories, products (with image upload) and orders.

## Tech stack

- Java 21, Spring Boot 3.5, Maven
- PostgreSQL, Spring Data JPA, Hibernate
- Jakarta Bean Validation
- Spring Security (HTTP Basic, BCrypt, users stored in the database)
- Springdoc OpenAPI (Swagger UI)
- Lombok

## Running the project

1. Create the database in PostgreSQL:

   ```sql
   CREATE DATABASE ecommerce_db;
   ```

2. Set the database credentials as environment variables (PowerShell):

   ```powershell
   $env:DB_USERNAME="postgres"
   $env:DB_PASSWORD="your_password"
   # Optional: only needed if PostgreSQL is not on port 5433
   $env:DB_URL="jdbc:postgresql://localhost:5432/ecommerce_db"
   ```

3. Start the application:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

Hibernate creates the tables automatically on first start (`ddl-auto=update`).

Swagger UI: http://localhost:8080/swagger-ui.html

## Security

The API is stateless and uses **HTTP Basic** authentication (no login form, no session, CSRF disabled).
Credentials are checked against the `users` table by `DatabaseUserDetailsService`: the username is the user's
email and passwords are stored as BCrypt hashes.

| Access        | Endpoints |
|---------------|-----------|
| Public        | Swagger UI and API docs, `GET /api/products/**`, `GET /api/categories/**`, `GET /uploads/**`, `POST /api/users` (registration) |
| Authenticated | Everything else: `GET /api/profile`, all `POST`/`PUT`/`DELETE` on products and categories, users, orders |

To try protected endpoints:

1. Register with `POST /api/users`, e.g. `{"name": "Tatia", "email": "tatia@example.com", "password": "secret123"}`.
2. In Swagger UI click **Authorize** and enter the email and password, or send them with curl:

   ```powershell
   curl.exe -u tatia@example.com:secret123 http://localhost:8080/api/profile
   ```

Missing or wrong credentials return `401`, in the same JSON error format as every other error:

```json
{
  "timestamp": "2026-12-21T18:00:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Authentication is required: send valid credentials using HTTP Basic authentication",
  "path": "/api/profile"
}
```

## Error handling

`GlobalExceptionHandler` (`@RestControllerAdvice`) turns exceptions into JSON with a matching status code:
`404` for unknown ids, `400` for validation errors (with a `fieldErrors` map), `409` for conflicts such as
duplicate emails or insufficient stock, and so on. Security errors (`401`/`403`) are produced in the same format
by `SecurityErrorHandler`.

## Running the tests

```powershell
.\mvnw.cmd test
```

The tests use Mockito and MockMvc, so they do not need a running database.

## Project structure

```
com.tatia.ecommerce
├── controller   REST endpoints
├── service      business logic and transactions
├── repository   Spring Data JPA repositories and queries
├── entity       JPA entities and enums
├── dto          request and response objects
├── exception    custom exceptions and global error handler
├── security     database UserDetailsService and JSON 401/403 responses
└── config       Spring Security, Swagger and static file configuration
```

## Data model

| Entity    | Relationship                                  |
|-----------|-----------------------------------------------|
| User      | One user has many orders                      |
| Order     | One order has many order items                |
| OrderItem | Each item belongs to one order and one product |
| Product   | Many-to-many with Category (`product_categories`) |
| Category  | Many-to-many with Product                     |

## API endpoints

### Profile
| Method | URL          | Description                                  |
|--------|--------------|----------------------------------------------|
| GET    | /api/profile | The currently authenticated user (requires login) |

### Users
| Method | URL               | Description     |
|--------|-------------------|-----------------|
| POST   | /api/users        | Create a user   |
| GET    | /api/users        | List users (paged) |
| GET    | /api/users/{id}   | Get a user      |
| PUT    | /api/users/{id}   | Update a user   |
| DELETE | /api/users/{id}   | Delete a user   |

### Categories
| Method | URL                    | Description        |
|--------|------------------------|--------------------|
| POST   | /api/categories        | Create a category  |
| GET    | /api/categories        | List categories    |
| GET    | /api/categories/{id}   | Get a category     |
| PUT    | /api/categories/{id}   | Update a category  |
| DELETE | /api/categories/{id}   | Delete a category  |

### Products
| Method | URL                                | Description                              |
|--------|------------------------------------|------------------------------------------|
| POST   | /api/products                      | Create a product                         |
| GET    | /api/products                      | List with pagination, sorting and filters |
| GET    | /api/products/{id}                 | Get a product                            |
| PUT    | /api/products/{id}                 | Update a product                         |
| DELETE | /api/products/{id}                 | Delete a product                         |
| POST   | /api/products/{id}/image           | Upload a product image (multipart)       |
| GET    | /api/products/search?name=         | Search by name                           |
| GET    | /api/products/price-range?minPrice=&maxPrice= | Filter by price range         |
| GET    | /api/products/category/{categoryId}?minPrice= | Category products above a minimum price |

Example: `GET /api/products?page=0&size=10&sort=price,desc&name=laptop&categoryId=1&minPrice=100&maxPrice=2000`

### Orders
| Method | URL                                   | Description                    |
|--------|---------------------------------------|--------------------------------|
| POST   | /api/orders                           | Place an order                 |
| GET    | /api/orders                           | List orders (paged)            |
| GET    | /api/orders/{id}                      | Get an order                   |
| GET    | /api/orders/user/{userId}             | Orders of a user               |
| PUT    | /api/orders/{id}/status               | Change order status            |
| DELETE | /api/orders/{id}                      | Delete an order                |
| GET    | /api/orders/reports/customer-spending | Total spending per customer    |

Example order request:

```json
{
  "userId": 1,
  "items": [
    { "productId": 1, "quantity": 2 }
  ]
}
```

Prices and totals are always calculated on the server from the database. If any product has insufficient stock, the whole order is rejected and nothing is saved.

Order status flow: `PENDING -> PAID -> SHIPPED -> DELIVERED`. An order can be `CANCELLED` before it is shipped, which returns the items to stock.

## Image upload

- Endpoint: `POST /api/products/{id}/image` with a `file` field (multipart/form-data)
- Allowed types: JPEG, PNG, GIF, WEBP, up to 5 MB
- Files are saved in `uploads/products/` with a unique name, and the path is stored in the product record
- Uploaded images are available at `/uploads/products/<file-name>`
