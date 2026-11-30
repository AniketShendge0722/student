
package student.mgt.controller.school;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import student.mgt.entity.school.SchoolClass;
import student.mgt.entity.section.Section;
import student.mgt.service.school.SchoolClassService;
import student.mgt.service.section.SectionService;

@Controller
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RequestMapping("/school-structure")
public class SchoolStructureController {

    private final SchoolClassService classService;
    private final SectionService sectionService;

    public SchoolStructureController(
            SchoolClassService classService,
            SectionService sectionService) {
        this.classService = classService;
        this.sectionService = sectionService;
    }

    @GetMapping("/classes")
    public String classes(Model model) {
        model.addAttribute("classes", classService.findAll());
        return "school/classes";
    }

    @PostMapping("/classes/save")
    public String saveClass(
            @RequestParam String className,
            RedirectAttributes redirect) {
        try {
            classService.create(className);
            redirect.addFlashAttribute("successMessage", "Class created successfully.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/school-structure/classes";
    }

    @PostMapping("/classes/update")
    public String updateClass(
            @RequestParam Long id,
            @RequestParam String className,
            RedirectAttributes redirect) {
        try {
            classService.update(id, className);
            redirect.addFlashAttribute("successMessage", "Class updated successfully.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/school-structure/classes";
    }

    @PostMapping("/classes/status")
    public String classStatus(
            @RequestParam Long id,
            @RequestParam boolean active,
            RedirectAttributes redirect) {
        try {
            classService.changeStatus(id, active);
            redirect.addFlashAttribute("successMessage", "Class status updated.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/school-structure/classes";
    }

    @GetMapping("/sections")
    public String sections(
            @RequestParam(required = false) Long classId,
            Model model) {

        var classes = classService.findAll();

        Map<Long, String> classNames = classes.stream()
                .collect(Collectors.toMap(
                        SchoolClass::getId,
                        SchoolClass::getClassName
                ));

        model.addAttribute("classes", classes);
        model.addAttribute("classNames", classNames);
        model.addAttribute("selectedClassId", classId);
        model.addAttribute(
                "sections",
                classId == null ? sectionService.findAll()
                        : sectionService.findByClassId(classId)
        );

        return "school/sections";
    }

    @PostMapping("/sections/save")
    public String saveSection(
            @RequestParam Long classId,
            @RequestParam String sectionName,
            RedirectAttributes redirect) {
        try {
            sectionService.create(classId, sectionName);
            redirect.addFlashAttribute("successMessage", "Section created successfully.");
        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/school-structure/sections?classId=" + classId;
    }

    @PostMapping("/sections/update")
    public String updateSection(
            @RequestParam Long id,
            @RequestParam Long classId,
            @RequestParam String sectionName,
            RedirectAttributes redirect) {
        try {
            Section existingSection = sectionService.findById(id);

            if (existingSection.getClassId() == null) {
                redirect.addFlashAttribute(
                        "errorMessage",
                        "Legacy sections cannot be changed here."
                );
                return "redirect:/school-structure/sections";
            }

            sectionService.update(id, classId, sectionName);
            redirect.addFlashAttribute("successMessage", "Section updated successfully.");

        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/school-structure/sections?classId=" + classId;
    }
    @PostMapping("/sections/status")
    public String sectionStatus(
            @RequestParam Long id,
            @RequestParam boolean active,
            RedirectAttributes redirect) {

        try {
            Section section = sectionService.findById(id);
            Long actualClassId = section.getClassId();

            if (actualClassId == null) {
                redirect.addFlashAttribute(
                        "errorMessage",
                        "Legacy sections cannot be changed here."
                );
                return "redirect:/school-structure/sections";
            }

            sectionService.changeStatus(id, active);
            redirect.addFlashAttribute(
                    "successMessage",
                    "Section status updated."
            );

            return "redirect:/school-structure/sections?classId=" + actualClassId;

        } catch (RuntimeException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/school-structure/sections";
        }
    }
}