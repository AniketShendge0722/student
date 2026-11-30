
package student.mgt.dao.section;

import student.mgt.entity.section.Section;
import java.util.List;
import java.util.Optional;

public interface SectionDao {

    List<Section> findAll();

    List<Section> findByClassId(Long classId);

    Optional<Section> findById(Long id);

    boolean existsByName(Long classId, String name, Long excludeId);

    void save(Section section);

    void update(Section section);
}
