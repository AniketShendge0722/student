package student.mgt.service.excel.attendance;

import org.springframework.web.multipart.MultipartFile;
import student.mgt.dto.excel.ExcelImportResult;

public interface AttendanceExcelService {

    byte[] generateTemplate();

    byte[] exportAttendance();

    ExcelImportResult importAttendance(MultipartFile file);
}
