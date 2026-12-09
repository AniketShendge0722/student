package student.mgt.serviceimpl.excel.student;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import student.mgt.dto.excel.ExcelImportResult;
import student.mgt.dto.student.StudentDTO;
import student.mgt.entity.school.SchoolClass;
import student.mgt.entity.section.Section;
import student.mgt.exception.DuplicateResourceException;
import student.mgt.service.excel.student.StudentExcelService;
import student.mgt.service.school.SchoolClassService;
import student.mgt.service.section.SectionService;
import student.mgt.service.student.StudentService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class StudentExcelServiceImpl implements StudentExcelService {

    private static final int MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final String[] HEADERS = {
            "Student Name", "Roll No", "Class Name", "Class ID",
            "Section ID", "Gender", "Date of Birth", "Address",
            "Phone", "Email", "Admission Date", "Parent ID",
            "Bus ID", "Active"
    };

    private final StudentService studentService;
    private final SchoolClassService schoolClassService;
    private final SectionService sectionService;

    public StudentExcelServiceImpl(
            StudentService studentService,
            SchoolClassService schoolClassService,
            SectionService sectionService) {

        this.studentService = studentService;
        this.schoolClassService = schoolClassService;
        this.sectionService = sectionService;
    }

    @Override
    public byte[] generateTemplate() {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Students");
            createHeader(sheet, workbook);

            Sheet instructions = workbook.createSheet("Instructions");

            String[][] rows = {
                    {"Column", "Instructions"},
                    {"Student Name", "Required. Letters and spaces only."},
                    {"Roll No", "Required. Must be unique."},
                    {"Class Name", "Required. Must match an active class."},
                    {"Class ID", "Optional. Must belong to the selected class."},
                    {"Section ID", "Optional. Must belong to the selected class."},
                    {"Gender", "Required. Male, Female or Other."},
                    {"Date of Birth", "Required. Format yyyy-MM-dd. Must be in the past."},
                    {"Address", "Required. Maximum 500 characters."},
                    {"Phone", "Required. Valid 10-digit Indian mobile number."},
                    {"Email", "Required. Must be a valid email address."},
                    {"Admission Date", "Required. Format yyyy-MM-dd. Cannot be in the future."},
                    {"Parent ID", "Required. Use an existing parent ID in your school."},
                    {"Bus ID", "Optional. Use an existing bus ID in your school."},
                    {"Active", "Required. Enter TRUE or FALSE."},
                    {"Important", "Do not change the column headers. Delete blank or unwanted rows."},
                    {"Duplicate policy", "Duplicate roll numbers are skipped, not overwritten."}
            };

            for (int i = 0; i < rows.length; i++) {
                Row row = instructions.createRow(i);
                for (int j = 0; j < rows[i].length; j++) {
                    row.createCell(j).setCellValue(rows[i][j]);
                }
            }

            instructions.setColumnWidth(0, 6500);
            instructions.setColumnWidth(1, 15000);

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException("Could not generate student template.", e);
        }
    }

    @Override
    public byte[] exportStudents() {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Students");
            createHeader(sheet, workbook);

            List<StudentDTO> students = studentService.findAll();

            int rowNumber = 1;

            for (StudentDTO student : students) {
                Row row = sheet.createRow(rowNumber++);

                setCell(row, 0, student.getName());
                setCell(row, 1, student.getRollNo());
                setCell(row, 2, student.getClassName());
                setCell(row, 3, student.getClassId());
                setCell(row, 4, student.getSectionId());
                setCell(row, 5, student.getGender());
                setCell(row, 6, student.getDob());
                setCell(row, 7, student.getAddress());
                setCell(row, 8, student.getPhone());
                setCell(row, 9, student.getEmail());
                setCell(row, 10, student.getAdmissionDate());
                setCell(row, 11, student.getParentId());
                setCell(row, 12, student.getBusId());
                setCell(row, 13, student.getActive());
            }

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.setColumnWidth(i, 5500);
            }

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException("Could not export students.", e);
        }
    }

    @Override
    public ExcelImportResult importStudents(MultipartFile file) {

        ExcelImportResult result = new ExcelImportResult();

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an Excel file.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Excel file cannot exceed 5 MB.");
        }

        String filename = file.getOriginalFilename();

        if (filename == null ||
                !filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new IllegalArgumentException("Only .xlsx Excel files are supported.");
        }

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {

            Sheet sheet = workbook.getSheet("Students");

            if (sheet == null) {
                throw new IllegalArgumentException(
                        "Excel file must contain a sheet named Students."
                );
            }

            Row headerRow = sheet.getRow(0);

            if (headerRow == null) {
                throw new IllegalArgumentException("Excel header row is missing.");
            }

            DataFormatter formatter = new DataFormatter();

            for (int i = 0; i < HEADERS.length; i++) {
                String actual = getCellValue(headerRow, i, formatter);

                if (!HEADERS[i].equalsIgnoreCase(actual.trim())) {
                    throw new IllegalArgumentException(
                            "Invalid column at position " + (i + 1)
                                    + ". Expected: " + HEADERS[i]
                    );
                }
            }

            List<SchoolClass> activeClasses =
                    schoolClassService.findAllActive();

            Set<String> processedRollNumbers = new HashSet<>();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (isBlankRow(row, formatter)) {
                    continue;
                }

                result.setTotalRows(result.getTotalRows() + 1);

                try {
                    StudentDTO dto = readStudent(row, formatter, activeClasses);

                    String rollNo = dto.getRollNo().trim().toLowerCase(Locale.ROOT);

                    if (processedRollNumbers.contains(rollNo)) {
                        result.setSkippedCount(result.getSkippedCount() + 1);
                        result.getErrors().add(
                                "Row " + (i + 1)
                                        + ": Duplicate roll number in this Excel file. Skipped."
                        );
                        continue;
                    }

                    studentService.save(dto);
                    processedRollNumbers.add(rollNo);

                    result.setImportedCount(result.getImportedCount() + 1);

                } catch (DuplicateResourceException e) {

                    result.setSkippedCount(result.getSkippedCount() + 1);
                    result.getErrors().add(
                            "Row " + (i + 1) + ": Duplicate roll number. Skipped."
                    );

                } catch (RuntimeException e) {

                    result.setFailedCount(result.getFailedCount() + 1);

                    String reason = e.getMessage() == null
                            ? "Invalid student data."
                            : e.getMessage();

                    result.getErrors().add(
                            "Row " + (i + 1) + ": " + reason
                    );
                }
            }

            return result;

        } catch (IOException e) {
            throw new IllegalArgumentException(
                    "Could not read the Excel file. Please check the file format."
            );
        }
    }

    private StudentDTO readStudent(
            Row row,
            DataFormatter formatter,
            List<SchoolClass> activeClasses) {

        StudentDTO dto = new StudentDTO();

        String name = value(row, 0, formatter);
        String rollNo = value(row, 1, formatter);
        String className = value(row, 2, formatter);
        String classIdText = value(row, 3, formatter);
        String sectionIdText = value(row, 4, formatter);
        String gender = value(row, 5, formatter);
        String dobText = value(row, 6, formatter);
        String address = value(row, 7, formatter);
        String phone = value(row, 8, formatter);
        String email = value(row, 9, formatter);
        String admissionText = value(row, 10, formatter);
        String parentIdText = value(row, 11, formatter);
        String busIdText = value(row, 12, formatter);
        String activeText = value(row, 13, formatter);

        if (name.length() < 2 || name.length() > 100
                || !name.matches("[a-zA-Z ]+")) {
            throw new IllegalArgumentException("Invalid student name.");
        }

        if (rollNo.isBlank() || rollNo.length() > 30) {
            throw new IllegalArgumentException("Valid roll number is required.");
        }

        if (className.isBlank() || className.length() > 30) {
            throw new IllegalArgumentException("Valid class name is required.");
        }

        SchoolClass selectedClass = activeClasses.stream()
                .filter(c -> c.getClassName().equalsIgnoreCase(className))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Class does not exist or is inactive: " + className
                ));

        if (!classIdText.isBlank()) {
            Long classId = parsePositiveId(classIdText, "Class ID");

            selectedClass = activeClasses.stream()
                    .filter(c -> c.getId().equals(classId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Class ID is invalid or inactive."
                    ));

            if (!selectedClass.getClassName().equalsIgnoreCase(className)) {
                throw new IllegalArgumentException(
                        "Class ID does not match Class Name."
                );
            }
        }

        Long sectionId = optionalPositiveId(sectionIdText, "Section ID");

        if (sectionId != null) {
            Section section = sectionService.findById(sectionId);

            if (!section.isActive()) {
                throw new IllegalArgumentException("Selected section is inactive.");
            }

            if (section.getClassId() == null
                    || !section.getClassId().equals(selectedClass.getId())) {
                throw new IllegalArgumentException(
                        "Section does not belong to the selected class."
                );
            }
        }

        if (!gender.equalsIgnoreCase("Male")
                && !gender.equalsIgnoreCase("Female")
                && !gender.equalsIgnoreCase("Other")) {
            throw new IllegalArgumentException(
                    "Gender must be Male, Female or Other."
            );
        }

        if (address.isBlank() || address.length() > 500) {
            throw new IllegalArgumentException("Valid address is required.");
        }

        if (!phone.matches("^[6-9][0-9]{9}$")) {
            throw new IllegalArgumentException(
                    "Phone must be a valid 10-digit Indian mobile number."
            );
        }

        if (email.length() > 100
                || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Valid email address is required.");
        }

        LocalDate dob = parseDate(row.getCell(6), dobText, "Date of Birth");
        LocalDate admissionDate = parseDate(row.getCell(10), admissionText, "Admission Date");

        if (!dob.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Date of Birth must be in the past.");
        }

        if (admissionDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Admission Date cannot be in the future.");
        }

        Long parentId = parsePositiveId(parentIdText, "Parent ID");
        Long busId = optionalPositiveId(busIdText, "Bus ID");

        Boolean active;

        if (activeText.equalsIgnoreCase("true")
                || activeText.equalsIgnoreCase("active")) {
            active = true;
        } else if (activeText.equalsIgnoreCase("false")
                || activeText.equalsIgnoreCase("inactive")) {
            active = false;
        } else {
            throw new IllegalArgumentException(
                    "Active must be TRUE, FALSE, Active or Inactive."
            );
        }

        dto.setName(name);
        dto.setRollNo(rollNo);
        dto.setClassName(selectedClass.getClassName());
        dto.setClassId(selectedClass.getId());
        dto.setSectionId(sectionId);
        dto.setGender(normalizeGender(gender));
        dto.setDob(dob);
        dto.setAddress(address);
        dto.setPhone(phone);
        dto.setEmail(email);
        dto.setAdmissionDate(admissionDate);
        dto.setParentId(parentId);
        dto.setBusId(busId);
        dto.setActive(active);

        return dto;
    }

    private LocalDate parseDate(
            Cell cell, String value, String fieldName) {

        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }

        if (cell != null
                && cell.getCellType() == CellType.NUMERIC
                && DateUtil.isCellDateFormatted(cell)) {
            return DateUtil.getLocalDateTime(
                    cell.getNumericCellValue()
            ).toLocalDate();
        }

        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    fieldName + " must use yyyy-MM-dd format."
            );
        }
    }

    private Long parsePositiveId(String value, String fieldName) {

        if (value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }

        try {
            long id = Long.parseLong(value.trim());

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive whole number."
            );
        }
    }

    private Long optionalPositiveId(String value, String fieldName) {
        return value.isBlank() ? null : parsePositiveId(value, fieldName);
    }

    private String normalizeGender(String gender) {
        if (gender.equalsIgnoreCase("male")) return "Male";
        if (gender.equalsIgnoreCase("female")) return "Female";
        return "Other";
    }

    private String value(Row row, int index, DataFormatter formatter) {
        return getCellValue(row, index, formatter).trim();
    }

    private String getCellValue(
            Row row, int index, DataFormatter formatter) {

        if (row == null || row.getCell(index) == null) {
            return "";
        }

        return formatter.formatCellValue(row.getCell(index));
    }

    private boolean isBlankRow(Row row, DataFormatter formatter) {

        if (row == null) {
            return true;
        }

        for (int i = 0; i < HEADERS.length; i++) {
            if (!getCellValue(row, i, formatter).isBlank()) {
                return false;
            }
        }

        return true;
    }

    private void createHeader(Sheet sheet, Workbook workbook) {

        Row header = sheet.createRow(0);

        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);

        for (int i = 0; i < HEADERS.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(HEADERS[i]);
            cell.setCellStyle(style);
            sheet.setColumnWidth(i, 5500);
        }

        sheet.createFreezePane(0, 1);
    }

    private void setCell(Row row, int index, Object value) {

        Cell cell = row.createCell(index);

        if (value == null) {
            cell.setCellValue("");
        } else if (value instanceof LocalDate date) {
            cell.setCellValue(date.toString());
        } else {
            cell.setCellValue(value.toString());
        }
    }
}
