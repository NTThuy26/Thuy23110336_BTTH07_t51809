package vn.iotstar.Model;

import java.io.Serializable;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CategoryModel implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long categoryId;

    @NotEmpty(message = "Category name is required")
    private String name;

    private Boolean isEdit = false;
}