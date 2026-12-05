package com.esd.roomswap;

import com.esd.roomswap.entity.Department;
import com.esd.roomswap.entity.Employee;
import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.repository.DepartmentRepository;
import com.esd.roomswap.repository.EmployeeRepository;
import com.esd.roomswap.repository.HostelRepository;
import com.esd.roomswap.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Test-only copy of db/insert_data.sql: the tests run on an empty H2 database, so this puts the
 * same Estate department, warden, demo students and hostel rooms in before each context starts.
 */
@Component
@RequiredArgsConstructor
public class TestData implements CommandLineRunner {

    private final DepartmentRepository departments;
    private final EmployeeRepository employees;
    private final StudentRepository students;
    private final HostelRepository hostel;

    @Override
    public void run(String... args) {
        if (students.count() > 0) return;
        Department estate = departments.save(Department.builder().name(Department.ESTATE).capacity(10).build());
        employees.save(Employee.builder().firstName("Hostel").lastName("Warden").email("warden@iiitb.ac.in")
                .title("Hostel Warden").department(estate).build());

        String[][] demo = {
                {"MT2026043", "Khushi", null, "khushi@iiitb.ac.in", "Block A", "101", "1"},
                {"MT2026075", "Priti", null, "priti@iiitb.ac.in", "Block A", "102", "1"},
                {"MT2026110", "Suchi", null, "suchi@iiitb.ac.in", "Block B", "201", "2"},
                {"MT2026120", "Nitya", "Shree", "nityashree@iiitb.ac.in", "Block B", "202", "2"},
        };
        for (String[] d : demo) {
            Student s = students.save(Student.builder().rollNumber(d[0]).firstName(d[1]).lastName(d[2]).email(d[3]).build());
            Hostel room = hostel.save(Hostel.builder().name(d[4]).roomNumber(d[5]).floor(Integer.parseInt(d[6])).student(s).build());
            s.setRoom(room);
        }
    }
}
