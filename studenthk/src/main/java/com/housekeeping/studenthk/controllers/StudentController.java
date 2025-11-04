package com.housekeeping.studenthk.controllers;

import com.housekeeping.studenthk.models.Student;
import com.housekeeping.studenthk.services.StudentRepository;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/students")
public class StudentController {

    @Autowired
    private StudentRepository repo;

    // Trim empty strings to null (helps @NotBlank and DB null vs empty)
    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    // Display all students
    @GetMapping({"", "/"})
    public String showStudentList(Model model) {
        List<Student> students = repo.findAll(Sort.by(Sort.Direction.ASC, "id"));
        model.addAttribute("students", students);
        return "students/index";
    }

    // Show create form (uses same template as edit)
    @GetMapping({"/create", "/add"})
    public String showCreatePage(Model model) {
        Student student = new Student();
        model.addAttribute("student", student);
        model.addAttribute("isEdit", false);
        return "students/addStudent";
    }

    // Handle create form submission
    @PostMapping("/create")
    public String createStudent(
            @Valid @ModelAttribute("student") Student student,
            BindingResult result,
            Model model
    ) {
        // validation errors from annotations
        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "students/addStudent";
        }

        // Trim inputs already handled by InitBinder (empty => null)
        if (student.getStudentId() == null || student.getStudentId().isEmpty()) {
            result.rejectValue("studentId", "student.studentId", "Student ID is required");
            model.addAttribute("isEdit", false);
            return "students/addStudent";
        }

        // Check duplicates BEFORE saving (friendly validation)
        if (repo.existsByStudentId(student.getStudentId())) {
            result.rejectValue("studentId", "student.studentId.duplicate", "This Student ID is already taken");
            model.addAttribute("isEdit", false);
            return "students/addStudent";
        }

        if (student.getEmail() != null && !student.getEmail().isEmpty() && repo.existsByEmail(student.getEmail())) {
            result.rejectValue("email", "student.email.duplicate", "This email is already registered");
            model.addAttribute("isEdit", false);
            return "students/addStudent";
        }

        // default enrollment date
        if (student.getEnrollmentDate() == null) {
            student.setEnrollmentDate(LocalDate.now());
        }

        repo.save(student);
        return "redirect:/students";
    }

    // Show edit form (expects ?id=... OR you can change to /edit/{id})
    @GetMapping("/edit")
    public String showEditPage(@RequestParam Long id, Model model) {
        try {
            Student student = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Invalid student ID"));
            model.addAttribute("student", student);
            model.addAttribute("isEdit", true);
            return "students/editStudent";
        } catch (Exception ex) {
            System.out.println("Error: " + ex.getMessage());
            return "redirect:/students";
        }
    }

    @PostMapping("/edit")
    public String updateStudent(
            @RequestParam Long id,
            @Valid @ModelAttribute("student") Student updatedStudent,
            BindingResult result,
            Model model
    ) {
        // If bean validation errors exist, show form again
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "students/editStudent";
        }

        try {
            Student student = repo.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid student ID"));

            // Trim handled by InitBinder; defensive null-checks
            String newSid = updatedStudent.getStudentId() == null ? "" : updatedStudent.getStudentId().trim();
            String newEmail = updatedStudent.getEmail() == null ? "" : updatedStudent.getEmail().trim();

            // Check duplicates among OTHER records only
            if (!newSid.isEmpty() && repo.existsByStudentIdAndIdNot(newSid, id)) {
                result.rejectValue("studentId", "student.studentId.duplicate", "This Student ID is already taken");
                model.addAttribute("isEdit", true);
                return "students/editStudent";
            }

            if (!newEmail.isEmpty() && repo.existsByEmailAndIdNot(newEmail, id)) {
                result.rejectValue("email", "student.email.duplicate", "This email is already registered");
                model.addAttribute("isEdit", true);
                return "students/editStudent";
            }

            // All good — copy fields and save
            student.setStudentId(newSid);
            student.setFullName(updatedStudent.getFullName());
            student.setDepartment(updatedStudent.getDepartment());
            student.setEmail(newEmail.isEmpty() ? null : newEmail);
            student.setPhoneNumber(updatedStudent.getPhoneNumber());
            student.setAddress(updatedStudent.getAddress());
            student.setAge(updatedStudent.getAge());
            student.setCgpa(updatedStudent.getCgpa());
            student.setRoomNumber(updatedStudent.getRoomNumber());
            student.setDateOfBirth(updatedStudent.getDateOfBirth());
            student.setEnrollmentDate(updatedStudent.getEnrollmentDate());

            repo.save(student);
        } catch (Exception ex) {
            System.out.println("Error updating student: " + ex.getMessage());
            // optionally add an error message to the model
        }

        return "redirect:/students";
    }

    // Delete student
    @GetMapping("/delete")
    public String deleteStudent(@RequestParam Long id) {
        try {
            Student student = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Invalid student ID"));
            repo.delete(student);
        } catch (Exception ex) {
            System.out.println("Error deleting student: " + ex.getMessage());
        }

        return "redirect:/students";
    }

    // Search by name or ID (bonus feature)
    @GetMapping("/search")
    public String searchStudents(@RequestParam("keyword") String keyword, Model model) {
        List<Student> students = repo.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .filter(s -> s.getFullName().toLowerCase().contains(keyword.toLowerCase())
                        || s.getStudentId().toLowerCase().contains(keyword.toLowerCase()))
                .toList();

        model.addAttribute("students", students);
        model.addAttribute("keyword", keyword);
        return "students/index";
    }
}
