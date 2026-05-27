# JWT UPI Split Payment Demo

A comprehensive Spring Boot application demonstrating a secure digital wallet and expense splitting system. This project implements a peer-to-peer (P2P) payment flow and a group-based reimbursement mechanism, all secured with JSON Web Tokens (JWT).

## Overview

The system allows users to create digital identities associated with UPI IDs, maintain a virtual balance, send money to other users, and manage group expenses. The core of the application is the "Split" functionality, which automates the process of dividing a bill among multiple people and ensures the original payer is reimbursed as members settle their shares.

## System Architecture

### Security Implementation
The application uses Spring Security with a stateless JWT-based authentication mechanism.
- **Token-Based Auth**: Users authenticate via credentials to receive a JWT. This token must be provided in the `Authorization: Bearer <token>` header for all protected API calls.
- **Identity Management**: `UserDetailsServiceImpl` bridges the database and Spring Security, providing user details for authentication.
- **Role-Based Access**: The system is designed to support different user roles (e.g., USER, ADMIN) to control access to administrative features.
- **Context Awareness**: The `SecurityContextHolder` is used throughout the controllers to identify the current authenticated user, ensuring that users can only initiate transactions from their own accounts.

### Data Model and Database Design
The system utilizes a relational database via Spring Data JPA.

- **User Entity**: Stores core profile information (username, email, phone), security credentials (password, UPI PIN), and the current wallet balance.
- **Transaction Entity**: Acts as a ledger recording every movement of money. It stores the sender's UPI ID, receiver's UPI ID, amount, and a note.
- **Split Entity**: Manages group expenses.
    - **Creator**: The user who paid the initial bill and is owed money.
    - **Members**: A list of users who are part of the expense.
    - **State Tracking**: Tracks the `totalAmount` remaining to be collected and a `paymentsDone` list to prevent duplicate payments.

## Detailed API Reference

All endpoints require a valid JWT token in the header: `Authorization: Bearer <token>`.

### 1. User Management API (`/api/users`)

#### Setup UPI Identity
`POST /create/upiID`
Initializes the user's payment profile.
- **Request Body**:
  ```json
  {
    "upiID": "username@upi",
    "upiPin": 1234,
    "openingBalance": 5000.0
  }
  ```
- **Logic**: Validates if the UPI ID is unique. If `upiID` is not provided, a random unique ID is generated.

#### Search User
`GET /search?upiId=...&phoneNumber=...`
Finds a user's profile to facilitate payments.
- **Parameters**: `upiId` (optional), `phoneNumber` (optional).
- **Returns**: User entity containing their UPI ID and public profile.

#### List All Users
`GET /list`
Returns a comprehensive list of all registered users in the system.

#### Update Security
- `PUT /upiID/update/upiPinOnly`: Updates the UPI PIN after verifying the old PIN.
- `PUT /upiID/update/upiIdOnly`: Updates the UPI ID after PIN verification.

### 2. Transaction API (`/api/transactions`)

#### Send Money
`POST /send`
Perform a direct P2P transfer from the authenticated user to another.
- **Request Body**:
  ```json
  {
    "receiverUpiId": "target@upi",
    "amount": 100.0,
    "note": "Repaying for lunch"
  }
  ```
- **Process**:
    1. Identify the sender from the JWT token.
    2. Validate that the sender has a sufficient balance.
    3. Atomic update: Deduct from sender, add to receiver.
    4. Create a Transaction record for the ledger.

### 3. Split API (`/api/splits`)

#### Create Split Group
`POST /create`
Initiates a group expense where the current user is the primary payer.
- **Request Body**:
  ```json
  {
    "groupName": "Office Party",
    "paymentType": "Food",
    "totalAmount": 300.0,
    "splitNumber": 3,
    "memberUpiIds": ["user1@upi", "user2@upi"]
  }
  ```
- **Logic**: Calculates `splitAmount` as `totalAmount / splitNumber`. The current user is marked as the `creator`.

#### Pay Split Share
`POST /pay/{splitId}`
Allows a member to pay their share of a split.
- **Process**:
    1. Validates that the current user is actually a member of the split.
    2. Prevents the creator from paying themselves.
    3. Executes a transaction moving the `splitAmount` from the member to the creator.
    4. Appends the user's payment record to the `paymentsDone` list.
    5. Decrements the `totalAmount` of the split group.

## Operational Flow: Step-by-Step

1. **Onboarding**: User A and User B register and call `/api/users/create/upiID` to set up their wallets.
2. **The Expense**: User A pays a bill of 60.0 for a movie.
3. **The Split**: User A calls `/api/splits/create` with `totalAmount: 60.0`, `splitNumber: 2`, and User B's UPI ID in the member list. The system determines User B owes 30.0.
4. **The Settlement**: User B calls `/api/splits/pay/{id}`. The system automatically moves 30.0 from User B to User A.
5. **Verification**: Both users can check their balances via the User API, and the `Split` entity now reflects that the remaining amount is 30.0 and User B has paid.

## Error Handling and Validation

The system uses a standard exception handling mechanism to return meaningful errors:
- **Insufficient Balance**: Thrown when a user attempts to send more money than they possess.
- **User Not Found**: Thrown when a provided UPI ID or Phone Number does not match any registered user.
- **Invalid PIN**: Thrown during UPI ID or PIN updates if the verification fails.
- **Membership Violation**: Thrown if a user tries to pay for a split group they are not part of.

## Installation and Setup

1. Clone the repository:
   `git clone <repository-url>`

2. Database Configuration:
   Configure `src/main/resources/application.properties` with your local database settings (MySQL/PostgreSQL/H2).

3. Run the Application:
   `mvn spring-boot:run`

## Future Roadmap

- **Uneven Splits**: Ability to assign different percentages or fixed amounts to different members.
- **Notifications**: Integration with a messaging service to notify members when a split is created.
- **Payment Gateways**: Integration with real UPI providers for actual money movement.
- **Group Chat**: Adding a communication layer for each split group.
