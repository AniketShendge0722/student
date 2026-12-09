package student.mgt.controller.parent;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import student.mgt.dto.parent.ParentDTO;
import student.mgt.dto.excel.ExcelImportResult;
import student.mgt.service.parent.ParentService;
import student.mgt.service.excel.parent.ParentExcelService;

@Controller
@RequestMapping("/parents")
public class ParentController {

    private final ParentService parentService;
    private final ParentExcelService parentExcelService;

    public ParentController(
            ParentService parentService,
            ParentExcelService parentExcelService) {

        this.parentService = parentService;
        this.parentExcelService = parentExcelService;
    }

    @GetMapping
    public String listParents(
            @RequestParam(required = false) String keyword,
            Model model) {

        model.addAttribute(
                "parents",
                parentService.searchParents(keyword)
        );

        model.addAttribute("keyword", keyword);
        model.addAttribute("totalParents", parentService.count());

        return "parent/parents";
    }

    @GetMapping("/add")
    public String addParent(Model model) {

        model.addAttribute("parentDTO", new ParentDTO());

        loadParentList(model, null);

        return "parent/parents";
    }

    @PostMapping("/save")
    public String saveParent(
            @Valid @ModelAttribute("parentDTO") ParentDTO parentDTO,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            loadParentList(model, null);

            return "parent/parents";
        }

        try {

            parentService.save(parentDTO);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Parent registered successfully!"
            );

            return "redirect:/parents";

        } catch (RuntimeException ex) {

            model.addAttribute(
                    "errorMessage",
                    ex.getMessage()
            );

            loadParentList(model, null);

            return "parent/parents";
        }
    }

    @GetMapping("/edit/{id}")
    public String editParent(
            @PathVariable Long id,
            Model model) {

        model.addAttribute(
                "parentDTO",
                parentService.findById(id)
        );

        loadParentList(model, null);

        return "parent/parents";
    }

    @PostMapping("/update/{id}")
    public String updateParent(
            @PathVariable Long id,
            @Valid @ModelAttribute("parentDTO") ParentDTO parentDTO,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {

            loadParentList(model, null);

            return "parent/parents";
        }

        try {

            parentService.update(id, parentDTO);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Parent updated successfully!"
            );

            return "redirect:/parents";

        } catch (RuntimeException ex) {

            model.addAttribute(
                    "errorMessage",
                    ex.getMessage()
            );

            loadParentList(model, null);

            return "parent/parents";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteParent(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {

            parentService.deleteById(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Parent deleted successfully!"
            );

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/parents";
    }

    @GetMapping("/excel/template")
    public ResponseEntity<byte[]> downloadExcelTemplate() {

        return excelResponse(
                parentExcelService.generateTemplate(),
                "parents-template.xlsx"
        );
    }

    @GetMapping("/excel/export")
    public ResponseEntity<byte[]> exportParents() {

        return excelResponse(
                parentExcelService.exportParents(),
                "parents-export.xlsx"
        );
    }

    @PostMapping("/excel/import")
    public String importParents(
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {

        try {

            ExcelImportResult result =
                    parentExcelService.importParents(file);

            redirectAttributes.addFlashAttribute(
                    "excelImportResult",
                    result
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Parent import completed. Imported: "
                            + result.getImportedCount()
                            + ", Skipped: "
                            + result.getSkippedCount()
                            + ", Failed: "
                            + result.getFailedCount()
            );

        } catch (RuntimeException ex) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/parents";
    }

    private ResponseEntity<byte[]> excelResponse(
            byte[] content,
            String filename) {

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + filename + "\""
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .body(content);
    }

    private void loadParentList(Model model, String keyword) {

        model.addAttribute(
                "parents",
                parentService.searchParents(keyword)
        );

        model.addAttribute("keyword", keyword);
        model.addAttribute("totalParents", parentService.count());
    }
}
