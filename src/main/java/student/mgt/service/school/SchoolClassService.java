
package student.mgt.service.school;

import student.mgt.entity.school.SchoolClass;
import java.util.List;

public interface SchoolClassService {

    List<SchoolClass> findAll();

    List<SchoolClass> findAllActive();

    SchoolClass findById(Long id);

    void create(String className);

    void update(Long id, String className);

    void changeStatus(Long id, boolean active);
}
