package student.mgt.controller.attendence;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import student.mgt.dto.attendance.AttendanceDTO;
import student.mgt.service.attendance.AttendanceService;
import student.mgt.service.excel.attendance.AttendanceExcelService;
import student.mgt.dto.excel.ExcelImportResult;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import student.mgt.service.student.StudentService;
import student.mgt.entity.attendance.AttendanceStatus;

import java.time.LocalDate;
import student.mgt.dto.attendance.AttendanceBulkDTO;
import student.mgt.dto.attendance.AttendanceBulkItemDTO;
import student.mgt.dto.student.StudentDTO;

import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AttendanceExcelService attendanceExcelService;
    private final StudentService studentService;

    public AttendanceController(
            AttendanceService attendanceService,
            StudentService studentService,
            AttendanceExcelService attendanceExcelService) {

        this.attendanceService = attendanceService;
        this.studentService = studentService;
        this.attendanceExcelService = attendanceExcelService;
    }

    @GetMapping
    public String attendanceList(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(required = false)
            Long studentId,

            Model model) {

        if (date == null) {
            date = LocalDate.now();
        }

        if (studentId != null) {

            model.addAttribute(
                    "attendanceList",
                    attendanceService.findByStudentIdAndDate(
                            studentId, date
                    )
            );

        } else {

            model.addAttribute(
                    "attendanceList",
                    attendanceService.findByDate(date)
            );
        }

        model.addAttribute("selectedDate", date);
        model.addAttribute("selectedStudentId", studentId);

        loadDropdowns(model);

        addAttendanceSummary(model, date);

        return "attendance/attendance";
    }

    @GetMapping("/add")
    public String addAttendance(Model model) {

        AttendanceDTO attendanceDTO = new AttendanceDTO();
        attendanceDTO.setDate(LocalDate.now());

        model.addAttribute("attendanceDTO", attendanceDTO);

        loadDropdowns(model);

        return "attendance/attendance";
    }

    @PostMapping("/save")
    public String saveAttendance(
            @Valid @ModelAttribute("attendanceDTO")
            AttendanceDTO attendanceDTO,

            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            loadDropdowns(model);
            addAttendanceSummary(model, LocalDate.now());

            return "attendance/attendance";
        }

        try {
            attendanceService.save(attendanceDTO);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Attendance marked successfully!"
            );

            return "redirect:/attendance?date=" + attendanceDTO.getDate();

        } catch (RuntimeException ex) {

            model.addAttribute("errorMessage", ex.getMessage());

            loadDropdowns(model);
            addAttendanceSummary(model, attendanceDTO.getDate());

            return "attendance/attendance";
        }
    }

    @GetMapping("/edit/{id}")
    public String editAttendance(
            @PathVariable Long id,
            Model model) {

        model.addAttribute(
                "attendanceDTO",
                attendanceService.findById(id)
        );

        loadDropdowns(model);

        return "attendance/attendance";
    }

    @PostMapping("/update/{id}")
    public String updateAttendance(
            @PathVariable Long id,

            @Valid @ModelAttribute("attendanceDTO")
            AttendanceDTO attendanceDTO,

            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            loadDropdowns(model);
            addAttendanceSummary(model, attendanceDTO.getDate());

            return "attendance/attendance";
        }

        try {
            attendanceService.update(id, attendanceDTO);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Attendance updated successfully!"
            );

            return "redirect:/attendance?date=" + attendanceDTO.getDate();

        } catch (RuntimeException ex) {

            model.addAttribute("errorMessage", ex.getMessage());

            loadDropdowns(model);
            addAttendanceSummary(model, attendanceDTO.getDate());

            return "attendance/attendance";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteAttendance(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            attendanceService.deleteById(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Attendance deleted successfully!"
            );

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/attendance/attendance";
    }


    // Excel template download
    @GetMapping("/excel/template")
    public ResponseEntity<byte[]> downloadAttendanceTemplate() {
        return excelResponse(
                attendanceExcelService.generateTemplate(),
                "attendance-template.xlsx"
        );
    }

    // Excel export
    @GetMapping("/excel/export")
    public ResponseEntity<byte[]> exportAttendance() {
        return excelResponse(
                attendanceExcelService.exportAttendance(),
                "attendance-export.xlsx"
        );
    }

    // Excel import
    @PostMapping("/excel/import")
    public String importAttendance(
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {

        try {
            ExcelImportResult result =
                    attendanceExcelService.importAttendance(file);

            redirectAttributes.addFlashAttribute(
                    "excelImportResult", result
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Attendance import completed. Imported: "
                            + result.getImportedCount()
                            + ", Skipped: " + result.getSkippedCount()
                            + ", Failed: " + result.getFailedCount()
            );

        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/attendance";
    }

    private ResponseEntity<byte[]> excelResponse(
            byte[] content,
            String filename) {

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\""
                )
                .body(content);
    }
    private void loadDropdowns(Model model) {

        model.addAttribute(
                "students",
                studentService.findAll()
        );

        model.addAttribute(
                "attendanceStatuses",
                AttendanceStatus.values()
        );
    }

    private void addAttendanceSummary(
            Model model,
            LocalDate date) {

        model.addAttribute(
                "totalAttendance",
                attendanceService.countByDate(date)
        );

        model.addAttribute(
                "presentCount",
                attendanceService.countByDateAndStatus(
                        date, AttendanceStatus.PRESENT
                )
        );

        model.addAttribute(
                "absentCount",
                attendanceService.countByDateAndStatus(
                        date, AttendanceStatus.ABSENT
                )
        );

        model.addAttribute(
                "lateCount",
                attendanceService.countByDateAndStatus(
                        date, AttendanceStatus.LATE
                )
        );
    }
    @GetMapping("/bulk")
    public String bulkAttendance(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) String className,
            Model model) {

        if (date == null) {
            date = LocalDate.now();
        }

        List<StudentDTO> allStudents = studentService.findAll();

        List<String> classNames = allStudents.stream()
                .map(StudentDTO::getClassName)
                .filter(name -> name != null && !name.isBlank())
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        if (className == null || className.isBlank()) {
            className = classNames.isEmpty() ? null : classNames.get(0);
        }

        AttendanceBulkDTO bulkDTO = new AttendanceBulkDTO();
        bulkDTO.setDate(date);
        bulkDTO.setClassName(className);

        Map<Long, AttendanceDTO> existingRecords = new HashMap<>();

        attendanceService.findByDate(date).forEach(record ->
                existingRecords.put(record.getStudentId(), record)
        );

        if (className != null) {

            List<StudentDTO> students =
                    studentService.findByClassName(className);

            for (StudentDTO student : students) {

                if (!Boolean.TRUE.equals(student.getActive())) {
                    continue;
                }

                AttendanceBulkItemDTO row =
                        new AttendanceBulkItemDTO();

                row.setStudentId(student.getId());
                row.setStudentName(student.getName());
                row.setRollNo(student.getRollNo());

                AttendanceDTO existing =
                        existingRecords.get(student.getId());

                if (existing != null) {
                    row.setStatus(existing.getStatus());
                    row.setRemarks(existing.getRemarks());
                    row.setSelected(true);
                }

                bulkDTO.getRows().add(row);
            }
        }

        model.addAttribute("bulkDTO", bulkDTO);
        model.addAttribute("classNames", classNames);
        model.addAttribute("attendanceStatuses", AttendanceStatus.values());

        model.addAttribute("totalStudents", bulkDTO.getRows().size());

        model.addAttribute("totalAttendance",
                attendanceService.countByDate(date));

        model.addAttribute("presentCount",
                attendanceService.countByDateAndStatus(
                        date, AttendanceStatus.PRESENT));

        model.addAttribute("absentCount",
                attendanceService.countByDateAndStatus(
                        date, AttendanceStatus.ABSENT));

        model.addAttribute("lateCount",
                attendanceService.countByDateAndStatus(
                        date, AttendanceStatus.LATE));

        return "attendance/attendance-bulk";
    }


    @PostMapping("/bulk/save")
    public String saveBulkAttendance(
            @ModelAttribute("bulkDTO") AttendanceBulkDTO bulkDTO,
            RedirectAttributes redirectAttributes) {

        try {

            int changed = attendanceService.saveBulk(
                    bulkDTO.getDate(),
                    bulkDTO.getClassName(),
                    bulkDTO.getRows()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    changed + " attendance record(s) saved successfully."
            );

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/attendance/bulk?date="
                + bulkDTO.getDate()
                + "&className="
                + java.net.URLEncoder.encode(
                bulkDTO.getClassName(),
                java.nio.charset.StandardCharsets.UTF_8
        );
    }

}