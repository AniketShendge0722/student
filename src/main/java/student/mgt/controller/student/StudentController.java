package student.mgt.controller.student;

import jakarta.validation.Valid;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import student.mgt.dto.excel.ExcelImportResult;
import student.mgt.dto.student.StudentDTO;
import student.mgt.service.student.StudentService;
import student.mgt.service.parent.ParentService;
import student.mgt.service.bus.BusService;
import student.mgt.service.school.SchoolClassService;
import student.mgt.service.excel.student.StudentExcelService;

@Controller
@RequestMapping("/students")
public class StudentController {

    private final StudentService studentService;
    private final ParentService parentService;
    private final BusService busService;
    private final SchoolClassService schoolClassService;
    private final StudentExcelService studentExcelService;

    public StudentController(
            StudentService studentService,
            ParentService parentService,
            BusService busService,
            SchoolClassService schoolClassService,
            StudentExcelService studentExcelService) {

        this.studentService = studentService;
        this.parentService = parentService;
        this.busService = busService;
        this.schoolClassService = schoolClassService;
        this.studentExcelService = studentExcelService;
    }

    @GetMapping
    public String listStudents(
            @RequestParam(required = false) String keyword,
            Model model) {

        if (keyword != null && !keyword.isBlank()) {
            model.addAttribute(
                    "students",
                    studentService.searchStudents(keyword)
            );
        } else {
            model.addAttribute(
                    "students",
                    studentService.findAll()
            );
        }

        model.addAttribute("keyword", keyword);
        model.addAttribute("totalStudents", studentService.count());

        return "student/students";
    }

    @GetMapping("/add")
    public String addStudent(Model model) {

        model.addAttribute("studentDTO", new StudentDTO());
        loadDropdowns(model);

        return "student/add-student";
    }

    @PostMapping("/save")
    public String saveStudent(
            @Valid @ModelAttribute("studentDTO") StudentDTO studentDTO,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            loadDropdowns(model);
            return "student/add-student";
        }

        try {
            studentService.save(studentDTO);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Student registered successfully!"
            );

            return "redirect:/students";

        } catch (RuntimeException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            loadDropdowns(model);
            return "student/add-student";
        }
    }

    @GetMapping("/edit/{id}")
    public String editStudent(
            @PathVariable Long id,
            Model model) {

        model.addAttribute(
                "studentDTO",
                studentService.findById(id)
        );

        loadDropdowns(model);

        return "student/edit-student";
    }

    @PostMapping("/update/{id}")
    public String updateStudent(
            @PathVariable Long id,
            @Valid @ModelAttribute("studentDTO") StudentDTO studentDTO,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            loadDropdowns(model);
            return "student/edit-student";
        }

        try {
            studentService.update(id, studentDTO);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Student updated successfully!"
            );

            return "redirect:/students";

        } catch (RuntimeException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            loadDropdowns(model);
            return "edit-student";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteStudent(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            studentService.deleteById(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Student deleted successfully!"
            );

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/students";
    }

    @GetMapping("/excel/template")
    public ResponseEntity<byte[]> downloadExcelTemplate() {

        return excelResponse(
                studentExcelService.generateTemplate(),
                "students-template.xlsx"
        );
    }

    @GetMapping("/excel/export")
    public ResponseEntity<byte[]> exportStudentsToExcel() {

        return excelResponse(
                studentExcelService.exportStudents(),
                "students-export.xlsx"
        );
    }

    @PostMapping("/excel/import")
    public String importStudentsFromExcel(
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {

        try {
            ExcelImportResult result =
                    studentExcelService.importStudents(file);

            redirectAttributes.addFlashAttribute(
                    "excelImportResult",
                    result
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Excel import completed. Imported: "
                            + result.getImportedCount()
                            + ", Skipped: "
                            + result.getSkippedCount()
                            + ", Failed: "
                            + result.getFailedCount()
            );

        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Excel import failed: " + ex.getMessage()
            );
        }

        return "redirect:/students";
    }

    private ResponseEntity<byte[]> excelResponse(
            byte[] content,
            String filename) {

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(
                MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                )
        );

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(filename)
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(content);
    }

    private void loadDropdowns(Model model) {

        model.addAttribute(
                "parents",
                parentService.findAll()
        );

        model.addAttribute(
                "buses",
                busService.findAll()
        );

        model.addAttribute(
                "classes",
                schoolClassService.findAllActive()
        );
    }
}
