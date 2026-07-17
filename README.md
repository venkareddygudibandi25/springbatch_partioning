# ⚡ Spring Boot Batch Processing & Partitioning

A high-performance batch processing system built with **Spring Boot 3.x** and **Spring Batch**. This project demonstrates **multithreaded step partitioning** to concurrently import a large number of customer records from a CSV file into a MySQL database, along with custom error handling (skip/log) and a database-to-CSV filtered export job.

---

## 🚀 Key Features

### 1. Multithreaded Step Partitioning (`CustomerPartitioner`)
* Reads a source data file (`customers.csv`) and dynamically calculates line ranges.
* Divides the work into multiple partitions based on the grid size (configured to 4).
* A `ThreadPoolTaskExecutor` spawns worker threads to execute each partition in parallel.
* Each thread has its own `FlatFileItemReader` (using `@StepScope`), eliminating synchronization bottlenecks and race conditions.

### 2. Fault Tolerance & Error Logging (`skipListener`)
* Configured with a `SkipListener` to catch runtime record processing or validation errors.
* Automatically captures skipped records, logs the error messages, and stores the failure metadata in the `skipped_records` database table via JPA.

### 3. Filtered CSV Export Job (`CustomerExportBatchConfig`)
* Queries customer records from the database filtered by country (`USA` and `Canada`).
* Exports them into a formatted CSV file at `/export/customers_export.csv`.

### 4. REST Controller Entry Points (`JobController`)
* Exposes REST endpoints to trigger the import and export batch jobs on demand with unique execution parameters.

---

## 🛠️ Technology Stack

* **Java Version:** 21
* **Framework:** Spring Boot 3.5.7, Spring Batch
* **Database:** MySQL
* **Libraries:** Hibernate, Spring Data JPA, Lombok, Apache POI
* **Build Tool:** Maven

---

## ⚙️ Configuration & Database Setup

### 1. Database Setup
Create the MySQL database:
```sql
CREATE DATABASE springbatchpartioning;
```

Verify your credentials in [application.properties](file:///d:/GVR/springbatch_partioning/src/main/resources/application.properties):
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/springbatchpartioning?useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=Spsoft@630
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
```

* **Note:** The Spring Batch metadata tables (`BATCH_*`) are automatically initialized on startup via `spring.batch.jdbc.initialize-schema=always`.

---

## 📦 How to Run the Application

1. Make sure MySQL is running and the database is created.
2. Put your source CSV file (`customers.csv`) in `src/main/resources/`.
3. Open your terminal in the project directory and run:

```bash
# Build the project
mvn clean install

# Launch the Spring Boot application
mvn spring-boot:run
```

The application runs on `http://localhost:8080`.

---

## 🔗 REST API Endpoints

| HTTP Method | Endpoint | Description |
| :--- | :--- | :--- |
| **POST** | `/jobs/importCustomers` | Triggers the partitioned CSV-to-Database customer import job. |
| **POST** | `/jobs/exportcustomersTocsv` | Triggers the Database-to-CSV customer export job (filtered by USA/Canada). |

---

## 📁 Project Structure

* [SpringBatchConfig.java](file:///d:/GVR/springbatch_partioning/src/main/java/com/example/demo/batch/SpringBatchConfig.java) - Configures the partition step, thread pools, reader, writer, and skip handler.
* [CustomerPartitioner.java](file:///d:/GVR/springbatch_partioning/src/main/java/com/example/demo/batch/CustomerPartitioner.java) - Splits the CSV file dynamically into grid ranges.
* [CustomerExportBatchConfig.java](file:///d:/GVR/springbatch_partioning/src/main/java/com/example/demo/batch/CustomerExportBatchConfig.java) - Configures the CSV export job.
* [JobController.java](file:///d:/GVR/springbatch_partioning/src/main/java/com/example/demo/controller/JobController.java) - Defines endpoints to invoke the batch jobs.
