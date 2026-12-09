package student.mgt.service.excel.student;

import org.springframework.web.multipart.MultipartFile;
import student.mgt.dto.excel.ExcelImportResult;

public interface StudentExcelService {

    byte[] generateTemplate();

    byte[] exportStudents();

    ExcelImportResult importStudents(MultipartFile file);
}
