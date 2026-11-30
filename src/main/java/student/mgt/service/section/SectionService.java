
package student.mgt.service.section;

import student.mgt.entity.section.Section;
import java.util.List;

public interface SectionService {

    List<Section> findAll();

    List<Section> findByClassId(Long classId);

    Section findById(Long id);

    void create(Long classId, String sectionName);

    void update(Long id, Long classId, String sectionName);

    void changeStatus(Long id, boolean active);
}
