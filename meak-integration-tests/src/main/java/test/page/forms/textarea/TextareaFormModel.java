package test.page.forms.textarea;

import lombok.Data;
import dev.meak.validation.Mandatory;

@Data
public class TextareaFormModel {
    @Mandatory
    private String text;
}