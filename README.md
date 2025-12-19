# Authentication Microservice – Spring Boot

## 1. General Description

Authentication microservice developed in Spring Boot that manages user identity. It provides JWT-based authentication, user registration, password reset, role-based access control, and reusable endpoints for integration with other microservices.

---

## 2. Scope and Responsibilities

### Responsibilities

* User authentication
* User registration
* Logout
* JWT issuance and validation (access token and refresh token)
* Password reset (email sending)
* Retrieval of authenticated user information
* Access token validation for other microservices
* Automatic deletion of expired refresh tokens

---

## 3. Architecture

### 3.1 Overview

The Authentication Microservice follows a microservices architecture and acts as a centralized authentication and authorization service. It is responsible for validating credentials, issuing JWT tokens, and exposing endpoints that allow other microservices to verify the authenticated user's identity.

The service is stateless and uses JWT to avoid session dependencies between services. Persistence is used only for user management, refresh tokens, and password reset tokens.

---

### 3.2 Container Diagram (C4 – Level 2)

![Container Diagram](docs/images/c4-containers.png)

> **Caption:** 
> *This diagram presents the architecture of the authentication microservice, highlighting the main containers 
> and their interactions. The user communicates with the Spring Boot backend, which handles registration, 
> login, token issuance and refresh, and password recovery. The system interacts with a MySQL database for 
> persistence and an external email service to send recovery links.*

---

### 3.3 Component Diagram (C4 – Level 3)

![Component Diagram](docs/images/c4-components.png)

> **Caption:** *This diagram illustrates the internal architecture of the authentication microservice following 
> Spring Boot layered design patterns. The system is organized into four distinct layers: The Controller Layer 
> exposes REST endpoints through AuthController (handling authentication and registration) and PasswordResetController
> (managing password recovery workflows). The Service Layer contains core business logic: AuthService orchestrates 
> authentication flows and token generation/validation via AccessTokenService and RefreshTokenService; 
> PasswordResetService manages the password recovery process and delegates email notifications to EmailService, which 
> communicates with an external system via HTTP. The Repository Layer provides data persistence through three Spring 
> Data JPA repositories: UserRepository for user management, RefreshTokenRepository for session tokens, and 
> PasswordResetRepository for recovery tokens. The Database Layer consists of three separate databases (UserDB, 
> RefreshTokenDB, PasswordResetDB) accessed through JPA consultations and ScriptUtils for database operations. 
> This component separation ensures modularity, testability, and clear separation of concerns across the 
> authentication system.*

---

## 4. Use Cases

![Use Case Diagram](docs/images/use-cases.png)

> **Caption:** *This diagram outlines the main use cases of the system, grouped by actor. The user can register, 
> authenticate, log out, and recover their password. Other services interact to validate tokens and retrieve 
> authenticated user information. The system handles token generation, recovery email dispatch, and expired 
> token cleanup. This functional view helps clarify the core security and access flows within the ecosystem.*

---

## 5. Domain Model

### 5.1 Class Diagram

![Class Diagram](docs/images/class-diagram.png)

> **Caption:** *This diagram illustrates the core architecture of the authentication microservice. The User entity 
> is the central domain model, containing credentials, account status, and role information. Two token entities 
> support the authentication flow: PasswordResetToken for password recovery and RefreshToken for session management, 
> both with time-based expiration. The service layer consists of four specialized components: PasswordResetService 
> manages the password recovery workflow; EmailService handles transactional emails; AccessTokenService provides 
> JWT operations (creation, validation, claims extraction); and RefreshTokenService manages refresh token lifecycle 
> including validation and revocation. The AuthService orchestrates the authentication process, coordinating user 
> registration, login, and token refresh operations while delegating specialized tasks to the appropriate services. 
> This architecture ensures separation of concerns and maintainability.*

---

### 5.2 Entity–Relationship (ER) Diagram

![ER Diagram](docs/images/er-diagram.png)

> **Caption:** *This diagram shows the database schema for the authentication system. The User table stores core user 
> information including credentials (username, email, password), role-based access control, and account status flags 
> (enabled, locked). Two token tables support the authentication mechanism: RefreshToken maintains session tokens 
> with expiration and revocation capabilities, while PasswordResetToken handles temporary tokens for password 
> recovery workflows. Both token tables establish a one-to-many relationship with the User table through 
> the user_id foreign key, allowing multiple tokens per user while ensuring referential integrity. All tables include 
> timestamp fields for audit trail purposes.*

---

## 6. Authentication and Authorization Flow

### Authentication

![Authentication Flow](docs/images/auth-flow.png)

