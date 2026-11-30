
package student.mgt.dao.school;

import student.mgt.entity.school.SchoolClass;
import java.util.List;
import java.util.Optional;

public interface SchoolClassDao {

    List<SchoolClass> findAll();

    List<SchoolClass> findAllActive();

    Optional<SchoolClass> findById(Long id);

    boolean existsByName(String name, Long excludeId);

    void save(SchoolClass schoolClass);

    void update(SchoolClass schoolClass);
}
