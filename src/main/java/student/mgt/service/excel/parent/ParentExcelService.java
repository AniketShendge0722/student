package student.mgt.service.excel.parent;

import org.springframework.web.multipart.MultipartFile;
import student.mgt.dto.excel.ExcelImportResult;

public interface ParentExcelService {

    byte[] generateTemplate();

    byte[] exportParents();

    ExcelImportResult importParents(MultipartFile file);
}
