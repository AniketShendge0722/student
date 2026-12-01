package student.mgt.dao.student;

import student.mgt.entity.student.Student;
import java.util.List;
import java.util.Optional;

public interface StudentDao {

    Student save(Student student);

    Student update(Student student);

    Optional<Student> findById(Long id);

    List<Student> findAll();

    void deleteById(Long id);

    boolean existsByRollNo(String rollNo);

    boolean existsByRollNoAndIdNot(String rollNo, Long id);

    Optional<Student> findByRollNo(String rollNo);

    List<Student> findByClassName(String className);

    List<Student> findByName(String name);

    List<Student> findByBusId(Long busId);

    List<Student> searchStudents(String keyword);

    List<Student> findActiveForNotifications();

    List<Student> findForNotificationsByIds(List<Long> studentIds);

    long count();

    long countActiveStudents();
}