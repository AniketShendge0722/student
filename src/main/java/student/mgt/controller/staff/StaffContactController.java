
package student.mgt.controller.staff;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import student.mgt.dto.staff.StaffContactForm;
import student.mgt.entity.staff.StaffContact;
import student.mgt.service.staff.StaffContactService;

@Controller
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RequestMapping("/staff")
public class StaffContactController {

    private final StaffContactService staffContactService;

    public StaffContactController(StaffContactService staffContactService) {
        this.staffContactService = staffContactService;
    }

    @GetMapping
    public String listStaff(
            @RequestParam(required = false) String keyword,
            Model model) {

        model.addAttribute(
                "staffContacts",
                staffContactService.searchContacts(keyword)
        );

        model.addAttribute("keyword", keyword);
        model.addAttribute("totalStaff", staffContactService.countContacts());

        return "staff/staff";
    }

    @GetMapping("/add")
    public String addStaff(Model model) {

        model.addAttribute("staffContactForm", new StaffContactForm());
        model.addAttribute("eligibleUsers", staffContactService.findEligibleStaffUsers());

        loadStaffList(model, null);

        return "staff/staff";
    }

    @PostMapping("/save")
    public String saveStaff(
            @Valid @ModelAttribute("staffContactForm") StaffContactForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            loadStaffList(model, null);
            model.addAttribute("eligibleUsers", staffContactService.findEligibleStaffUsers());
            return "staff/staff";
        }

        try {
            staffContactService.createContact(form);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Staff contact registered successfully."
            );

            return "redirect:/staff";

        } catch (RuntimeException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            loadStaffList(model, null);
            model.addAttribute("eligibleUsers", staffContactService.findEligibleStaffUsers());
            return "staff/staff";
        }
    }

    @GetMapping("/edit/{id}")
    public String editStaff(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        StaffContact contact = staffContactService.findContactById(id)
                .orElse(null);

        if (contact == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Staff contact not found."
            );
            return "redirect:/staff";
        }

        StaffContactForm form = new StaffContactForm();
        form.setUserId(contact.getUser().getId());
        form.setFullName(contact.getFullName());
        form.setEmail(contact.getEmail());
        form.setPhone(contact.getPhone());
        form.setDesignation(contact.getDesignation());

        model.addAttribute("staffContactForm", form);
        model.addAttribute("editingContactId", contact.getId());
        model.addAttribute("eligibleUsers", staffContactService.findEligibleStaffUsers());

        loadStaffList(model, null);

        return "staff/staff";
    }

    @PostMapping("/update/{id}")
    public String updateStaff(
            @PathVariable Long id,
            @Valid @ModelAttribute("staffContactForm") StaffContactForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            loadStaffList(model, null);
            model.addAttribute("eligibleUsers", staffContactService.findEligibleStaffUsers());
            model.addAttribute("editingContactId", id);
            return "staff/staff";
        }

        try {
            staffContactService.updateContact(id, form);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Staff contact updated successfully."
            );

            return "redirect:/staff";

        } catch (RuntimeException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            loadStaffList(model, null);
            model.addAttribute("eligibleUsers", staffContactService.findEligibleStaffUsers());
            model.addAttribute("editingContactId", id);
            return "staff/staff";
        }
    }

    @PostMapping("/status/{id}")
    public String updateStaffStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes) {

        try {
            staffContactService.updateContactStatus(id, active);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Staff contact status updated successfully."
            );

        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/staff";
    }

    private void loadStaffList(Model model, String keyword) {

        model.addAttribute(
                "staffContacts",
                staffContactService.searchContacts(keyword)
        );

        model.addAttribute("keyword", keyword);
        model.addAttribute("totalStaff", staffContactService.countContacts());
    }
}
