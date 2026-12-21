# PRD: Scalable E-commerce Platform

Fresher backend portfolio project, built with an AI coding agent

## Goal

Build a backend where a customer can sign up, browse products, order and receive status updates. The developer must be able to explain every design choice in an interview.

Out of scope: web or mobile UI, real payments, real email or SMS, Kubernetes.

## Users

- **Customer:** browses products, manages a cart, places and tracks orders.
- **Admin:** manages products and stock.

## Functional requirements

1. Signup and login with JWT; CUSTOMER and ADMIN roles.
2. Product create, update, delete (admin only); list and search with pagination.
3. Cart add, update, remove; checkout creates an order.
4. Stock is reserved per order and can never go below zero.
5. Mock payment can succeed or fail; failure releases stock and cancels the order.
6. A notification is logged on each order status change.
7. Optional: a Spring AI assistant answers questions using catalog data only.

## Architecture and stack

Java 21, Spring Boot, Spring Cloud Gateway, Spring Security, Spring Data JPA, PostgreSQL, Apache Kafka, JUnit, Mockito, Docker Compose, Ansible, Linux. The agent confirms compatible stable versions before starting and records them in the README.

Services: gateway, user, product, order (includes cart), inventory, payment, notification. Each service owns its database schema and never reads another’s.

Order flow: OrderCreated → StockReserved or StockRejected → PaymentSucceeded or PaymentFailed → order CONFIRMED or CANCELLED.

## Quality requirements

- Duplicate Kafka messages must not reserve stock or charge twice.
- Events are not lost if a service stops between saving data and publishing (outbox pattern).
- Failed messages are retried, then sent to a dead-letter topic.
- Passwords are hashed; secrets come from environment variables and are never committed.
- Input is validated and errors use one consistent format.
- Load test with k6 or JMeter and record actual results. Never invent numbers.

## Phases

| Phase | Work | Done when |
| --- | --- | --- |
| 1 | Project setup, user service logic, JWT | Signup, login and role tests pass |
| 2 | Products and search, in the same application | Admin and pagination tests pass |
| 3 | Cart and orders | A customer can place an order |
| 4 | Inventory and mock payment | Failure releases stock; concurrent orders never oversell |
| 5 | Split into services, add gateway | Phase 1–4 tests still pass |
| 6 | Kafka, saga, outbox, notifications | Duplicate and failure tests pass |
| 7 | Docker Compose, Ansible deployment, load test | Clean setup works from the README |
| 8 | Optional AI assistant | Handles LLM errors and unknown questions |

## Instructions for the AI agent

1. Work on **one phase at a time**. Never generate or upload the whole project in one step.
2. Before coding, explain the phase plan and files to be changed, then wait for approval.
3. Create a branch such as `phase-1-auth`. Make small commits with clear messages.
4. Run the build and tests. Report real results, including failures.
5. Update the README, then explain the key code and design decisions in simple language.
6. **Stop and ask for approval before pushing.** After approval, push the branch and open a pull request.
7. Do not start the next phase until the developer has reviewed, merged and said to continue.
8. Never backdate commits, commit secrets, force-push or skip failing tests.
9. Ask when a requirement is unclear instead of guessing.

## Definition of done

All required phases are merged, tests pass, and the README has setup steps, an architecture diagram, API examples, load test results, known limits and a note that AI assistance was used.
