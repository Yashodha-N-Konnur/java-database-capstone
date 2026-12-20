# Smart Clinic Management System
 
A full-stack clinic management web application built with **Spring Boot**. Admins manage doctors, doctors manage their appointments and write prescriptions, and patients register, find doctors and book visits. Structured data lives in **MySQL**, and prescriptions live in **MongoDB Atlas**.
 
## Features
 
- **Admin:** log in, add doctors, view and filter doctors, delete a doctor (and their appointments).
- **Doctor:** log in, view appointments by date and patient name, write a prescription with several medicines, each with its own dosage.
- **Patient:** sign up, log in, browse doctors, book an appointment, view their appointments.
- **Security:** JWT tokens with role checks (admin, doctor, patient). A token that is changed or expired gets `401 Unauthorized`.
 
## Tech stack
 
| Area | Technology |
| --- | --- |
| Language and framework | Java 17+, Spring Boot 3.4 |
| Web | Spring MVC (REST controllers), Thymeleaf dashboards, HTML, CSS, JavaScript (ES modules) |
| Relational database | MySQL 8 with Spring Data JPA and Hibernate |
| Document database | MongoDB Atlas with Spring Data MongoDB |
| Authentication | JWT (jjwt 0.12) |
| Build | Maven (Maven wrapper included) |
 
## Architecture
 
```
Browser (HTML + JavaScript)
        |  fetch()
        v
Controllers  ->  Service layer  ->  Repositories  ->  MySQL (doctors, patients, appointments)
                                                   ->  MongoDB (prescriptions)
```
 
- **Controllers** handle HTTP, check the token and choose the status code.
- **Services** hold the business rules (for example, rejecting a duplicate prescription).
- **Repositories** are Spring Data interfaces for the databases.
- A prescription links to MySQL only through its `appointmentId`.
 
See [`schema-architecture.md`](schema-architecture.md) for the design notes and [`user_stories.md`](user_stories.md) for the requirements, which were tracked as GitHub issues.
 
## Screenshots
 
| Home | Admin dashboard | Doctor dashboard |
| --- | --- | --- |
| ![Home](https://drive.google.com/file/d/1MvJ03EnfelRjGcbcSdGJMMY0Ml3ll-Ac/view?usp=sharing) | ![Admin](https://github.com/Yashodha-N-Konnur/java-database-capstone/blob/main/screenshots/Admin.png) | ![Doctor](http://localhost:8080/adminDashboard/eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsImlhdCI6MTc5Nzc4MDA3NiwiZXhwIjoxNzk4Mzg0ODc2fQ.UpM13jukkbKQqxK7ZirFW5u1K2d3D7RaA4S8WazBn-k) |
 
| MySQL data | MongoDB data |
| --- | --- |
| ![MySQL](https://drive.google.com/file/d/1o8jFsS9lAm8BPp-0oo-MSMchf24a2BKH/view?usp=sharing) | ![MongoDB](https://drive.google.com/file/d/1T1A_m_yH1S75iFq081ireo5Y_hvHlJcV/view?usp=sharing) |
 
## API overview
 
The token is part of the URL path. `api.path` is `/`.
 
| Method and path | Role | Purpose |
| --- | --- | --- |
| POST `/admin` | Admin | Log in |
| GET `/doctor` | Public | List doctors |
| POST `/doctor/login` | Doctor | Log in |
| POST `/doctor/{token}` | Admin | Add a doctor |
| PUT `/doctor/{token}` | Admin | Update a doctor |
| DELETE `/doctor/{id}/{token}` | Admin | Delete a doctor |
| GET `/doctor/filter/{name}/{time}/{speciality}` | Public | Filter doctors (`null` skips a filter) |
| GET `/doctor/availability/{user}/{doctorId}/{date}/{token}` | Any user | Free slots on a date |
| POST `/patient` | Public | Register |
| POST `/patient/login` | Patient | Log in |
| GET `/patient/{token}` | Patient | Own details |
| GET `/patient/{id}/{user}/{token}` | Patient or doctor | Appointments |
| GET `/patient/filter/{condition}/{name}/{token}` | Patient | Filter appointments |
| POST, PUT `/appointments/{token}` | Patient | Book, update |
| DELETE `/appointments/{id}/{token}` | Patient | Cancel |
| GET `/appointments/{date}/{patientName}/{token}` | Doctor | Appointments for a day |
| POST `/prescription/{token}` | Doctor | Save a prescription |
| GET `/prescription/{appointmentId}/{token}` | Doctor | Read a prescription |
 
## Run it locally
 
**Prerequisites:** Java 17 or newer, MySQL 8, and a MongoDB Atlas cluster (the free tier works).
 
1. Clone the repository.
2. Create the database in MySQL: `CREATE DATABASE cms;`
3. In `app/src/main/resources`, create `application-local.properties`. This file is git-ignored, so your secrets stay private:
 
   ```properties
   spring.datasource.password=YOUR_MYSQL_PASSWORD
   spring.data.mongodb.uri=mongodb+srv://USER:PASSWORD@YOUR_CLUSTER.mongodb.net/prescriptions?retryWrites=true&w=majority
   jwt.secret=A_LONG_RANDOM_SECRET_AT_LEAST_32_CHARACTERS
   ```
 
4. In MongoDB Atlas, add your IP address under Network Access.
5. From the `app` folder, run:
 
   ```
   ./mvnw spring-boot:run "-Dspring-boot.run.profiles=local"
   ```
 
6. Open `http://localhost:8080`.
 
Never commit real passwords or connection strings. This repository is public, so `application.properties` only holds placeholders.
 
## Known limitations and next steps
 
- Passwords are stored as plain text. They should be hashed with BCrypt.
- The token travels in the URL. It should move to an `Authorization: Bearer` header, ideally with Spring Security.
- Add global exception handling, pagination and automated tests (JUnit and Mockito).
- Check that an appointment exists before saving a prescription for it, because the MySQL and MongoDB link is not enforced by a database.
- Docker Compose for one-command startup.
 
## What I learned
 
Layered architecture, JPA relationships and lazy loading, JWT authentication, using two databases for different kinds of data, REST design with proper status codes, and keeping secrets out of a public repository.
 