> **Caption:** *This sequence diagram illustrates the authentication flow of the Auth microservice. The user sends 
> a POST /auth/login request with credentials (email and password) to the AuthController. The controller delegates 
> the request to the AuthService, which validates the credentials and generates the authentication tokens. Upon 
> successful authentication, the service returns an AuthResponse containing the access_token and refresh_token 
> to the controller, which then responds to the user with an HTTP 200 OK status and the issued tokens.*

---

### Authorization

![Authorization Flow](docs/images/authorization-flow.png)

> **Caption:** *This sequence diagram describes the authorization process for protected endpoints in the Auth 
> microservice. The user sends an HTTP request including a Bearer token in the Authorization header. 
> The request is intercepted by the JwtAuthenticationFilter, which validates the token. If the token is invalid, 
> the request is rejected with an HTTP 401 Unauthorized response. When the token is valid, the filter creates an 
> authentication object and stores it in the SecurityContextHolder. The request then reaches the controller, 
> where role-based access is enforced (e.g., via @PreAuthorize). If the authenticated user does not have sufficient 
> privileges, the system responds with 403 Forbidden. Otherwise, the request is forwarded to the service layer, 
> the business logic is executed, and a successful 200 OK response is returned to the user.*

---

## 7. Service API

### 7.1 Documentation with Swagger (OpenAPI)

The microservice exposes interactive documentation through **Swagger UI**, which allows you to explore and test the available endpoints.

The interface is available at the following path once the application is running:

```
localhost:8080/swagger-ui.html
```

![Swagger UI](docs/images/swagger-ui.png)

#### Authorization of Protected Endpoints

To test protected endpoints from Swagger UI, it is necessary to authenticate requests beforehand:

1. Click on the **Authorize** button located in the upper right part of the interface.
2. Enter the access token.
3. Confirm authorization.

Once authorized, Swagger will automatically include the `Authorization` header in requests, allowing you to test protected endpoints.

![Swagger Authorize](docs/images/swagger-authorize.png)

---

### 7.2 Endpoints

| Method | Endpoint                | Description                                             | Protected |
|--------|-------------------------|---------------------------------------------------------|-----------|
| POST   | /auth/login             | Authenticates user and returns access and refresh token | No        |
| POST   | /auth/register          | Creates a new user account                              | No        |
| POST   | /auth/logout            | Logs out by revoking the refresh token                  | Yes       |
| POST   | /auth/refresh           | Generates a new access token                            | Yes       |
| GET    | /auth/me                | Retrieves authenticated user information                | Yes       |
| GET    | /auth/validate-token    | Validates an access token                               | No        |
| POST   | /password-reset/request | Initiates the password reset process                    | No        |
| POST   | /password-reset/reset   | Resets password using a valid token                     | No        |

---

### 7.3 Authentication and Security

The service uses JWT (JSON Web Token) based authentication.

* **Access Token**: used to authenticate requests to protected endpoints.
* **Refresh Token**: used to obtain a new access token without re-authenticating.

#### Main JWT Claims

* `sub`: user email
* `rol`: assigned role
* `iat`: issue date
* `exp`: expiration date

#### Expiration

* The access token has a short duration (1 day) and is configurable.
* The refresh token has a longer duration (3 days) and is stored in the database.

#### Expected Header
```http
Authorization: Bearer <access_token>
```

---

## 8. Integration with Other Microservices

Other microservices can integrate with this service through the use of JWT.

Integration options:

* Local JWT validation using the same secret key
* HTTP calls to endpoints exposed by this service

Common integration endpoints:

* `/auth/validate-token`
* `/auth/me`

Communication can be done through WebClient, RestClient, OpenFeign, or other HTTP communication mechanisms.

---

## 9. Configuration

### 9.1 Environment Variables
```properties
DB_URL
DB_USER
DB_PASSWORD
JWT_SECRET
JWT_ACCESS_EXPIRATION
JWT_REFRESH_EXPIRATION
RESEND_API_KEY
RESEND_FROM_EMAIL
```

Additionally, the `application.properties` file defines the `app.frontend.url` property, used to build the links sent by email during the password reset process.

---

### 9.2 Spring Profiles

Currently, the service does not define specific Spring profiles (`dev`, `test`, `prod`). Configuration is managed through environment variables.

---

## 10. Installation and Execution
```bash
mvn clean install
mvn spring-boot:run
```

The service can also be run directly from the IDE (for example, using IntelliJ IDEA's run button).

> **Note:** It is necessary to enable the annotation processor for Lombok.

---

## 11. Testing

The project includes unit tests for the service layer.

Tests can be run using:
```bash
mvn test
```

Or from IntelliJ IDEA, by right-clicking on the module or tests folder and selecting **Run Tests**.