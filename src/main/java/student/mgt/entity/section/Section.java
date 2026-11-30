
package student.mgt.entity.section;

import jakarta.persistence.*;

@Entity
@Table(
        name = "school_sections",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_school_section_tenant_class_name",
                columnNames = {"tenant_id", "class_id", "section_name"}
        )
)
public class Section {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    // Nullable to preserve existing legacy sections.
    @Column(name = "class_id")
    private Long classId;

    @Column(name = "section_name", nullable = false, length = 20)
    private String sectionName;

    @Column(nullable = false)
    private boolean active = true;

    public Section() {
    }

    // Retained for backward compatibility with existing SeedData.
    public Section(String sectionName) {
        this.sectionName = sectionName;
        this.active = true;
    }

    public Section(Long tenantId, Long classId, String sectionName) {
        this.tenantId = tenantId;
        this.classId = classId;
        this.sectionName = sectionName;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public Long getClassId() {
        return classId;
    }

    public void setClassId(Long classId) {
        this.classId = classId;
    }

    public String getSectionName() {
        return sectionName;
    }

    public void setSectionName(String sectionName) {
        this.sectionName = sectionName;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
