# 🚀 PayFlow: JWT UPI Split Payment System

A comprehensive Spring Boot application demonstrating a secure digital wallet and expense splitting system. This project implements a peer-to-peer (P2P) payment flow, group-based reimbursement mechanism, real-time notifications, and high-performance caching.

set env for claude code
export ANTHROPIC_API_KEY=ollama-api key
export ANTHROPIC_BASE_URL=https://ollama.com

## 🛠️ Tech Stack
- **Backend**: Java 21, Spring Boot 3.x, Spring Security, Spring Data JPA
- **Database**: H2 (In-memory)
- **Caching**: Redis (Localhost:6379)
- **Messaging**: Apache Kafka (Localhost:9092)
- **Auth**: JSON Web Tokens (JWT)
- **Real-time**: Spring WebSocket (STOMP)

---

## 📖 Full API Documentation

All protected endpoints require the header: `Authorization: Bearer <your_jwt_token>`.

### 🔐 Authentication API (`/api/auth`)
| Method | Endpoint | Request Body | Response | Description |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/register` | `RegisterRequest` | `AuthResponse` | Creates a new user account. |
| `POST` | `/login` | `AuthRequest` | `AuthResponse` | Authenticates user and returns JWT. |
| `GET` | `/nexus-frontend` | None | HTML Page | Loads the project frontend. |

### 👤 User Management API (`/api/users`)
| Method | Endpoint | Request Body / Params | Response | Description |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/create/upiID` | `Upi` DTO | `Upi` | Sets up UPI ID, PIN and opening balance. |
| `GET` | `/list` | None | `List<User>` | Returns all registered users. |
| `GET` | `/search` | `?upiId=...` or `?phoneNumber=...` | `User` | Search user by UPI or phone. |
| `GET` | `/upi/{upiId}` | Path: `upiId` | `User` | **(New)** Fetch user by their unique UPI ID. |
| `PUT` | `/upiID/update/upiPinOnly` | `Upi` DTO | `String` | Update UPI PIN after old PIN verification. |
| `PUT` | `/upiID/update/upiIdOnly` | `Upi` DTO | `String` | Update UPI ID after PIN verification. |

### 💸 Transaction API (`/api/transactions`)
| Method | Endpoint | Request Body | Response | Description |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/send` | `TransactionRequest` | `Transaction` | Send money to another user. Triggers Kafka notification. |
| `GET` | `/` | None | `List<Transaction>` | Get all transactions for the current user. **(Redis Cached)** |

### 👥 Split API (`/api/splits`)
| Method | Endpoint | Request Body | Response | Description |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/create` | `SplitRequest` | `Split` | Create a group expense. Notifies all members via Kafka. |
| `POST` | `/pay/{splitId}` | None | `String` | Pay share of a split. Triggers Transaction & Notification. |

### 🔔 Notification API (`/api`)
| Method | Endpoint | Request Body | Response | Description |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/notifications` | None | `List<Object>` | Fetch user's notification history from Redis. |
| `POST` | `/notify/{username}` | `String` (Text) | `Void` | Push a custom notification to a user via Kafka. |

---

## 🔍 Custom Query Implementation

We implemented three different ways to query the database in the `UserRepository` to compare efficiency and portability.

### 1. Derived Method Names
- **Method**: `Optional<User> findByUpiId(String upiId)`
- **Input**: `upiId` (String)
- **Output**: `Optional<User>`
- **Mechanism**: Spring Data JPA automatically generates the SQL based on the method name.

### 2. JPQL (@Query)
- **Method**: `List<User> findUsersWithBalanceAbove(Double amount)`
- **Input**: `amount` (Double)
- **Output**: `List<User>`
- **Query**: `SELECT u FROM User u WHERE u.balance > :amount`
- **Mechanism**: A platform-independent query language that operates on Java Entities rather than database tables.

### 3. Native SQL
- **Mechanism**: Writing raw SQL queries (e.g., `SELECT * FROM users...`).
- **Comparison**: Native queries are the **least preferred** because they break database portability (the app would fail if we switched from H2 to MySQL) and bypass the JPA abstraction layer.

---

## 🚀 How to Run the Application

### Prerequisites
- **Java 21** JDK installed.
- **Maven** installed.
- **Redis** running at `localhost:6379`.
- **Apache Kafka** running at `localhost:9092`.

### Execution Steps
1. **Clone the Repository**
   ```bash
   git clone <repo-url>
   cd jwt-ws-demo
   ```

2. **Build the Project**
   ```bash
   mvn clean install
   ```

3. **Start the Application**
   ```bash
   mvn spring-boot:run
   ```
   The application will start on port `8081`.

4. **Testing the Flow**
   - **Step 1**: Register and Login via `/api/auth` to get your JWT.
   - **Step 2**: Set up your payment profile using `POST /api/users/create/upiID`.
   - **Step 3**: Use the JWT in the `Authorization` header to send money or create splits.
   - **Step 4**: Check notifications via `/api/notifications` to see real-time alerts.

---

## 🧠 Conceptual Write-Up

### 1. Request Lifecycle
When a client sends `POST /users`, the request first hits the **Dispatcher Servlet**, which acts as the front controller. It consults the Handler Mapping to find the appropriate controller method. The **Handler Adapter** then invokes the specific controller method (e.g., `createUser`), managing the conversion of request parameters and executing the business logic.

### 2. Serialization
The conversion of a JSON payload like `{"name":"Priya","upiId":"priya@okaxis"}` into a Java `User` object is handled by the **Jackson** library (specifically the `ObjectMapper`). If the JSON key is `upi_id` instead of `upiId`, Jackson will fail to map it to the Java field by default (leaving it null), unless the field is explicitly annotated with `@JsonProperty("upi_id")`.

### 3. Spring Boot Features
- **Auto-Configuration**: Automatically configures the H2 database based on dependencies in `pom.xml` without needing a verbose XML file.
- **Starter Dependencies**: Using `spring-boot-starter-data-jpa` bundles all necessary JPA and Hibernate libraries into one manageable dependency.
- **Embedded Server**: The application includes an embedded Tomcat server, allowing it to run as a standalone JAR without needing an external web server installation.

### 4. Spring vs. Spring Boot
If plain Spring were used, I would have to manually configure the Dispatcher Servlet in `web.xml`, set up a standalone Tomcat server, and manually define the Bean configurations for the DataSource and Transaction Manager. Spring Boot automates these via **Opinionated Defaults**, meaning it "guesses" the right configuration based on the libraries present on the classpath.

### 5. Stateless REST
Statelessness means the server does not store any session data about the client between requests; every request must contain all the information (like a JWT token) needed to process it. This is critical for load balancing: if PayFlow runs on three servers, a request can be routed to *any* of the three servers, and it will still work because the server doesn't rely on a local session stored in its own memory.

### 6. Persistence
If a Java `List` were used instead of H2, all transaction records would be stored in volatile RAM. Upon restarting the server, the JVM is cleared, and all payment history would be permanently lost. This is unacceptable for a payments app because financial ledgers must be durable (ACID properties) to ensure auditability and trust.
