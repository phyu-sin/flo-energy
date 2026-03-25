## Version - 1.0
## Author - Phyu Sin Aung
## About Project
- This project use Spring Boot 4.x and build REST API to upload meter data into Database.
- Spring Boot for fast, structured backend development
- JPA for clean persistence and maintainable repositories
- PostgreSQL for reliability and strong data integrity
- Spring Security for standard API authentication and protection
- JUnit for automated testing and safer refactoring

## Endpoints
# Generate Bearer Token first
- `POST /auth/login`
# Use Token from login call and call upload to import meter data into database
- `POST /api/energy/upload` 

## Sample login request body 
## credentials should have the same value as in application.properties
```json
{
  "username": "xxx", 
  "password": "xxxx"
}
```
## Sample upload request body 
- Key : file , Type : File , Value : attach csv meter data file

## Run Project
- run MeterApplication.java

## Run tests
```bash
./mvnw test
```
## Project Implementation
- config : Added proper Spring Security authentication flow with `AuthenticationManager`
- controller : AuthController for authentication endpoint and MeterController for import endpoint
- dto : Request/response and csvimportresult DTOs
- entity : Meter data entity with getter and setter
- exception : Global exception for project
- filter : Added JWT secret configuration instead of generating a new secret on every restart
- repository : for JPA repo
- service : Improved CSV ingestion service with validation, batching, and deterministic parsing
- util : Added token validation and generation
- resources : Added properties for application
- test :  Added JUnit tests for service, JWT utility, and REST controllers

## Expected Results
- Meter data imported into database. nmi data taken from 200 records and reading time & consumption data taken from 300 records.
- Errors and duplicates data are skip. Result body will show success /inserted row counts only.
- Insert queries can get from application log.