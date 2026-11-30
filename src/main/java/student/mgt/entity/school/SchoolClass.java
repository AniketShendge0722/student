
package student.mgt.entity.school;

import jakarta.persistence.*;

@Entity
@Table(
        name = "school_classes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_school_class_tenant_name",
                columnNames = {"tenant_id", "class_name"}
        )
)
public class SchoolClass {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "class_name", nullable = false, length = 60)
    private String className;

    @Column(nullable = false)
    private boolean active = true;

    public SchoolClass() {}

    public SchoolClass(String className) {
        this.className = className;
        this.active = true;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
