## Section 1: Architecture Summary
This app is built with Spring Boot and has two types of controllers. The Admin and Doctor dashboards are web pages made with Thymeleaf. All other parts use REST APIs, which send and receive data.
The app has two databases. MySQL saves details of patients, doctors, appointments and admins. MongoDB saves prescriptions. Every controller sends the request to one shared service layer, where the main logic happens. The service layer then asks the right repository to get or save the data. MySQL data is handled as JPA entities, and MongoDB data is handled as documents.

## Section 2: Numbered Flow of Data and Control
1. The user accesses the AdminDashboard or DoctorDashboard, or a REST module such as Appointments or PatientDashboard.
2. Dashboard requests are routed to the Thymeleaf controllers, while REST module requests reach the REST controllers through a JSON API.
3. Both types of controller call the common service layer, which handles the business logic.
4. The service layer uses the MySQL repositories or the MongoDB repository, depending on the data needed.
5. The repositories access their databases: MySQL for patient, doctor, appointment and admin data, and MongoDB for prescriptions.
6. MySQL data is mapped to JPA entities (Patient, Doctor, Appointment, Admin), and MongoDB data is mapped to the Prescription document model.
7. The models are returned through the service layer to the controllers, which render Thymeleaf pages for dashboards or send JSON responses to REST clients.
