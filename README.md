# Employee App (Java 23, Spring Boot 4.1, MySQL)

## Run
1. Start MySQL. The database `employee_db` is created automatically.
2. Set your MySQL password: `export DB_PASSWORD=yourpassword`
   (Windows PowerShell: `$env:DB_PASSWORD="yourpassword"`). Default is `root`.
3. `mvn spring-boot:run` (Maven 3.6.3+). App runs on http://localhost:8080

## APIs
| Method | URL | Use |
|---|---|---|
| POST | /api/employees | Add employee |
| GET | /api/employees | List employees |
| GET | /api/employees/{id} | One employee |
| POST | /api/attendance/{id}/checkin | Check in |
| POST | /api/attendance/{id}/checkout | Check out |
| GET | /api/reports/daily | Today's report |
| GET | /api/reports/daily?date=2026-12-24 | Report for a date |

## Test
    curl -X POST http://localhost:8080/api/employees -H "Content-Type: application/json" -d '{"name":"Anu","role":"Developer","salary":"30000","paidSalary":"20000","pending":"10000","overTime":"5"}'
    curl http://localhost:8080/api/employees
    curl -X POST http://localhost:8080/api/attendance/1/checkin
    curl -X POST http://localhost:8080/api/attendance/1/checkout
    curl http://localhost:8080/api/reports/daily
