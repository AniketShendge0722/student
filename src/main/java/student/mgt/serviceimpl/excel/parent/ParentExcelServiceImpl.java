package student.mgt.serviceimpl.excel.parent;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import student.mgt.dto.excel.ExcelImportResult;
import student.mgt.dto.parent.ParentDTO;
import student.mgt.exception.DuplicateResourceException;
import student.mgt.service.excel.parent.ParentExcelService;
import student.mgt.service.parent.ParentService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ParentExcelServiceImpl implements ParentExcelService {

    private static final int MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final String[] HEADERS = {
            "Father Name", "Mother Name", "Mobile", "Email", "Address"
    };

    private final ParentService parentService;

    public ParentExcelServiceImpl(ParentService parentService) {
        this.parentService = parentService;
    }

    @Override
    public byte[] generateTemplate() {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Parents");
            createHeader(sheet, workbook);

            Sheet instructions = workbook.createSheet("Instructions");

            String[][] rows = {
                    {"Column", "Instructions"},
                    {"Father Name", "Required. 2 to 100 characters. Letters and spaces only."},
                    {"Mother Name", "Required. 2 to 100 characters. Letters and spaces only."},
                    {"Mobile", "Required. Valid 10-digit Indian mobile number. Enter as text."},
                    {"Email", "Required. Must be a valid email address."},
                    {"Address", "Required. Maximum 500 characters."},
                    {"Important", "Do not change the column headers. Delete blank or unwanted rows."},
                    {"Duplicate policy", "Existing email or mobile duplicates are skipped, not overwritten."},
                    {"Student links", "Student associations are not changed by this import."}
            };

            for (int i = 0; i < rows.length; i++) {
                Row row = instructions.createRow(i);
                for (int j = 0; j < rows[i].length; j++) {
                    row.createCell(j).setCellValue(rows[i][j]);
                }
            }

            instructions.setColumnWidth(0, 6500);
            instructions.setColumnWidth(1, 17000);

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException("Could not generate parent template.", e);
        }
    }

    @Override
    public byte[] exportParents() {

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Parents");
            createHeader(sheet, workbook);

            List<ParentDTO> parents = parentService.findAll();

            int rowNumber = 1;

            for (ParentDTO parent : parents) {
                Row row = sheet.createRow(rowNumber++);

                setCell(row, 0, parent.getFatherName());
                setCell(row, 1, parent.getMotherName());
                setCell(row, 2, parent.getPhone());
                setCell(row, 3, parent.getEmail());
                setCell(row, 4, parent.getAddress());
            }

            for (int i = 0; i < HEADERS.length; i++) {
                sheet.setColumnWidth(i, 6000);
            }

            workbook.write(output);
            return output.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException("Could not export parents.", e);
        }
    }

    @Override
    public ExcelImportResult importParents(MultipartFile file) {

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

            Sheet sheet = workbook.getSheet("Parents");

            if (sheet == null) {
                throw new IllegalArgumentException(
                        "Excel file must contain a sheet named Parents."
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

            Set<String> processedEmails = new HashSet<>();
            Set<String> processedPhones = new HashSet<>();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {

                Row row = sheet.getRow(i);

                if (isBlankRow(row, formatter)) {
                    continue;
                }

                result.setTotalRows(result.getTotalRows() + 1);

                try {
                    ParentDTO dto = readParent(row, formatter);

                    String email = dto.getEmail().toLowerCase(Locale.ROOT);
                    String phone = dto.getPhone();

                    if (processedEmails.contains(email)
                            || processedPhones.contains(phone)) {

                        result.setSkippedCount(result.getSkippedCount() + 1);
                        result.getErrors().add(
                                "Row " + (i + 1)
                                        + ": Duplicate email or mobile in this Excel file. Skipped."
                        );
                        continue;
                    }

                    parentService.save(dto);

                    processedEmails.add(email);
                    processedPhones.add(phone);

                    result.setImportedCount(result.getImportedCount() + 1);

                } catch (DuplicateResourceException e) {

                    result.setSkippedCount(result.getSkippedCount() + 1);
                    result.getErrors().add(
                            "Row " + (i + 1)
                                    + ": Parent with this email or mobile already exists. Skipped."
                    );

                } catch (RuntimeException e) {

                    result.setFailedCount(result.getFailedCount() + 1);

                    String reason = e.getMessage() == null
                            ? "Invalid parent data."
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

    private ParentDTO readParent(Row row, DataFormatter formatter) {

        ParentDTO dto = new ParentDTO();

        String fatherName = value(row, 0, formatter);
        String motherName = value(row, 1, formatter);
        String phone = value(row, 2, formatter);
        String email = value(row, 3, formatter).toLowerCase(Locale.ROOT);
        String address = value(row, 4, formatter);

        validateName(fatherName, "Father Name");
        validateName(motherName, "Mother Name");

        if (!phone.matches("^[6-9][0-9]{9}$")) {
            throw new IllegalArgumentException(
                    "Mobile must be a valid 10-digit Indian mobile number."
            );
        }

        if (email.length() > 100
                || !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }

        if (address.isBlank() || address.length() > 500) {
            throw new IllegalArgumentException(
                    "Address is required and cannot exceed 500 characters."
            );
        }

        dto.setFatherName(fatherName);
        dto.setMotherName(motherName);
        dto.setPhone(phone);
        dto.setEmail(email);
        dto.setAddress(address);

        return dto;
    }

    private void validateName(String name, String fieldName) {

        if (name.length() < 2 || name.length() > 100
                || !name.matches("^[a-zA-Z ]+$")) {
            throw new IllegalArgumentException(
                    fieldName + " must contain 2 to 100 letters and spaces only."
            );
        }
    }

    private void createHeader(Sheet sheet, Workbook workbook) {

        Row header = sheet.createRow(0);

        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        for (int i = 0; i < HEADERS.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(HEADERS[i]);
            cell.setCellStyle(style);
            sheet.setColumnWidth(i, 6000);
        }

        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(
                new org.apache.poi.ss.util.CellRangeAddress(
                        0, 0, 0, HEADERS.length - 1
                )
        );
    }

    private void setCell(Row row, int index, Object value) {

        Cell cell = row.createCell(index);

        if (value != null) {
            cell.setCellValue(value.toString());
        }
    }

    private String value(Row row, int index, DataFormatter formatter) {
        return getCellValue(row, index, formatter).trim();
    }

    private String getCellValue(
            Row row,
            int index,
            DataFormatter formatter) {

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
}
