package test.page.forms.textfield;

import lombok.Data;
import dev.meak.validation.Mandatory;

@Data
public class TextFieldFormModel {
    @Mandatory
    private Integer number;
}