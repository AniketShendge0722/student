package student.mgt.serviceimpl.excel.attendance;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import student.mgt.dto.attendance.AttendanceDTO;
import student.mgt.dto.excel.ExcelImportResult;
import student.mgt.entity.attendance.AttendanceStatus;
import student.mgt.exception.DuplicateResourceException;
import student.mgt.service.attendance.AttendanceService;
import student.mgt.service.excel.attendance.AttendanceExcelService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AttendanceExcelServiceImpl implements AttendanceExcelService {

    private static final int MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final String[] HEADERS = {
            "Student ID", "Attendance Date", "Status", "Remarks"
    };

    private final AttendanceService attendanceService;

    public AttendanceExcelServiceImpl(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @Override
    public byte[] generateTemplate() {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Attendance");
            createHeader(sheet, workbook);

            Sheet instructions = workbook.createSheet("Instructions");

            String[][] rows = {
                    {"Column", "Instructions"},
                    {"Student ID", "Required. Enter an existing student ID from your school."},
                    {"Attendance Date", "Required. Format yyyy-MM-dd. Future dates are not allowed."},
                    {"Status", "Required. Enter PRESENT, ABSENT or LATE."},
                    {"Remarks", "Optional. Maximum 500 characters."},
                    {"Important", "Do not change the column headers. Remove blank or unwanted rows."},
                    {"Duplicate policy", "Existing student/date records and duplicate rows are skipped. Existing attendance is never overwritten."}
            };

            for (int i = 0; i < rows.length; i++) {
                Row row = instructions.createRow(i);
                for (int j = 0; j < rows[i].length; j++) {
                    row.createCell(j).setCellValue(rows[i][j]);
                }
            }

            for (int i = 0; i < 2; i++) {
                instructions.autoSizeColumn(i);
            }

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException("Unable to generate attendance template.", e);
        }
    }

    @Override
    public byte[] exportAttendance() {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Attendance");
            createHeader(sheet, workbook);

            List<AttendanceDTO> records = attendanceService.findAll();

            int rowNumber = 1;

            for (AttendanceDTO dto : records) {
                Row row = sheet.createRow(rowNumber++);

                row.createCell(0).setCellValue(
                        dto.getStudentId() == null ? "" : dto.getStudentId().toString());

                row.createCell(1).setCellValue(
                        dto.getDate() == null ? "" : dto.getDate().toString());

                row.createCell(2).setCellValue(
                        dto.getStatus() == null ? "" : dto.getStatus().name());

                row.createCell(3).setCellValue(
                        dto.getRemarks() == null ? "" : dto.getRemarks());
            }

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException("Unable to export attendance records.", e);
        }
    }

    @Override
    public ExcelImportResult importAttendance(MultipartFile file) {

        validateFile(file);

        ExcelImportResult result = new ExcelImportResult();
        Set<String> processedRecords = new HashSet<>();

        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {

            Sheet sheet = workbook.getSheet("Attendance");

            if (sheet == null) {
                throw new IllegalArgumentException(
                        "Excel sheet 'Attendance' was not found.");
            }

            validateHeaders(sheet);

            DataFormatter formatter = new DataFormatter();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (isBlankRow(row, formatter)) {
                    continue;
                }

                result.setTotalRows(result.getTotalRows() + 1);

                try {
                    AttendanceDTO dto = readAttendance(row, formatter);

                    String recordKey = dto.getStudentId() + "|" + dto.getDate();

                    if (processedRecords.contains(recordKey)) {
                        result.setSkippedCount(result.getSkippedCount() + 1);
                        result.getErrors().add(
                                "Row " + (i + 1)
                                + ": Duplicate student/date entry in this file. Skipped.");
                        continue;
                    }

                    attendanceService.save(dto);

                    processedRecords.add(recordKey);
                    result.setImportedCount(result.getImportedCount() + 1);

                } catch (DuplicateResourceException e) {
                    result.setSkippedCount(result.getSkippedCount() + 1);
                    result.getErrors().add(
                            "Row " + (i + 1)
                            + ": Attendance already exists for this student and date. Skipped.");

                } catch (RuntimeException e) {
                    result.setFailedCount(result.getFailedCount() + 1);
                    result.getErrors().add(
                            "Row " + (i + 1) + ": " + safeMessage(e));
                }
            }

            return result;

        } catch (IOException | RuntimeException e) {
            if (e instanceof IllegalArgumentException) {
                throw (IllegalArgumentException) e;
            }
            throw new IllegalArgumentException(
                    "Unable to read the Excel file. Please upload a valid .xlsx file.", e);
        }
    }

    private AttendanceDTO readAttendance(Row row, DataFormatter formatter) {

        AttendanceDTO dto = new AttendanceDTO();

        String studentIdText = getCellValue(row, 0, formatter);
        String dateText = getCellValue(row, 1, formatter);
        String statusText = getCellValue(row, 2, formatter);
        String remarks = getCellValue(row, 3, formatter);

        if (studentIdText.isBlank()) {
            throw new IllegalArgumentException("Student ID is required.");
        }

        try {
            long studentId = Long.parseLong(studentIdText);

            if (studentId <= 0) {
                throw new IllegalArgumentException("Student ID must be positive.");
            }

            dto.setStudentId(studentId);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Student ID must be a valid whole number.");
        }

        dto.setDate(parseDate(row.getCell(1), dateText));

        if (dto.getDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Attendance date cannot be in the future.");
        }

        if (statusText.isBlank()) {
            throw new IllegalArgumentException("Attendance status is required.");
        }

        try {
            dto.setStatus(AttendanceStatus.valueOf(
                    statusText.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid status. Use PRESENT, ABSENT or LATE.");
        }

        if (remarks.length() > 500) {
            throw new IllegalArgumentException(
                    "Remarks cannot exceed 500 characters.");
        }

        dto.setRemarks(remarks.isBlank() ? null : remarks);

        return dto;
    }

    private LocalDate parseDate(Cell cell, String value) {

        if (cell != null && cell.getCellType() == CellType.NUMERIC
                && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate();
        }

        if (value.isBlank()) {
            throw new IllegalArgumentException("Attendance date is required.");
        }

        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Invalid attendance date. Use yyyy-MM-dd.");
        }
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select an Excel file.");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size cannot exceed 5 MB.");
        }

        String filename = file.getOriginalFilename();

        if (filename == null
                || !filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new IllegalArgumentException(
                    "Only .xlsx Excel files are supported.");
        }
    }

    private void validateHeaders(Sheet sheet) {

        Row header = sheet.getRow(0);

        if (header == null) {
            throw new IllegalArgumentException("Excel header row is missing.");
        }

        DataFormatter formatter = new DataFormatter();

        for (int i = 0; i < HEADERS.length; i++) {
            String actual = formatter.formatCellValue(header.getCell(i)).trim();

            if (!HEADERS[i].equalsIgnoreCase(actual)) {
                throw new IllegalArgumentException(
                        "Invalid Excel header at column " + (i + 1)
                        + ". Expected: " + HEADERS[i]);
            }
        }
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
            sheet.setColumnWidth(i, 22 * 256);
        }
    }

    private String getCellValue(Row row, int column, DataFormatter formatter) {
        Cell cell = row.getCell(column);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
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

    private String safeMessage(RuntimeException e) {
        String message = e.getMessage();
        return message == null || message.isBlank()
                ? "Invalid attendance data."
                : message;
    }
}
